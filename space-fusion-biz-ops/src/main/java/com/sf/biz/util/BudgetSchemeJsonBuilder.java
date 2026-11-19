package com.sf.biz.util;

import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.sf.biz.model.entity.BBudgetConfig;
import com.sf.biz.model.entity.BBudgetSchemeItem;
import com.sf.biz.model.enums.BudgetConfigTypeEnum;
import com.sf.core.utils.JacksonUtil;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 预算表格 JSON 构建器
 * <p>
 * 输出结构与预算编制页/分析表一致：
 * <pre>
 * titleList: [1级预算科目, 2级预算科目(明细列), 本年预算数, 完成数, 差额, 完成率]
 * tableData: [{col_1: 材料费, col_2: 星敏感器, col_3: 预算数, col_4: 完成数, col_5: 差额, col_6: 完成率, ...}]
 * </pre>
 * 明细列只在模板存在 allow_detail 科目时输出；没有明细的科目统一填 "--"。
 * </p>
 *
 * @author Wh
 * @since 2026-11-18
 */
public final class BudgetSchemeJsonBuilder {

    /**
     * 金额列固定 4 列：预算数、完成数、差额、完成率
     */
    public static final int AMOUNT_COLUMN_SIZE = 4;

    private static final String NO_DETAIL = "--";

    /**
     * 行类型标记
     */
    public static final String ROW_TYPE_FIELD = "_rowType";

    /**
     * 科目行标记：该行是「材料费」这一行，金额 = 明细合计，保存时可作为总额覆盖明细
     */
    public static final String ROW_TYPE_SUBJECT = "SUBJECT";

    /**
     * 历史小计行标记（已废弃，解析时仍兼容跳过）
     */
    public static final String ROW_TYPE_SUBTOTAL = "SUBTOTAL";

    private BudgetSchemeJsonBuilder() {
    }

    /**
     * 模板科目最大层级
     */
    public static int maxConfigLevel(List<BBudgetConfig> configs) {
        return configs.stream()
                .map(BBudgetConfig::getLevel)
                .filter(ObjectUtil::isNotNull)
                .max(Integer::compareTo)
                .orElse(1);
    }

    /**
     * 是否存在允许动态明细的科目
     */
    public static boolean hasDetailConfig(List<BBudgetConfig> configs) {
        return configs.stream().anyMatch(item -> ObjectUtil.equal(item.getAllowDetail(), 1));
    }

    /**
     * 有效科目列数 = 模板层级 +（存在明细科目 ? 1 : 0）
     */
    public static int effectiveSubjectLevels(List<BBudgetConfig> configs) {
        return maxConfigLevel(configs) + (hasDetailConfig(configs) ? 1 : 0);
    }

    /**
     * 构建预算表格 JSON
     *
     * @param configs 模板科目
     * @param items   预算明细
     * @return JSON 字符串
     */
    public static String build(List<BBudgetConfig> configs, List<BBudgetSchemeItem> items) {
        int subjectLevels = effectiveSubjectLevels(configs);
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("titleList", buildTitleList(subjectLevels));
        root.put("tableData", buildTableData(configs, items, subjectLevels));
        return JacksonUtil.toJsonString(root);
    }

    /**
     * 表头
     */
    public static List<Map<String, Object>> buildTitleList(int subjectLevels) {
        List<Map<String, Object>> titleList = new ArrayList<>();
        for (int level = 1; level <= subjectLevels; level++) {
            Map<String, Object> title = new LinkedHashMap<>();
            title.put("columnId", level);
            title.put("name", String.format("%s级预算科目", level));
            title.put("configType", BudgetConfigTypeEnum.NORMAL.getType());
            title.put("operationType", 0);
            title.put("children", new ArrayList<>());
            titleList.add(title);
        }
        int base = subjectLevels;
        titleList.add(amountColumn(base + 1, "预算数", BudgetConfigTypeEnum.COPY));
        titleList.add(amountColumn(base + 2, "完成数", BudgetConfigTypeEnum.NORMAL));
        titleList.add(amountColumn(base + 3, "差额", BudgetConfigTypeEnum.COMPUTED));
        titleList.add(amountColumn(base + 4, "完成率", BudgetConfigTypeEnum.COMPUTED));
        return titleList;
    }

    private static Map<String, Object> amountColumn(int columnId, String name, BudgetConfigTypeEnum configType) {
        Map<String, Object> title = new LinkedHashMap<>();
        title.put("columnId", columnId);
        title.put("name", name);
        title.put("groupName", "本年");
        title.put("configType", configType.getType());
        title.put("dataType", 0);
        title.put("operationType", 0);
        title.put("children", new ArrayList<>());
        return title;
    }

    /**
     * 表体：一级科目为行，明细为第二列
     */
    public static List<Map<String, Object>> buildTableData(List<BBudgetConfig> configs,
                                                           List<BBudgetSchemeItem> items,
                                                           int subjectLevels) {
        List<Map<String, Object>> tableData = new ArrayList<>();
        Map<Long, List<BBudgetSchemeItem>> itemGroup = items.stream()
                .filter(item -> item.getConfigId() != null)
                .collect(Collectors.groupingBy(BBudgetSchemeItem::getConfigId));

        List<BBudgetConfig> sortedConfigs = configs.stream()
                .filter(item -> ObjectUtil.isNull(item.getParentId()) || item.getParentId() <= 0L)
                .sorted(Comparator.comparing(BBudgetConfig::getSort, Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();

        for (BBudgetConfig config : sortedConfigs) {
            List<BBudgetSchemeItem> configItems = itemGroup.getOrDefault(config.getId(), new ArrayList<>());
            // 模板里有、数据里没有（或金额全空）的科目不生成行，前端需要时自行添加
            boolean hasValue = configItems.stream()
                    .anyMatch(item -> item.getAmount() != null || item.getExecAmount() != null);
            if (!hasValue) {
                continue;
            }
            boolean hasDetail = configItems.stream().anyMatch(item -> StrUtil.isNotBlank(item.getDetailName()));
            if (hasDetail) {
                // 有明细时，科目行自身就是总额（对应 Excel 里「材料费」这一行），明细挂在它下面
                tableData.add(buildSubjectRow(config, configItems, subjectLevels));
                configItems.stream()
                        .filter(item -> StrUtil.isNotBlank(item.getDetailName()))
                        .sorted(Comparator.comparing(BBudgetSchemeItem::getSort, Comparator.nullsLast(Comparator.naturalOrder())))
                        .forEach(item -> tableData.add(buildRow(config, item.getDetailName(),
                                item.getAmount(), item.getExecAmount(), subjectLevels)));
            } else {
                configItems.stream()
                        .sorted(Comparator.comparing(BBudgetSchemeItem::getSort, Comparator.nullsLast(Comparator.naturalOrder())))
                        .forEach(item -> tableData.add(buildRow(config, item.getDetailName(),
                                item.getAmount(), item.getExecAmount(), subjectLevels)));
            }
        }
        return tableData;
    }

    /**
     * 科目行（有明细时的总额行）：金额 = 该科目下全部明细之和，前端可改；
     * 保存时若改过的总额与明细合计不一致，以总额为准并清空明细。
     */
    private static Map<String, Object> buildSubjectRow(BBudgetConfig config, List<BBudgetSchemeItem> items,
                                                       int subjectLevels) {
        BigDecimal amount = sum(items, false);
        BigDecimal execAmount = sum(items, true);
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("col_1", config.getName());
        row.put("col_1_configType", BudgetConfigTypeEnum.NORMAL.getType());
        row.put("col_1_rowId", config.getId());
        if (subjectLevels > 1) {
            row.put("col_2", NO_DETAIL);
            row.put("col_2_configType", BudgetConfigTypeEnum.NORMAL.getType());
            row.put("col_2_rowId", config.getId());
        }
        int base = subjectLevels;
        row.put("col_" + (base + 1), amount);
        row.put("col_" + (base + 1) + "_configType", BudgetConfigTypeEnum.INPUT.getType());
        row.put("col_" + (base + 1) + "_rowId", config.getId());
        row.put("col_" + (base + 2), execAmount);
        row.put("col_" + (base + 2) + "_configType", BudgetConfigTypeEnum.NORMAL.getType());
        row.put("col_" + (base + 3), BudgetAmountUtil.diff(amount, execAmount));
        row.put("col_" + (base + 3) + "_configType", BudgetConfigTypeEnum.COMPUTED.getType());
        row.put("col_" + (base + 4), BudgetAmountUtil.rate(amount, execAmount));
        row.put("col_" + (base + 4) + "_configType", BudgetConfigTypeEnum.COMPUTED.getType());
        row.put(ROW_TYPE_FIELD, ROW_TYPE_SUBJECT);
        row.put("_uniqueId", IdUtil.fastSimpleUUID());
        return row;
    }

    /**
     * 汇总金额：忽略 null，全为 null 时返回 null
     */
    private static BigDecimal sum(List<BBudgetSchemeItem> items, boolean execAmount) {
        BigDecimal total = null;
        for (BBudgetSchemeItem item : items) {
            BigDecimal value = execAmount ? item.getExecAmount() : item.getAmount();
            if (value != null) {
                total = total == null ? value : total.add(value);
            }
        }
        return total;
    }

    private static Map<String, Object> buildRow(BBudgetConfig config, String detailName,
                                                BigDecimal amount, BigDecimal execAmount, int subjectLevels) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("col_1", config.getName());
        row.put("col_1_configType", BudgetConfigTypeEnum.NORMAL.getType());
        row.put("col_1_rowId", config.getId());
        if (subjectLevels > 1) {
            row.put("col_2", detailName == null ? NO_DETAIL : detailName);
            row.put("col_2_configType", BudgetConfigTypeEnum.NORMAL.getType());
            row.put("col_2_rowId", config.getId());
        }
        int base = subjectLevels;
        row.put("col_" + (base + 1), amount);
        row.put("col_" + (base + 1) + "_configType", BudgetConfigTypeEnum.INPUT.getType());
        row.put("col_" + (base + 1) + "_rowId", config.getId());
        row.put("col_" + (base + 2), execAmount);
        row.put("col_" + (base + 2) + "_configType", BudgetConfigTypeEnum.NORMAL.getType());
        row.put("col_" + (base + 3), BudgetAmountUtil.diff(amount, execAmount));
        row.put("col_" + (base + 3) + "_configType", BudgetConfigTypeEnum.COMPUTED.getType());
        row.put("col_" + (base + 4), BudgetAmountUtil.rate(amount, execAmount));
        row.put("col_" + (base + 4) + "_configType", BudgetConfigTypeEnum.COMPUTED.getType());
        if (detailName == null) {
            row.put(ROW_TYPE_FIELD, ROW_TYPE_SUBJECT);
        }
        row.put("_uniqueId", IdUtil.fastSimpleUUID());
        return row;
    }

}
