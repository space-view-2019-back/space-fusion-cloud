package com.sf.biz.controller;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.sf.biz.model.dto.budget.QueryBudgetConfigDTO;
import com.sf.biz.model.dto.budget.SaveBudgetConfigDTO;
import com.sf.biz.model.dto.budget.SwapBudgetConfigDTO;
import com.sf.biz.model.entity.BBudgetConfig;
import com.sf.biz.model.enums.BudgetConfigTypeEnum;
import com.sf.biz.model.enums.BudgetTypeEnum;
import com.sf.biz.model.enums.DataTypeEnum;
import com.sf.biz.model.vo.budget.BudgetConfigPreviewDetailVO;
import com.sf.biz.model.vo.budget.BudgetConfigPreviewVO;
import com.sf.biz.model.vo.budget.BudgetConfigVO;
import com.sf.biz.service.IBBudgetConfigService;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.utils.MenuUtil;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import io.swagger.v3.oas.annotations.Hidden;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 预算栏目配置
 */
@Hidden
@Slf4j
@RestController
@RequestMapping("/budgetConfig")
@SatPermission(apiDesc = "预算栏目配置")
public class BudgetConfigController {

    @Autowired
    private IBBudgetConfigService budgetConfigService;

    /**
     * 保存
     *
     * @param dto
     * @return
     */
    @PostMapping(value = "/save")
    @SatPermission(apiDesc = "保存")
    public CommonResponse<?> save(@RequestBody @Valid SaveBudgetConfigDTO dto) {
        BBudgetConfig budgetConfig = dto.transEty(SpaceFusionStpUtil.getLoginId());
        if (!dto.isAdd()) {
            BBudgetConfig cacheData = budgetConfigService.getById(budgetConfig.getId());
            if (ObjectUtil.isNull(cacheData)) {
                return CommonResponse.errorID();
            } else if (!cacheData.getParentId().equals(budgetConfig.getParentId())) {
                return CommonResponse.error("禁止改动层级");
            }
            budgetConfig.setParentId(cacheData.getParentId());
            budgetConfig.setBudgetType(cacheData.getBudgetType());
        } else {
            //添加计算层级和序号
            //        sort 重新计算
            Integer sort = budgetConfigService.calcSort(dto);
            Integer level = 1;

            if (dto.getParentId() > MenuUtil.DEF_PARENT_ID) {
                BBudgetConfig parentData = budgetConfigService.getById(budgetConfig.getParentId());
                if (ObjectUtil.isNull(parentData)) {
                    if (ObjectUtil.isNull(parentData)) {
                        return CommonResponse.error("parenId错误");
                    } else if (ObjectUtil.notEqual(budgetConfig.getBudgetType(), parentData.getBudgetType())) {
                        return CommonResponse.error("父节点类型不一致");
                    }
                }
                level = parentData.getLevel() + level;
            } else if (dto.getParentId() < MenuUtil.DEF_PARENT_ID) {
                return CommonResponse.error("parenId错误");
            }
            if (level > MenuUtil.MAX_LEVEL) {
                return CommonResponse.error(String.format("最大支持%s层级", MenuUtil.MAX_LEVEL));
            }
            budgetConfig.setSort(sort);
            budgetConfig.setLevel(level);
        }
        budgetConfigService.saveOrUpdate(budgetConfig);
        return CommonResponse.success();
    }


    /**
     * 删除
     *
     * @param id
     * @return
     */
    @PostMapping(value = "/remove")
    @SatPermission(apiDesc = "删除")
    public CommonResponse<?> remove(@RequestParam Long id) {
        if (budgetConfigService.lambdaQuery().eq(BBudgetConfig::getParentId, id).count() > 0) {
            return CommonResponse.error("请先移除字节点！！！");
        }
        budgetConfigService.removeById(id);
        return CommonResponse.success();
    }


    /**
     * 列表查询
     *
     * @param dto
     * @return
     */
    @PostMapping(value = "/list")
    @SatPermission(apiDesc = "列表查询")
    public CommonResponse<List<BudgetConfigVO>> showConfig(@RequestBody @Valid QueryBudgetConfigDTO dto) {
        Map<Long, List<BudgetConfigVO>> workTypeGroup = budgetConfigService.lambdaQuery()
                .eq(BBudgetConfig::getBudgetType, dto.getBudgetType())
                .list().stream().map(BBudgetConfig::transShow).collect(Collectors.groupingBy(BudgetConfigVO::getParentId));
        workTypeGroup(workTypeGroup, MenuUtil.DEF_PARENT_ID);
        List<BudgetConfigVO> workTypeVoList = workTypeGroup.get(MenuUtil.DEF_PARENT_ID);
        if (CollectionUtil.isNotEmpty(workTypeVoList)) {
            workTypeVoList.sort(Comparator.comparing(BudgetConfigVO::getSort));
        }
        // 排序增强再返回
        return CommonResponse.success(workTypeVoList);
    }

    private void workTypeGroup(Map<Long, List<BudgetConfigVO>> workTypeGroup, Long parentId) {
        List<BudgetConfigVO> workTypeDTOList = workTypeGroup.get(parentId);
        if (CollectionUtil.isNotEmpty(workTypeDTOList)) {
            workTypeDTOList.sort(Comparator.comparing(BudgetConfigVO::getSort));
            AtomicInteger count = new AtomicInteger();
            workTypeDTOList.forEach(item -> {
                List<BudgetConfigVO> childrenList = workTypeGroup.get(item.getId());
                if (CollectionUtil.isNotEmpty(childrenList)) {

                    item.setChildren(childrenList);
                    workTypeGroup(workTypeGroup, item.getId());
                }
            });
        }
    }


    /**
     * 顺序交换
     *
     * @param dto
     * @return
     */
    @PostMapping(value = "/sortSwap")
    @SatPermission(apiDesc = "顺序交换")
    public CommonResponse<?> swapWorkTypeSortValues(@Valid @RequestBody SwapBudgetConfigDTO dto) {

        // 查询两个工作类型，包括它们的sort值，ID，和parent_id
        // 获取两个工作类型
        BBudgetConfig swapEntity = budgetConfigService.getById(dto.getSwapId());
        BBudgetConfig topEntity = null;
        boolean hasTopNode = ObjectUtil.isNotNull(dto.getTopId());
        if (hasTopNode) {
            topEntity = budgetConfigService.getById(dto.getTopId());
        }
        // 检查两个工作类型是否存在
        if (ObjectUtil.isNull(swapEntity) || (hasTopNode && ObjectUtil.isNull(topEntity))) {
            return CommonResponse.error("其中一个或两个ID不正确");
        }
        // 判断两个工作类型的父节点是否一致
        if (hasTopNode) {
            if (ObjectUtil.notEqual(topEntity.getParentId(), swapEntity.getParentId())
                    || ObjectUtil.notEqual(topEntity.getBudgetType(), swapEntity.getBudgetType())) {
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
        budgetConfigService.updateById(swapEntity);
        budgetConfigService.updateLevelSort(swapEntity, oldSort, hasTopNode, moveUp);
        return CommonResponse.success();
    }

    /**
     * 预览
     *
     * @return
     */
    @PostMapping(value = "/preview")
    @SatPermission(apiDesc = "预览")
    public CommonResponse<BudgetConfigPreviewVO> preview(@RequestBody @Valid QueryBudgetConfigDTO dto) {
        BudgetConfigPreviewVO budgetConfigPreviewVO = new BudgetConfigPreviewVO();
        List<BBudgetConfig> budgetConfigs = budgetConfigService.lambdaQuery()
                .eq(BBudgetConfig::getBudgetType, dto.getBudgetType())
                .list();
        if (CollectionUtil.isEmpty(budgetConfigs)) {
            return CommonResponse.success(budgetConfigPreviewVO);
        }
        //生成Row序号
        Map<Long,Integer> budgetConfigMap =   budgetConfigs.stream().collect(Collectors.toMap(BBudgetConfig::getId, BBudgetConfig::getSort));
        budgetConfigs.forEach(item -> {
           item.initPreviewKey(budgetConfigMap.getOrDefault(item.getParentId(),1));
        });
        int maxLevel = budgetConfigs.stream().mapToInt(BBudgetConfig::getLevel)
                .max().orElseThrow();

        Map<Long, List<BudgetConfigPreviewDetailVO>> dataMap = new HashMap<>();
        long rows = budgetConfigs.stream().filter(item-> item.getLevel() == maxLevel)
                .count();
        for (long rowIdx = 1; rowIdx <= rows; rowIdx++) {
            dataMap.put(rows,new ArrayList<>());
        }

        List<BudgetConfigPreviewDetailVO> titleList = budgetConfigPreviewVO.getTitleList();

        for (int yIdx = 1; yIdx <= maxLevel; yIdx++) {
            titleList.add(new BudgetConfigPreviewDetailVO(yIdx,String.format("%s级预算科目",yIdx)));
        }

        List<BudgetConfigPreviewDetailVO> budgetConfigPreviewDetailVOList =   budgetConfigs.stream().map(BBudgetConfig::transPreview).toList();
        Map<Long, List<BudgetConfigPreviewDetailVO>> workTypeGroup = budgetConfigPreviewDetailVOList.stream().collect(Collectors.groupingBy(BudgetConfigPreviewDetailVO::getParentId));
        previewGroup(workTypeGroup, MenuUtil.DEF_PARENT_ID);
        List<BudgetConfigPreviewDetailVO> workTypeVoList = workTypeGroup.get(MenuUtil.DEF_PARENT_ID);
        budgetConfigPreviewVO.setDetailList(workTypeVoList);

        //版本列
        int versionSize = 0;
        if(BudgetTypeEnum.PROJECT.equals(dto.getBudgetType()) ){
            BudgetConfigPreviewDetailVO vo1 =   BudgetConfigPreviewDetailVO.makeCopy(maxLevel+1,"立项周期预算", DataTypeEnum.BIG_DECIMAL),
                    vo2 =  new BudgetConfigPreviewDetailVO(maxLevel+2,"立项周期测算过程",DataTypeEnum.STRING),

                    vo3 =  BudgetConfigPreviewDetailVO.makeCopy(maxLevel+versionSize+3,String.format("%s年度初始预算", LocalDate.now().getYear()), DataTypeEnum.BIG_DECIMAL),
                    vo4 = new BudgetConfigPreviewDetailVO(maxLevel+versionSize+4,"年度测算过程",DataTypeEnum.STRING);

            titleList.add(vo1);
            titleList.add(vo2);

            titleList.add(vo3);
            titleList.add(vo4);

            budgetConfigPreviewDetailVOList.stream().filter(item->item.getLevel().equals(maxLevel)).forEach(item->{
                item.getChildren().add(item.addChildren(vo1));
                item.getChildren().add(item.addChildren(vo2));
                item.getChildren().add(item.addChildren(vo3));
                item.getChildren().add(item.addChildren(vo4));
            });
        }else{
            BudgetConfigPreviewDetailVO
                    vo3 =  BudgetConfigPreviewDetailVO.makeCopy(maxLevel+versionSize+3,String.format("%s年度初始预算", LocalDate.now().getYear()), DataTypeEnum.BIG_DECIMAL),
                    vo4 = new BudgetConfigPreviewDetailVO(maxLevel+versionSize+4,"年度测算过程",DataTypeEnum.STRING);
            titleList.add(vo3);
            titleList.add(vo4);
            budgetConfigPreviewDetailVOList.stream().filter(item->item.getLevel().equals(maxLevel)).forEach(item->{
                item.getChildren().add(item.addChildren(vo3));
                item.getChildren().add(item.addChildren(vo4));
            });
        }

        budgetConfigPreviewDetailVOList.stream().filter(item -> BudgetConfigTypeEnum.ADD.equals(item.getConfigType())).forEach(item -> {
            item.getChildren().forEach(subItem -> {
                subItem.setConfigType(BudgetConfigTypeEnum.NORMAL);
                subItem.setName("--");
            });
        });

        budgetConfigPreviewDetailVOList.stream().filter(item -> BudgetConfigTypeEnum.TOTAL.equals(item.getConfigType())
                    || BudgetConfigTypeEnum.SUBTOTAL.equals(item.getConfigType())).forEach(item -> {
            item.getChildren().forEach(subItem -> {
                subItem.setConfigType(BudgetConfigTypeEnum.NORMAL);
            });
        });
        return CommonResponse.success(budgetConfigPreviewVO);
    }

    private void previewGroup(Map<Long, List<BudgetConfigPreviewDetailVO>> workTypeGroup, Long parentId) {
        List<BudgetConfigPreviewDetailVO> workTypeDTOList = workTypeGroup.get(parentId);
        if (CollectionUtil.isNotEmpty(workTypeDTOList)) {
            workTypeDTOList.sort(Comparator.comparing(BudgetConfigPreviewDetailVO::getSort));
            workTypeDTOList.forEach(item -> {
                List<BudgetConfigPreviewDetailVO> childrenList = workTypeGroup.get(item.getRowId());
                if (CollectionUtil.isNotEmpty(childrenList)) {
                    item.setChildren(childrenList);
                    previewGroup(workTypeGroup, item.getRowId());
                }
            });
        }
    }

}