package com.sf.biz.controller;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.sf.biz.model.dto.budget.QueryBudgetConfigDTO;
import com.sf.biz.model.dto.budget.SaveBudgetConfigDTO;
import com.sf.biz.model.dto.budget.SwapBudgetConfigDTO;
import com.sf.biz.model.entity.BBudgetConfig;
import com.sf.biz.model.entity.BBudgetSchemeItem;
import com.sf.biz.model.enums.BudgetConfigTypeEnum;
import com.sf.biz.model.enums.DataTypeEnum;
import com.sf.biz.model.vo.budget.BudgetConfigPreviewDetailVO;
import com.sf.biz.model.vo.budget.BudgetConfigPreviewVO;
import com.sf.biz.model.vo.budget.BudgetConfigVO;
import com.sf.biz.service.IBBudgetConfigService;
import com.sf.biz.service.IBBudgetDetailDictService;
import com.sf.biz.service.IBBudgetSchemeItemService;
import com.sf.biz.service.IBBudgetTemplateService;
import com.sf.biz.util.BudgetAmountUtil;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.vo.VueSelectVO;
import com.sf.core.utils.MenuUtil;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 预算科目配置
 * <p>科目树按预算模板（b_budget_template）隔离，一棵科目树归属一个模板。</p>
 * <p>
 * 模板只维护一级科目；允许明细的科目（allow_detail=1）在预览时展开为动态明细行，
 * 明细作为填报数据（b_budget_scheme_item）存放，不入模板。
 * </p>
 */
@Slf4j
@RestController
@RequestMapping("/budgetConfig")
@SatPermission(apiDesc = "预算栏目配置")

public class BudgetConfigController {

    /**
     * 预算科目最大层级（1 级 / 2 级 / 3 级 / 4 级）
     */
    private static final int BUDGET_MAX_LEVEL = 4;

    /**
     * 金额列分组：本年
     */
    private static final String GROUP_CURRENT = "本年";

    /**
     * 金额列分组：上年
     */
    private static final String GROUP_LAST = "上年";



    @Autowired
    private IBBudgetConfigService budgetConfigService;

    @Autowired
    private IBBudgetTemplateService budgetTemplateService;

    @Autowired
    private IBBudgetSchemeItemService budgetSchemeItemService;

    @Autowired
    private IBBudgetDetailDictService budgetDetailDictService;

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
            budgetConfig.setBudgetTemplateId(cacheData.getBudgetTemplateId());
            // 编辑时未传的扩展字段保持原值，避免把编码/别名/明细开关清空
            if (dto.getCode() == null) {
                budgetConfig.setCode(cacheData.getCode());
            }
            if (dto.getAllowDetail() == null) {
                budgetConfig.setAllowDetail(cacheData.getAllowDetail());
            }
            if (dto.getMatchAlias() == null) {
                budgetConfig.setMatchAlias(cacheData.getMatchAlias());
            }
        } else {
            // 模板必须存在
            if (ObjectUtil.isNull(budgetTemplateService.getById(dto.getBudgetTemplateId()))) {
                return CommonResponse.error("预算模板不存在");
            }
            //添加计算层级和序号
            //        sort 重新计算
            Integer sort = budgetConfigService.calcSort(dto);
            Integer level = 1;

            if (dto.getParentId() > MenuUtil.DEF_PARENT_ID) {
                BBudgetConfig parentData = budgetConfigService.getById(budgetConfig.getParentId());
                if (ObjectUtil.isNull(parentData)) {
                    return CommonResponse.error("parenId错误");
                }
                if (ObjectUtil.notEqual(budgetConfig.getBudgetTemplateId(), parentData.getBudgetTemplateId())) {
                    return CommonResponse.error("父节点所属模板不一致");
                }
                level = parentData.getLevel() + level;
            } else if (dto.getParentId() < MenuUtil.DEF_PARENT_ID) {
                return CommonResponse.error("parenId错误");
            }
            if (level > BUDGET_MAX_LEVEL) {
                return CommonResponse.error(String.format("最大支持%s层级", BUDGET_MAX_LEVEL));
            }
            budgetConfig.setSort(sort);
            budgetConfig.setLevel(level);
        }
        // 模板内科目编码唯一
        if (StrUtil.isNotBlank(budgetConfig.getCode())) {
            long sameCode = budgetConfigService.lambdaQuery()
                    .eq(BBudgetConfig::getBudgetTemplateId, budgetConfig.getBudgetTemplateId())
                    .eq(BBudgetConfig::getCode, budgetConfig.getCode())
                    .ne(ObjectUtil.isNotNull(budgetConfig.getId()), BBudgetConfig::getId, budgetConfig.getId())
                    .count();
            if (sameCode > 0) {
                return CommonResponse.error("科目编码已存在");
            }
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
        long itemCount = budgetSchemeItemService.lambdaQuery()
                .eq(BBudgetSchemeItem::getConfigId, id)
                .count();
        if (itemCount > 0) {
            return CommonResponse.error("该科目已被预算数据引用，不可删除");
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
                .eq(BBudgetConfig::getBudgetTemplateId, dto.getBudgetTemplateId())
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
                    || ObjectUtil.notEqual(topEntity.getBudgetTemplateId(), swapEntity.getBudgetTemplateId())) {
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
     * <p>
     * 列结构：N 级预算科目（模板层级 + 明细列）+「本年」4 列（预算数/完成数/差额/完成率）；
     * 传 budgetYear 时额外输出「上年」4 列；传 projectId + budgetYear 时带出已填值并展开动态明细。
     * </p>
     *
     * @return 预览表结构
     */
    @PostMapping(value = "/preview")
    @SatPermission(apiDesc = "预览")
    public CommonResponse<BudgetConfigPreviewVO> preview(@RequestBody @Valid QueryBudgetConfigDTO dto) {
        BudgetConfigPreviewVO budgetConfigPreviewVO = new BudgetConfigPreviewVO();
        List<BBudgetConfig> budgetConfigs = budgetConfigService.lambdaQuery()
                .eq(BBudgetConfig::getBudgetTemplateId, dto.getBudgetTemplateId())
                .list();
        if (CollectionUtil.isEmpty(budgetConfigs)) {
            return CommonResponse.success(budgetConfigPreviewVO);
        }

        int maxLevel = budgetConfigs.stream()
                .map(BBudgetConfig::getLevel)
                .filter(ObjectUtil::isNotNull)
                .max(Integer::compareTo)
                .orElse(1);
        boolean hasDetail = budgetConfigs.stream().anyMatch(item -> ObjectUtil.equal(item.getAllowDetail(), 1));
        int subjectLevels = maxLevel + (hasDetail ? 1 : 0);
        Integer budgetYear = dto.getBudgetYear();
        boolean withLastYear = budgetYear != null;

        // 已填值：本年 + 上年
        Map<String, BBudgetSchemeItem> currentItems = loadItems(dto.getProjectId(), budgetYear);
        Map<String, BBudgetSchemeItem> lastItems = withLastYear
                ? loadItems(dto.getProjectId(), budgetYear - 1) : Collections.emptyMap();

        // 表头
        List<BudgetConfigPreviewDetailVO> titleList = budgetConfigPreviewVO.getTitleList();
        for (int level = 1; level <= subjectLevels; level++) {
            titleList.add(new BudgetConfigPreviewDetailVO(level, String.format("%s级预算科目", level)));
        }
        int columnId = subjectLevels + 1;
        if (withLastYear) {
            columnId = appendAmountColumns(titleList, columnId, GROUP_LAST);
        }
        appendAmountColumns(titleList, columnId, GROUP_CURRENT);

        // 科目树
        Map<Long, List<BBudgetConfig>> configGroup = budgetConfigs.stream()
                .collect(Collectors.groupingBy(item -> ObjectUtil.isNull(item.getParentId())
                        ? MenuUtil.DEF_PARENT_ID : item.getParentId()));
        List<BudgetConfigPreviewDetailVO> rowList = new ArrayList<>();
        List<BBudgetConfig> roots = configGroup.getOrDefault(MenuUtil.DEF_PARENT_ID, Collections.emptyList());
        roots.stream()
                .sorted(Comparator.comparing(BBudgetConfig::getSort, Comparator.nullsLast(Comparator.naturalOrder())))
                .forEach(item -> rowList.add(buildConfigRow(item, MenuUtil.DEF_PARENT_ID, configGroup,
                        subjectLevels, currentItems, lastItems, withLastYear)));
        budgetConfigPreviewVO.setDetailList(rowList);
        return CommonResponse.success(budgetConfigPreviewVO);
    }

    /**
     * 常用明细下拉（导入/手工沉淀）
     */
    @Operation(summary = "常用明细下拉", description = "按使用次数倒序返回该科目下已填写过的明细，用于下拉与自动补全")
    @PostMapping(value = "/detailOptions")
    @SatPermission(apiDesc = "常用明细下拉")
    public CommonResponse<List<VueSelectVO>> detailOptions(
            @Parameter(description = "预算模板ID", required = true) @RequestParam("budgetTemplateId") Long budgetTemplateId,
            @Parameter(description = "一级科目ID") @RequestParam(value = "configId", required = false) Long configId,
            @Parameter(description = "关键字") @RequestParam(value = "keyword", required = false) String keyword,
            @Parameter(description = "条数") @RequestParam(value = "limit", required = false) Integer limit) {
        return CommonResponse.success(budgetDetailDictService.options(budgetTemplateId, configId, keyword, limit));
    }

    /**
     * 递归构建科目行
     */
    private BudgetConfigPreviewDetailVO buildConfigRow(BBudgetConfig config, Long parentId,
                                                       Map<Long, List<BBudgetConfig>> configGroup,
                                                       int subjectLevels,
                                                       Map<String, BBudgetSchemeItem> currentItems,
                                                       Map<String, BBudgetSchemeItem> lastItems,
                                                       boolean withLastYear) {
        int level = ObjectUtil.isNull(config.getLevel()) ? 1 : config.getLevel();
        BudgetConfigPreviewDetailVO row = new BudgetConfigPreviewDetailVO(config.getConfigType(), config.getName(),
                config.getId(), parentId, level, config.getSort());
        List<BBudgetConfig> children = configGroup.getOrDefault(config.getId(), Collections.emptyList());
        if (CollectionUtil.isNotEmpty(children)) {
            children.stream()
                    .sorted(Comparator.comparing(BBudgetConfig::getSort, Comparator.nullsLast(Comparator.naturalOrder())))
                    .forEach(child -> row.getChildren().add(buildConfigRow(child, config.getId(), configGroup,
                            subjectLevels, currentItems, lastItems, withLastYear)));
            return row;
        }
        // 叶子：展开明细行 + 金额列
        if (subjectLevels > level) {
            // 科目行自身挂总额（可编辑），明细是它的拆分
            appendSubtotalCells(row.getValueList(), config.getId(), subjectLevels,
                    currentItems, lastItems, withLastYear);
            for (String detailName : resolveDetailNames(config, currentItems, lastItems)) {
                if (StrUtil.isBlank(detailName)) {
                    continue;
                }
                BudgetConfigPreviewDetailVO detailRow = new BudgetConfigPreviewDetailVO(BudgetConfigTypeEnum.NORMAL,
                        detailName, config.getId(), config.getId(), subjectLevels, row.getSort());
                appendAmountCells(detailRow, config.getId(), detailName, subjectLevels,
                        currentItems, lastItems, withLastYear);
                row.getChildren().add(detailRow);
            }
        } else {
            appendAmountCells(row, config.getId(), null, subjectLevels, currentItems, lastItems, withLastYear);
        }
        return row;
    }

    /**
     * 解析明细名：本年 + 上年出现过的明细，去重；没有明细时返回 [null]（占位 --）
     */
    private List<String> resolveDetailNames(BBudgetConfig config,
                                            Map<String, BBudgetSchemeItem> currentItems,
                                            Map<String, BBudgetSchemeItem> lastItems) {
        if (!ObjectUtil.equal(config.getAllowDetail(), 1)) {
            return Collections.singletonList(null);
        }
        LinkedHashSet<String> names = new LinkedHashSet<>();
        String prefix = config.getId() + "|";
        currentItems.keySet().stream().filter(key -> key.startsWith(prefix))
                .map(key -> key.substring(prefix.length())).filter(StrUtil::isNotBlank).forEach(names::add);
        lastItems.keySet().stream().filter(key -> key.startsWith(prefix))
                .map(key -> key.substring(prefix.length())).filter(StrUtil::isNotBlank).forEach(names::add);
        if (names.isEmpty()) {
            return Collections.singletonList(null);
        }
        return new ArrayList<>(names);
    }

    /**
     * 追加金额列单元格
     */
    private void appendAmountCells(BudgetConfigPreviewDetailVO row, Long configId, String detailName,
                                   int subjectLevels, Map<String, BBudgetSchemeItem> currentItems,
                                   Map<String, BBudgetSchemeItem> lastItems, boolean withLastYear) {
        int columnId = subjectLevels + 1;
        if (withLastYear) {
            appendGroupCells(row.getChildren(), columnId, findItem(lastItems, configId, detailName));
            columnId += 4;
        }
        appendGroupCells(row.getChildren(), columnId, findItem(currentItems, configId, detailName));
    }

    private void appendGroupCells(List<BudgetConfigPreviewDetailVO> cells, int columnId, BBudgetSchemeItem item) {
        BigDecimal amount = item == null ? null : item.getAmount();
        BigDecimal execAmount = item == null ? null : item.getExecAmount();
        appendGroupCells(cells, columnId, amount, execAmount, BudgetConfigTypeEnum.INPUT);
    }

    private void appendGroupCells(List<BudgetConfigPreviewDetailVO> cells, int columnId,
                                  BigDecimal amount, BigDecimal execAmount, BudgetConfigTypeEnum amountType) {
        cells.add(createCell(columnId, amount, amountType));
        cells.add(createCell(columnId + 1, execAmount, BudgetConfigTypeEnum.NORMAL));
        cells.add(createCell(columnId + 2, BudgetAmountUtil.diff(amount, execAmount),
                BudgetConfigTypeEnum.COMPUTED));
        cells.add(createCell(columnId + 3, BudgetAmountUtil.rate(amount, execAmount),
                BudgetConfigTypeEnum.COMPUTED));
    }

    /**
     * 科目行总额单元格：该科目下全部明细之和（上年只读，本年可编辑）
     */
    private void appendSubtotalCells(List<BudgetConfigPreviewDetailVO> cells, Long configId, int subjectLevels,
                                     Map<String, BBudgetSchemeItem> currentItems,
                                     Map<String, BBudgetSchemeItem> lastItems, boolean withLastYear) {
        int columnId = subjectLevels + 1;
        if (withLastYear) {
            BigDecimal[] lastSum = sumByConfig(lastItems, configId);
            appendGroupCells(cells, columnId, lastSum[0], lastSum[1], BudgetConfigTypeEnum.NORMAL);
            columnId += 4;
        }
        BigDecimal[] currentSum = sumByConfig(currentItems, configId);
        appendGroupCells(cells, columnId, currentSum[0], currentSum[1], BudgetConfigTypeEnum.INPUT);
    }

    /**
     * 按科目汇总明细：[预算数合计, 完成数合计]，全为 null 时返回 null
     */
    private BigDecimal[] sumByConfig(Map<String, BBudgetSchemeItem> items, Long configId) {
        String prefix = configId + "|";
        BigDecimal amount = null;
        BigDecimal execAmount = null;
        for (Map.Entry<String, BBudgetSchemeItem> entry : items.entrySet()) {
            if (!entry.getKey().startsWith(prefix)) {
                continue;
            }
            BBudgetSchemeItem item = entry.getValue();
            if (item.getAmount() != null) {
                amount = amount == null ? item.getAmount() : amount.add(item.getAmount());
            }
            if (item.getExecAmount() != null) {
                execAmount = execAmount == null ? item.getExecAmount() : execAmount.add(item.getExecAmount());
            }
        }
        return new BigDecimal[]{amount, execAmount};
    }

    private BudgetConfigPreviewDetailVO createCell(int columnId, BigDecimal value, BudgetConfigTypeEnum configType) {
        BudgetConfigPreviewDetailVO cell = new BudgetConfigPreviewDetailVO(columnId, StrUtil.EMPTY);
        cell.setConfigType(configType);
        cell.setDataType(DataTypeEnum.BIG_DECIMAL);
        cell.setValue(value == null ? null : value.stripTrailingZeros().toPlainString());
        return cell;
    }

    private int appendAmountColumns(List<BudgetConfigPreviewDetailVO> titleList, int startColumnId, String groupName) {
        titleList.add(createTitle(startColumnId, "预算数", groupName, BudgetConfigTypeEnum.COPY));
        titleList.add(createTitle(startColumnId + 1, "完成数", groupName, BudgetConfigTypeEnum.NORMAL));
        titleList.add(createTitle(startColumnId + 2, "差额", groupName, BudgetConfigTypeEnum.COMPUTED));
        titleList.add(createTitle(startColumnId + 3, "完成率", groupName, BudgetConfigTypeEnum.COMPUTED));
        return startColumnId + 4;
    }

    private BudgetConfigPreviewDetailVO createTitle(int columnId, String name, String groupName,
                                                    BudgetConfigTypeEnum configType) {
        BudgetConfigPreviewDetailVO title = new BudgetConfigPreviewDetailVO(columnId, name, DataTypeEnum.BIG_DECIMAL);
        title.setConfigType(configType);
        title.setGroupName(groupName);
        return title;
    }

    private BBudgetSchemeItem findItem(Map<String, BBudgetSchemeItem> items, Long configId, String detailName) {
        return items.get(configId + "|" + (detailName == null ? StrUtil.EMPTY : detailName));
    }

    /**
     * 加载某项目某年度的明细，key = configId|detailName
     */
    private Map<String, BBudgetSchemeItem> loadItems(Long projectId, Integer budgetYear) {
        if (projectId == null || budgetYear == null) {
            return Collections.emptyMap();
        }
        return budgetSchemeItemService.lambdaQuery()
                .eq(BBudgetSchemeItem::getProjectId, projectId)
                .eq(BBudgetSchemeItem::getBudgetYear, budgetYear)
                .list()
                .stream()
                .collect(Collectors.toMap(
                        item -> item.getConfigId() + "|" + (item.getDetailName() == null ? StrUtil.EMPTY : item.getDetailName()),
                        item -> item, (a, b) -> b));
    }

}
