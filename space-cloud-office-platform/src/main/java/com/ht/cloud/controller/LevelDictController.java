package com.ht.cloud.controller;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.ht.cloud.model.dto.ld.QueryLevelDictDTO;
import com.ht.cloud.model.dto.ld.SaveLevelDictDTO;
import com.ht.cloud.model.dto.ld.SwapLevelDictDTO;
import com.ht.cloud.model.dto.ld.UpdateLevelDictDTO;
import com.ht.cloud.model.entity.BLevelDict;
import com.ht.cloud.model.vo.ld.LevelDictVo;
import com.ht.cloud.service.IBLevelDictService;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.utils.MenuUtil;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

@Slf4j
@RestController
@RequestMapping("/levelDict")
@SatPermission(apiDesc = "层级字典", satellite = false)
public class LevelDictController {

    @Autowired
    private IBLevelDictService levelDictService;

    /**
     * 保存字典
     *
     * @param dto
     * @return
     */
    @PostMapping(value = "/save")
    @SatPermission(apiDesc = "保存字典", satellite = false)
    public CommonResponse<?> add(@RequestBody @Valid SaveLevelDictDTO dto) {
        BLevelDict levelDict = dto.transEty(SpaceFusionStpUtil.getLoginId());
        if (ObjectUtil.isNotNull(levelDict.getId())
                && ObjectUtil.isNull(levelDictService.getById(levelDict.getId()))) {
            return CommonResponse.errorID();
        }
//        sort 重新计算
        Integer sort = levelDictService.calcSort(dto);
        Integer level = 1;
        if (dto.getParentId() > MenuUtil.DEF_PARENT_ID) {
            BLevelDict parenType = levelDictService.getById(levelDict.getParentId());
            if (ObjectUtil.isNull(parenType)) {
                if (ObjectUtil.isNull(parenType)) {
                    return CommonResponse.error("parenId错误");
                }
            }
            level = parenType.getLevel() + level;
            levelDict.setPath((StrUtil.isBlank(parenType.getPath()) ? StrUtil.EMPTY : parenType.getPath()) + StrUtil.SLASH + parenType.getId());

        } else if (dto.getParentId() < MenuUtil.DEF_PARENT_ID) {
            return CommonResponse.error("parenId错误");
        }
        if (level > MenuUtil.MAX_LEVEL) {
            return CommonResponse.error(String.format("最大支持%s层级", MenuUtil.MAX_LEVEL));
        }
        levelDict.setSort(sort);
        levelDict.setLevel(level);
        levelDictService.save(levelDict);
        return CommonResponse.success();
    }

    /**
     * 更新字典
     *
     * @param dto
     * @return
     */
    @PostMapping(value = "/update")
    @SatPermission(apiDesc = "更新字典", satellite = false)
    public CommonResponse<?> update(@RequestBody @Valid UpdateLevelDictDTO dto) {
        levelDictService.lambdaUpdate().eq(BLevelDict::getId, dto.getId()).set(BLevelDict::getName, dto.getName())
                .set(BLevelDict::getDescription, dto.getDescription()).update();
        return CommonResponse.success();
    }


    /**
     * 删除字典
     * @param id
     * @return
     */
    @PostMapping(value = "/remove")
    @SatPermission(apiDesc = "删除字典", satellite = false)
    public CommonResponse<?> remove(@RequestParam Long id) {
        List<Long> pathIds = levelDictService.queryDetailNodes(id);
        if (CollectionUtil.isNotEmpty(pathIds)) {
            levelDictService.lambdaUpdate().in(BLevelDict::getId, pathIds).set(BLevelDict::isDelete, Boolean.TRUE).update();
        }
        return CommonResponse.success();
    }


    /**
     * 列表查询
     * @param dto
     * @return
     */
    @PostMapping(value = "/list")
    @SatPermission(apiDesc = "列表查询", satellite = false)
    public CommonResponse<List<LevelDictVo>> showConfig(@RequestBody @Valid QueryLevelDictDTO dto) {

        Map<Long, List<LevelDictVo>> workTypeGroup = levelDictService.lambdaQuery()
                .eq(BLevelDict::getDictType, dto.getDictType())
                .eq(BLevelDict::isDelete, Boolean.FALSE)
                .list().stream().map(BLevelDict::transShow).collect(Collectors.groupingBy(LevelDictVo::getParentId));
        workTypeGroup(workTypeGroup, MenuUtil.DEF_PARENT_ID);
        List<LevelDictVo> workTypeVoList = workTypeGroup.get(MenuUtil.DEF_PARENT_ID);
        sort(workTypeVoList);
        // 排序增强再返回
        return CommonResponse.success(workTypeVoList);
    }

    // 排序增强
    private void sort(List<LevelDictVo> workTypeVoList){
        if(CollectionUtil.isNotEmpty(workTypeVoList)){
            workTypeVoList.sort(Comparator.comparing(LevelDictVo::getSort));
        }
    }

    private void workTypeGroup(Map<Long, List<LevelDictVo>> workTypeGroup, Long parentId) {
        List<LevelDictVo> workTypeDTOList = workTypeGroup.get(parentId);
        if (CollectionUtil.isNotEmpty(workTypeDTOList)) {
            workTypeDTOList.sort(Comparator.comparing(LevelDictVo::getSort));
            AtomicInteger count = new AtomicInteger();
            workTypeDTOList.forEach(item -> {

                String appendStr = StrUtil.EMPTY;
                if (!parentId.equals(MenuUtil.DEF_PARENT_ID)) {
                    appendStr = item.getPath() + StrUtil.DOT;
                }
                item.setPath(appendStr + count.incrementAndGet());
                log.info("===>>>>>>>>> {}", item.getPath());
                List<LevelDictVo> childrenList = workTypeGroup.get(item.getId());
                if (CollectionUtil.isNotEmpty(childrenList)) {
                    childrenList.forEach(subItem -> {
                        subItem.setPath(item.getPath());
                    });
                    item.setChildren(childrenList);
                    workTypeGroup(workTypeGroup, item.getId());
                }
            });
        }
    }


    /**
     * 顺序交换
     * @param dto
     * @return
     */
    @PostMapping(value = "/sortSwap")
    @SatPermission(apiDesc = "列表查询", satellite = false)
    public CommonResponse<?> swapWorkTypeSortValues(@Valid @RequestBody SwapLevelDictDTO dto) {

        // 查询两个工作类型，包括它们的sort值，ID，和parent_id
        // 获取两个工作类型
        BLevelDict swapEntity = levelDictService.getById(dto.getSwapId());
        BLevelDict topEntity = null;
        boolean hasTopNode = ObjectUtil.isNotNull(dto.getTopId());
        if (hasTopNode) {
            topEntity = levelDictService.getById(dto.getTopId());
        }
        // 检查两个工作类型是否存在
        if (ObjectUtil.isNull(swapEntity) || (hasTopNode && ObjectUtil.isNull(topEntity))) {
            return CommonResponse.error("其中一个或两个ID不正确");
        }
        // 判断两个工作类型的父节点是否一致
        if (hasTopNode) {
            if (ObjectUtil.notEqual(topEntity.getParentId(), swapEntity.getParentId())
                || ObjectUtil.notEqual(topEntity.getDictType(), swapEntity.getDictType())) {
                return CommonResponse.error("两个字典的父节点不一致");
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
        levelDictService.updateById(swapEntity);
        levelDictService.updateLevelSort(swapEntity, oldSort, hasTopNode, moveUp);
        return CommonResponse.success();
    }

}