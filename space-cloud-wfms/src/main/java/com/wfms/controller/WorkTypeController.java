package com.wfms.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import com.sf.core.model.bo.CommonResponse;
import com.wfms.constant.SystemGlobalConstant;
import com.wfms.constant.UserRoleGlobalConstant;
import com.wfms.dto.work.*;
import com.wfms.entity.BWorkType;
import com.wfms.entity.RWorkTypeConfig;
import com.wfms.entity.SWorkTimeRecord;
import com.wfms.service.IBWorkTypeService;
import com.wfms.service.IRWorkTypeConfigService;
import com.wfms.service.ISWorkTimeRecordService;
import com.wfms.service.feign.SpaceFusionBasicFeignService;
import com.wfms.vo.SelectVO;
import com.wfms.vo.work.WorkTypeVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

@Slf4j
@RestController
@RequestMapping("/workType")
@Api(tags = "工作分类接口")
@SatPermission(apiDesc = "工作分类接口")
public class WorkTypeController {

    @Autowired
    private IRWorkTypeConfigService workTypeConfigService;

    @Autowired
    private IBWorkTypeService workTypeService;

    @Autowired
    private ISWorkTimeRecordService workTimeRecordService;

    @Autowired
    private SpaceFusionBasicFeignService spaceFusionBasicFeignService;

    @ApiOperation(value = "保存")
    @PostMapping(value = "/save")
    @SatPermission(apiDesc = "保存")
    public CommonResponse<?> add(@RequestBody @Valid WorkTypeDTO dto) {

        BWorkType workType = dto.transEty();
        if (!workType.isAdd() && ObjectUtil.isNull(workTypeService.getById(workType.getId()))) {
            return CommonResponse.errorID();
        }
        //sort 重新计算
        Integer sort = workTypeService.calcSort(dto);
        BWorkType defWorkType = null;
        Integer level = 1;
        if (dto.getParentId() > SystemGlobalConstant.DEF_PARENT_ID) {
            BWorkType parenType = workTypeService.getById(workType.getParentId());
            if (ObjectUtil.isNull(parenType)) {
                if (ObjectUtil.isNull(parenType)) {
                    return CommonResponse.error("parenId错误");
                }
            }
            level = parenType.getLevel() + level;
            workType.setPath((StrUtil.isBlank(parenType.getPath()) ? StrUtil.EMPTY : parenType.getPath()) + StrUtil.SLASH + parenType.getId());
            if (sort == 1 && workTimeRecordService.lambdaQuery().eq(SWorkTimeRecord::getTypeId, dto.getParentId()).count() > 0) {
                defWorkType.setName(SystemGlobalConstant.EMPTY_DATA);
                defWorkType = dto.transEty();
                defWorkType.setSort(0);
                defWorkType.setLevel(level);
            }
        } else if (dto.getParentId() < SystemGlobalConstant.DEF_PARENT_ID) {
            return CommonResponse.error("parenId错误");
        }
        if (level > SystemGlobalConstant.MAX_LEVEL) {
            return CommonResponse.error(String.format("最大支持%s层级", SystemGlobalConstant.MAX_LEVEL));
        }
        workType.setSort(sort);
        workType.setLevel(level);
        if (workType.getLevel() == 1
                && workType.getName().equals(SystemGlobalConstant.MODEL_PROJECT)) {
            //确保型号标签唯一
            if (workTypeService.lambdaQuery().eq(BWorkType::getLevel, 1).eq(BWorkType::getName, SystemGlobalConstant.MODEL_PROJECT).ne(!workType.isAdd(), BWorkType::getId, workType.getId()).count() > 0) {
                return CommonResponse.error("型号项目在第一层，只能留有一个");
            }
        }
        if (ObjectUtil.isNotNull(defWorkType)) {
            workTypeService.saveBatch(Arrays.asList(workType, defWorkType));
        } else {
            workTypeService.save(workType);
        }
        return CommonResponse.success();
    }

    @ApiOperation(value = "更新")
    @PostMapping(value = "/update")
    @SatPermission(apiDesc = "更新")
    public CommonResponse<?> update(@RequestBody @Valid UpdateWorkTypeDTO dto) {
        workTypeService.lambdaUpdate().eq(BWorkType::getId, dto.getId()).set(BWorkType::getName, dto.getName()).update();
        return CommonResponse.success();
    }

    @ApiOperation(value = "删除")
    @PostMapping(value = "/remove")
    @SatPermission(apiDesc = "删除")
    public CommonResponse<?> remove(@ApiParam @RequestParam Long id) {
        List<Long> pathIds = workTypeService.queryDetailNodes(id);
        if (CollectionUtil.isNotEmpty(pathIds)) {
            workTypeService.lambdaUpdate().in(BWorkType::getId, pathIds).set(BWorkType::isDelete, Boolean.TRUE).update();
        }
        return CommonResponse.success();
    }

    @ApiOperation(value = "列表查询")
    @PostMapping(value = "/list")
    @SatPermission(apiDesc = "列表查询")
    public CommonResponse<List<WorkTypeVo>> showConfig(@RequestBody @Valid QueryWorkTypeDTO dto) {

        CommonResponse<Map<Long, UserBasicInfoVo>> userBasicMap = spaceFusionBasicFeignService.getBasicInfoAll();
        Map<Long, UserBasicInfoVo> userBasicInfoVoMap = userBasicMap.getInfo();

        Map<Long, List<WorkTypeVo>> workTypeGroup = workTypeService.lambdaQuery().eq(BWorkType::isDelete, Boolean.FALSE)
                .list().stream().map(item -> item.transShow(userBasicInfoVoMap)).collect(Collectors.groupingBy(WorkTypeVo::getParentId));
//        workTypeGroup(workTypeGroup, null, Boolean.FALSE, null);
        if (dto.isShowHide()) {
            Long curId = SpaceFusionStpUtil.getLoginId();
            Set<Long> cacheWorks = workTypeConfigService.lambdaQuery().select(RWorkTypeConfig::getWorkId).eq(RWorkTypeConfig::getUserId, curId).list().stream().map(RWorkTypeConfig::getWorkId).collect(Collectors.toSet());
            workTypeGroup(workTypeGroup, SystemGlobalConstant.DEF_PARENT_ID, Boolean.TRUE, cacheWorks);
            List<WorkTypeVo> workTypeVoList = workTypeGroup.get(SystemGlobalConstant.DEF_PARENT_ID).stream().filter(item -> !SystemGlobalConstant.MODEL_PROJECT.equals(item.getName())).collect(Collectors.toList());
            // 排序增强再返回
            return CommonResponse.success(sortEnhance(workTypeVoList));
        } else {
            workTypeGroup(workTypeGroup, SystemGlobalConstant.DEF_PARENT_ID, Boolean.FALSE, null);
            List<WorkTypeVo> workTypeVoList = workTypeGroup.get(SystemGlobalConstant.DEF_PARENT_ID);
            // 排序增强再返回
            return CommonResponse.success(sortEnhance(workTypeVoList));
        }
    }

    // 排序增强
    private List<WorkTypeVo> sortEnhance(List<WorkTypeVo> workTypeVoList){
        if(CollectionUtil.isNotEmpty(workTypeVoList)){
            workTypeVoList.stream()
                    .sorted(Comparator.comparing(WorkTypeVo::getSort))
                    .collect(Collectors.toList());
        }
        return workTypeVoList;
    }

    private void workTypeGroup(Map<Long, List<WorkTypeVo>> workTypeGroup, Long parentId, boolean showHide, Set<Long> cacheWorks) {
        List<WorkTypeVo> workTypeDTOList = workTypeGroup.get(parentId);
        if (CollectionUtil.isNotEmpty(workTypeDTOList)) {
            workTypeDTOList.sort(Comparator.comparing(WorkTypeVo::getSort));
            AtomicInteger count = new AtomicInteger();
            workTypeDTOList.forEach(item -> {
                if (showHide) {
                    item.setShow(cacheWorks.contains(item.getId()));
                }
                String appendStr = StrUtil.EMPTY;
                if (StrUtil.isNotBlank(item.getPath())) {
                    appendStr = item.getPath() + StrUtil.DOT;
                }
                item.setPath(appendStr + count.incrementAndGet());
                log.info("===>>>>>>>>> {}", item.getPath());
                List<WorkTypeVo> childrenList = workTypeGroup.get(item.getId());
                if (CollectionUtil.isNotEmpty(childrenList)) {
                    childrenList.forEach(subItem -> {
                        subItem.setPath(item.getPath());
                    });
                    item.setChildren(childrenList);
                    workTypeGroup(workTypeGroup, item.getId(), showHide, cacheWorks);
                }
            });
        }
    }

    @ApiOperation(value = "顺序交换")
    @PostMapping(value = "/sortSwap")
    @SatPermission(apiDesc = "顺序交换")
    public CommonResponse<?> swapWorkTypeSortValues(@Valid @RequestBody WorkTypeSwapDTO dto) {
        // 查询两个工作类型，包括它们的sort值，ID，和parent_id
        // 获取两个工作类型
        BWorkType swapEntity = workTypeService.getById(dto.getSwapId());
        BWorkType topEntity = null;
        boolean hasTopNode = ObjectUtil.isNotNull(dto.getTopId());
        if (hasTopNode) {
            topEntity = workTypeService.getById(dto.getTopId());
        }
        // 检查两个工作类型是否存在
        if (ObjectUtil.isNull(swapEntity) || (hasTopNode && ObjectUtil.isNull(topEntity))) {
            return CommonResponse.error("其中一个或两个ID不正确");
        }
        // 判断两个工作类型的父节点是否一致
        if (hasTopNode) {
            if (!Objects.equals(topEntity.getParentId(), swapEntity.getParentId())) {
                return CommonResponse.error("两个工作类型的父节点不一致");
            }
            //相邻不需要调整
            if (topEntity.getSort() + 1 == swapEntity.getSort()) {
                return CommonResponse.success();
            }
        }
        boolean moveUp = true;
        //需要赋值的排序
        Integer swapSort = 1, oldSort = 1;
        if (hasTopNode) {
            //上移
            if (topEntity.getSort() < swapEntity.getSort()) {
                swapSort = topEntity.getSort() + 1;
            } else {
                //下移
                moveUp = false;
                swapSort = topEntity.getSort();
            }
            oldSort = swapEntity.getSort();
        }
        swapEntity.setSort(swapSort);
        workTypeService.updateById(swapEntity);
        workTypeService.updateLevelSort(swapEntity, oldSort, hasTopNode, moveUp);
        return CommonResponse.success();
    }

    @ApiOperation(value = "显示/隐藏(批量)")
    @PostMapping(value = "/showConfig")
    @SatPermission(apiDesc = "显示/隐藏(批量)")
    public CommonResponse<?> showConfig(@RequestBody @Valid WorkTypeHideDTO dto) {
        if (dto.isHide()) {
            workTypeConfigService.lambdaUpdate().in(RWorkTypeConfig::getWorkId, dto.getIdList()).remove();
        } else {
            Long curId = SpaceFusionStpUtil.getLoginId();
            List<BWorkType> workTypeList = workTypeService.lambdaQuery().select(BWorkType::getId, BWorkType::getPath).in(BWorkType::getId, dto.getIdList()).list();
            if (CollectionUtil.isEmpty(workTypeList) || workTypeList.size() != dto.getIdList().size()) {
                return CommonResponse.errorID();
            }
            //追加父级节点用于展示
            Set<Long> appendSet = new HashSet<>();
            workTypeList.forEach(item -> {
                if (StrUtil.isNotBlank(item.getPath())) {
                    appendSet.addAll(StrUtil.split(item.getPath(), StrUtil.SLASH).stream().filter(strItem -> StrUtil.isNotBlank(strItem)).map(strItem -> Long.valueOf(strItem)).collect(Collectors.toSet()));
                }
            });
            if (CollectionUtil.isNotEmpty(appendSet)) {
                dto.getIdList().addAll(appendSet);
            }
            Set<Long> cacheWorks = workTypeConfigService.lambdaQuery().select(RWorkTypeConfig::getWorkId).eq(RWorkTypeConfig::getUserId, curId).list().stream().map(RWorkTypeConfig::getWorkId).collect(Collectors.toSet());
            //避免重复添加
            List<RWorkTypeConfig> configList = dto.getIdList().stream().filter(item -> !cacheWorks.contains(item)).map(item -> new RWorkTypeConfig(item, curId)).collect(Collectors.toList());
            if (CollectionUtil.isNotEmpty(configList)) {
                workTypeConfigService.saveBatch(configList);
            }
        }
        return CommonResponse.success();
    }


    @ApiOperation(value = "型号列表")
    @GetMapping(value = "/modelList")
    @SatPermission(apiDesc = "型号列表")
    public CommonResponse<List<SelectVO>> modelList() {
        List<BWorkType> workTypeList = workTypeService.getModelProject(SystemGlobalConstant.MODEL_PROJECT);
        if (CollectionUtil.isNotEmpty(workTypeList)) {
            //获取主类型
            BWorkType masterType = workTypeList.get(0);
            SelectVO curSelectVo = masterType.transSelect();
            workTypeList.remove(0);
            Map<Long, List<BWorkType>> workTypeGroup = workTypeList.stream().collect(Collectors.groupingBy(BWorkType::getParentId));
            workTypeGroup(workTypeGroup, masterType.getId(), curSelectVo);

            return CommonResponse.success(curSelectVo.getChildren());
        }
        return CommonResponse.success();
    }

    private void workTypeGroup(Map<Long, List<BWorkType>> workTypeGroup, Long parentId, SelectVO selectVO) {
        List<BWorkType> workTypeDTOList = workTypeGroup.get(parentId);
        if (CollectionUtil.isNotEmpty(workTypeDTOList)) {
            workTypeDTOList.forEach(item -> {
                SelectVO curSelectVo = item.transSelect();
                workTypeGroup(workTypeGroup, item.getId(), curSelectVo);
                // 只对2层节点进行子节点检查（假设2层的level是2）
                // 如果当前节点是2层且没有子节点，则不添加
                if (item.getLevel() == 2 && CollectionUtil.isEmpty(curSelectVo.getChildren())) {
                    // 不添加到结果中
                } else {
                    selectVO.getChildren().add(curSelectVo);
                }
            });
        }
    }
}
