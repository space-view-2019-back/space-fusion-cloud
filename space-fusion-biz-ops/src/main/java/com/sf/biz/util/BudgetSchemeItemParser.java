package com.sf.biz.util;

import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.sf.biz.model.entity.BBudgetConfig;
import com.sf.biz.model.entity.BBudgetScheme;
import com.sf.biz.model.entity.BBudgetSchemeItem;
import com.sf.biz.model.enums.BudgetItemSourceEnum;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 预算表格 JSON → 明细行
 * <p>
 * 表格结构约定：每个一级科目一行「科目行」（col_2 = --，金额是总额），
 * 有明细时科目行下面再跟若干明细行（col_2 = 明细名）。
 * 保存规则：
 * <ul>
 *     <li>科目行总额 == 明细合计 → 以明细为准；</li>
 *     <li>科目行总额 != 明细合计（用户改了总额）→ 以科目行为准，清空该科目明细；</li>
 *     <li>没有明细 → 只存科目行。</li>
 * </ul>
 * 老格式（立项周期预算/年度初始预算，没有「预算数」列）不还原。
 * </p>
 *
 * @author Wh
 * @since 2026-11-18
 */
public final class BudgetSchemeItemParser {

    private static final String NO_DETAIL = "--";

    /**
     * 科目总额与明细合计的允许误差
     */
    private static final BigDecimal TOTAL_TOLERANCE = new BigDecimal("0.01");

    private BudgetSchemeItemParser() {
    }

    /**
     * 解析整表 JSON 为明细行
     *
     * @param scheme  预算单
     * @param configs 模板科目
     * @param userId  当前用户
     * @return 明细行
     */
    public static List<BBudgetSchemeItem> parse(BBudgetScheme scheme, List<BBudgetConfig> configs, Long userId) {
        List<BBudgetSchemeItem> items = new ArrayList<>();
        if (scheme == null || StrUtil.isBlank(scheme.getSchemeJson())) {
            return items;
        }
        JSONObject root;
        try {
            root = JSON.parseObject(scheme.getSchemeJson());
        } catch (Exception e) {
            return items;
        }
        if (root == null) {
            return items;
        }
        JSONArray titleList = root.getJSONArray("titleList");
        JSONArray tableData = root.getJSONArray("tableData");
        if (titleList == null || tableData == null || tableData.isEmpty()) {
            return items;
        }

        int subjectColumns = 0;
        int amountColumn = 0;
        for (int idx = 0; idx < titleList.size(); idx++) {
            JSONObject title = titleList.getJSONObject(idx);
            String name = title.getString("name");
            String groupName = title.getString("groupName");
            if (name != null && name.contains("预算科目")) {
                subjectColumns++;
            }
            if (amountColumn == 0 && name != null && "预算数".equals(name.trim())
                    && (groupName == null || "本年".equals(groupName))) {
                Integer columnId = title.getInteger("columnId");
                amountColumn = columnId == null ? 0 : columnId;
            }
        }
        // 老格式没有「预算数」列，直接跳过，避免误写明细
        if (subjectColumns == 0 || amountColumn == 0) {
            return items;
        }

        // 先按科目分组，再决定用科目总额还是明细
        Map<Long, List<RawRow>> group = new LinkedHashMap<>();
        for (int idx = 0; idx < tableData.size(); idx++) {
            JSONObject row = tableData.getJSONObject(idx);
            if (isSummaryRow(row)) {
                continue;
            }
            RawRow raw = readRow(row, configs, subjectColumns, amountColumn);
            if (raw != null) {
                group.computeIfAbsent(raw.configId, key -> new ArrayList<>()).add(raw);
            }
        }

        int sort = 1;
        for (List<RawRow> rows : group.values()) {
            List<RawRow> details = rows.stream().filter(row -> StrUtil.isNotBlank(row.detailName)).toList();
            RawRow subjectRow = rows.stream().filter(row -> StrUtil.isBlank(row.detailName)).findFirst().orElse(null);
            if (details.isEmpty()) {
                if (subjectRow != null) {
                    items.add(toItem(subjectRow, scheme, userId, sort++));
                }
                continue;
            }
            BigDecimal detailSum = sum(details);
            boolean totalEdited = subjectRow != null && subjectRow.amount != null && detailSum != null
                    && subjectRow.amount.subtract(detailSum).abs().compareTo(TOTAL_TOLERANCE) > 0;
            if (totalEdited) {
                // 用户直接改了科目总额：以总额为准，明细视为被清空
                items.add(toItem(subjectRow, scheme, userId, sort++));
                continue;
            }
            for (RawRow detail : details) {
                items.add(toItem(detail, scheme, userId, sort++));
            }
        }
        return items;
    }

    /**
     * 读取一行
     */
    private static RawRow readRow(JSONObject row, List<BBudgetConfig> configs,
                                  int subjectColumns, int amountColumn) {
        String prefix = "col_" + subjectColumns;
        Long rowConfigId = row.getLong(prefix + "_rowId");
        String detailName = subjectColumns >= 2 ? row.getString("col_2") : null;
        if (StrUtil.isBlank(detailName) || NO_DETAIL.equals(detailName)) {
            detailName = null;
        }
        BBudgetConfig config = rowConfigId == null ? null
                : configs.stream().filter(item -> item.getId().equals(rowConfigId)).findFirst().orElse(null);
        if (config == null) {
            // 前端新增行可能没带 rowId，退化为按科目名匹配
            String rowConfigName = BudgetNameUtil.normalize(row.getString("col_1"));
            config = configs.stream()
                    .filter(item -> BudgetNameUtil.normalize(item.getName()).equals(rowConfigName))
                    .findFirst().orElse(null);
        }
        if (config != null && !ObjectUtil.equal(config.getAllowDetail(), 1)) {
            detailName = null;
        }
        Long configId = rowConfigId == null && config != null ? config.getId() : rowConfigId;
        if (configId == null && StrUtil.isBlank(row.getString("col_1"))) {
            return null;
        }
        BigDecimal amount = row.getBigDecimal("col_" + amountColumn);
        BigDecimal execAmount = row.getBigDecimal("col_" + (amountColumn + 1));
        // 没有任何金额的行不落明细（空科目由前端需要时再添加）
        if (amount == null && execAmount == null) {
            return null;
        }
        RawRow raw = new RawRow();
        raw.configId = configId == null ? -1L : configId;
        raw.configName = config == null ? row.getString("col_1") : config.getName();
        raw.detailName = detailName;
        raw.amount = amount;
        raw.execAmount = execAmount;
        return raw;
    }

    /**
     * 明细金额合计
     */
    private static BigDecimal sum(List<RawRow> details) {
        BigDecimal total = null;
        for (RawRow row : details) {
            if (row.amount != null) {
                total = total == null ? row.amount : total.add(row.amount);
            }
        }
        return total;
    }

    /**
     * 转明细实体
     */
    private static BBudgetSchemeItem toItem(RawRow row, BBudgetScheme scheme, Long userId, int sort) {
        BBudgetSchemeItem item = new BBudgetSchemeItem();
        item.setSchemeId(scheme.getId());
        item.setProjectId(scheme.getProjectId());
        item.setBudgetYear(scheme.getBudgetYear());
        item.setBudgetTemplateId(scheme.getBudgetTemplateId());
        item.setConfigId(row.configId == null || row.configId < 0 ? null : row.configId);
        item.setConfigPath(row.detailName == null ? row.configName : row.configName + "/" + row.detailName);
        item.setDetailName(row.detailName);
        item.setLevel(row.detailName == null ? 1 : 2);
        item.setAmount(row.amount);
        item.setExecAmount(row.execAmount);
        item.setSource(BudgetItemSourceEnum.MANUAL);
        item.setSort(sort);
        item.pushCreatedInfo(userId);
        return item;
    }

    /**
     * 汇总行判断：历史小计/合计行直接跳过（新结构里科目总额行是 SUBJECT，需保留）
     */
    private static boolean isSummaryRow(JSONObject row) {
        String rowType = row.getString(BudgetSchemeJsonBuilder.ROW_TYPE_FIELD);
        if (BudgetSchemeJsonBuilder.ROW_TYPE_SUBTOTAL.equalsIgnoreCase(rowType)) {
            return true;
        }
        if ("TOTAL".equalsIgnoreCase(rowType)) {
            return true;
        }
        Integer configType = row.getInteger("col_1_configType");
        return configType != null && (configType == 1 || configType == 2);
    }

    /**
     * 解析中间行
     */
    private static class RawRow {
        private Long configId;
        private String configName;
        private String detailName;
        private BigDecimal amount;
        private BigDecimal execAmount;
    }

}
