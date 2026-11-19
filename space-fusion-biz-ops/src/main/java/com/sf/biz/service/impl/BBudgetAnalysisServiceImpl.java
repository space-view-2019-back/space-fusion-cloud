package com.sf.biz.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ObjectUtil;
import com.sf.biz.model.bo.budget.BudgetAnalysisItemBO;
import com.sf.biz.model.dto.budget.BudgetAnalysisQueryDTO;
import com.sf.biz.model.enums.BudgetConfigTypeEnum;
import com.sf.biz.model.enums.DataTypeEnum;
import com.sf.biz.model.enums.ProjectTypeEnum;
import com.sf.biz.model.vo.budget.BudgetAnalysisColumnVO;
import com.sf.biz.model.vo.budget.BudgetAnalysisRowVO;
import com.sf.biz.model.vo.budget.BudgetAnalysisVO;
import com.sf.biz.service.IBBudgetAnalysisService;
import com.sf.biz.service.IBBudgetSchemeItemService;
import com.sf.biz.util.BudgetAmountUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * <p>
 * 项目预算完成分析表 服务实现类
 * </p>
 *
 * @author Wh
 * @since 2026-11-18
 */
@Slf4j
@Service
public class BBudgetAnalysisServiceImpl implements IBBudgetAnalysisService {

    private static final int DEFAULT_DATA_SCOPE = 1;

    private static final String UNKNOWN_CONFIG = "未匹配科目";

    @Autowired
    private IBBudgetSchemeItemService schemeItemService;

    @Override
    public BudgetAnalysisVO analysis(BudgetAnalysisQueryDTO dto) {
        int budgetYear = ObjectUtil.isNull(dto.getBudgetYear()) ? LocalDate.now().getYear() : dto.getBudgetYear();
        int dataScope = ObjectUtil.isNull(dto.getDataScope()) ? DEFAULT_DATA_SCOPE : dto.getDataScope();

        List<BudgetAnalysisItemBO> items = schemeItemService.selectAnalysisItems(
                budgetYear, dataScope, dto.getProjectType(), dto.getProjectId());

        BudgetAnalysisVO result = new BudgetAnalysisVO();
        result.setBudgetYear(budgetYear);
        result.setColumns(buildColumns());

        if (CollectionUtil.isEmpty(items)) {
            result.setTotals(new BudgetAnalysisRowVO());
            result.setRows(new ArrayList<>());
            return result;
        }

        Map<Long, ProjectAgg> projectMap = new LinkedHashMap<>();
        for (BudgetAnalysisItemBO item : items) {
            Long projectId = item.getProjectId() == null ? -1L : item.getProjectId();
            ProjectAgg project = projectMap.computeIfAbsent(projectId, key -> {
                ProjectAgg agg = new ProjectAgg();
                agg.projectId = item.getProjectId();
                agg.projectName = item.getProjectName();
                agg.projectNumber = item.getProjectNumber();
                agg.projectType = item.getProjectType();
                return agg;
            });
            Long configKey = item.getConfigId() == null ? -1L : item.getConfigId();
            ConfigAgg config = project.configs.computeIfAbsent(configKey, key -> {
                ConfigAgg agg = new ConfigAgg();
                agg.configId = item.getConfigId();
                agg.name = resolveConfigName(item);
                return agg;
            });
            String detailKey = item.getDetailName() == null ? "" : item.getDetailName();
            DetailAgg detail = config.details.computeIfAbsent(detailKey, key -> {
                DetailAgg agg = new DetailAgg();
                agg.detailName = item.getDetailName();
                return agg;
            });
            boolean currentYear = Objects.equals(item.getBudgetYear(), budgetYear);
            if (currentYear) {
                detail.amount = add(detail.amount, item.getAmount());
                detail.execAmount = add(detail.execAmount, item.getExecAmount());
            } else {
                detail.lastAmount = add(detail.lastAmount, item.getAmount());
                detail.lastExecAmount = add(detail.lastExecAmount, item.getExecAmount());
            }
        }

        List<BudgetAnalysisRowVO> typeRows = new ArrayList<>();
        BudgetAnalysisRowVO totals = new BudgetAnalysisRowVO();
        totals.setRowId("total");
        totals.setName("合计");
        totals.setLevel(0);

        ProjectTypeEnum[] types = ProjectTypeEnum.values();
        for (ProjectTypeEnum type : types) {
            if (dto.getProjectType() != null && !dto.getProjectType().equals(type.getCode())) {
                continue;
            }
            List<BudgetAnalysisRowVO> projectRows = new ArrayList<>();
            projectMap.values().stream()
                    .filter(item -> Objects.equals(item.projectType, type.getCode()))
                    .sorted(Comparator.comparing(item -> item.projectName == null ? "" : item.projectName))
                    .forEach(item -> projectRows.add(toProjectRow(item)));
            if (projectRows.isEmpty()) {
                continue;
            }
            BudgetAnalysisRowVO typeRow = new BudgetAnalysisRowVO();
            typeRow.setRowId("type-" + type.getCode());
            typeRow.setName(type.getLabel());
            typeRow.setLevel(1);
            typeRow.setProjectType(type.getCode());
            typeRow.setChildren(projectRows);
            sumChildren(typeRow, projectRows);
            typeRows.add(typeRow);
            totals.setAmount(add(totals.getAmount(), typeRow.getAmount()));
            totals.setExecAmount(add(totals.getExecAmount(), typeRow.getExecAmount()));
            totals.setLastAmount(add(totals.getLastAmount(), typeRow.getLastAmount()));
            totals.setLastExecAmount(add(totals.getLastExecAmount(), typeRow.getLastExecAmount()));
        }
        // 项目类型为空的项目单独归到「未分类」
        List<BudgetAnalysisRowVO> unknownRows = projectMap.values().stream()
                .filter(item -> item.projectType == null)
                .map(this::toProjectRow)
                .toList();
        if (!unknownRows.isEmpty()) {
            BudgetAnalysisRowVO typeRow = new BudgetAnalysisRowVO();
            typeRow.setRowId("type-unknown");
            typeRow.setName("未分类");
            typeRow.setLevel(1);
            typeRow.setChildren(new ArrayList<>(unknownRows));
            sumChildren(typeRow, unknownRows);
            typeRows.add(typeRow);
            totals.setAmount(add(totals.getAmount(), typeRow.getAmount()));
            totals.setExecAmount(add(totals.getExecAmount(), typeRow.getExecAmount()));
            totals.setLastAmount(add(totals.getLastAmount(), typeRow.getLastAmount()));
            totals.setLastExecAmount(add(totals.getLastExecAmount(), typeRow.getLastExecAmount()));
        }

        applyDiffAndRate(totals);
        result.setTotals(totals);
        result.setRows(typeRows);
        return result;
    }

    private String resolveConfigName(BudgetAnalysisItemBO item) {
        if (item.getConfigName() != null) {
            return item.getConfigName();
        }
        if (item.getConfigPath() != null) {
            int idx = item.getConfigPath().indexOf('/');
            return idx > 0 ? item.getConfigPath().substring(0, idx) : item.getConfigPath();
        }
        return UNKNOWN_CONFIG;
    }

    private BudgetAnalysisRowVO toProjectRow(ProjectAgg project) {
        BudgetAnalysisRowVO row = new BudgetAnalysisRowVO();
        row.setRowId("project-" + project.projectId);
        row.setName(project.projectName == null ? project.projectNumber : project.projectName);
        row.setLevel(2);
        row.setProjectId(project.projectId);
        row.setProjectName(project.projectName);
        row.setProjectType(project.projectType);
        List<BudgetAnalysisRowVO> configRows = new ArrayList<>();
        for (ConfigAgg config : project.configs.values()) {
            configRows.add(toConfigRow(project, config));
        }
        configRows.sort(Comparator.comparing(BudgetAnalysisRowVO::getName, Comparator.nullsLast(Comparator.naturalOrder())));
        row.setChildren(configRows);
        sumChildren(row, configRows);
        return row;
    }

    private BudgetAnalysisRowVO toConfigRow(ProjectAgg project, ConfigAgg config) {
        BudgetAnalysisRowVO row = new BudgetAnalysisRowVO();
        row.setRowId("project-" + project.projectId + "-config-" + config.configId);
        row.setName(config.name);
        row.setLevel(3);
        row.setProjectId(project.projectId);
        row.setProjectName(project.projectName);
        row.setProjectType(project.projectType);
        row.setConfigId(config.configId);
        List<BudgetAnalysisRowVO> detailRows = new ArrayList<>();
        for (DetailAgg detail : config.details.values()) {
            if (detail.detailName == null) {
                continue;
            }
            BudgetAnalysisRowVO detailRow = new BudgetAnalysisRowVO();
            detailRow.setRowId("project-" + project.projectId + "-config-" + config.configId + "-detail-" + detail.detailName);
            detailRow.setName(detail.detailName);
            detailRow.setLevel(4);
            detailRow.setProjectId(project.projectId);
            detailRow.setProjectName(project.projectName);
            detailRow.setProjectType(project.projectType);
            detailRow.setConfigId(config.configId);
            detailRow.setDetailName(detail.detailName);
            detailRow.setAmount(detail.amount);
            detailRow.setExecAmount(detail.execAmount);
            detailRow.setLastAmount(detail.lastAmount);
            detailRow.setLastExecAmount(detail.lastExecAmount);
            applyDiffAndRate(detailRow);
            detailRows.add(detailRow);
        }
        row.setChildren(detailRows);
        sumChildren(row, detailRows);
        if (detailRows.isEmpty()) {
            DetailAgg detail = config.details.get("");
            if (detail != null) {
                row.setAmount(detail.amount);
                row.setExecAmount(detail.execAmount);
                row.setLastAmount(detail.lastAmount);
                row.setLastExecAmount(detail.lastExecAmount);
                applyDiffAndRate(row);
            }
        }
        return row;
    }

    /**
     * 汇总子节点金额
     */
    private void sumChildren(BudgetAnalysisRowVO row, List<BudgetAnalysisRowVO> children) {
        if (CollectionUtil.isEmpty(children)) {
            applyDiffAndRate(row);
            return;
        }
        BigDecimal amount = null, exec = null, lastAmount = null, lastExec = null;
        for (BudgetAnalysisRowVO child : children) {
            amount = add(amount, child.getAmount());
            exec = add(exec, child.getExecAmount());
            lastAmount = add(lastAmount, child.getLastAmount());
            lastExec = add(lastExec, child.getLastExecAmount());
        }
        row.setAmount(amount);
        row.setExecAmount(exec);
        row.setLastAmount(lastAmount);
        row.setLastExecAmount(lastExec);
        applyDiffAndRate(row);
    }

    /**
     * 计算差额与完成率
     */
    private void applyDiffAndRate(BudgetAnalysisRowVO row) {
        row.setDiffAmount(BudgetAmountUtil.diff(row.getAmount(), row.getExecAmount()));
        row.setRate(BudgetAmountUtil.rate(row.getAmount(), row.getExecAmount()));
        row.setLastDiffAmount(BudgetAmountUtil.diff(row.getLastAmount(), row.getLastExecAmount()));
        row.setLastRate(BudgetAmountUtil.rate(row.getLastAmount(), row.getLastExecAmount()));
    }

    private BigDecimal add(BigDecimal source, BigDecimal value) {
        if (value == null) {
            return source;
        }
        return source == null ? value : source.add(value);
    }

    /**
     * 列定义：科目列 + 上年 4 列 + 本年 4 列
     */
    private List<BudgetAnalysisColumnVO> buildColumns() {
        List<BudgetAnalysisColumnVO> columns = new ArrayList<>();
        columns.add(BudgetAnalysisColumnVO.of(1, "项目/预算科目", null,
                DataTypeEnum.STRING, BudgetConfigTypeEnum.NORMAL));
        int columnId = 2;
        String lastGroup = "上年";
        columns.add(BudgetAnalysisColumnVO.of(columnId++, "预算数", lastGroup,
                DataTypeEnum.BIG_DECIMAL, BudgetConfigTypeEnum.NORMAL));
        columns.add(BudgetAnalysisColumnVO.of(columnId++, "完成数", lastGroup,
                DataTypeEnum.BIG_DECIMAL, BudgetConfigTypeEnum.NORMAL));
        columns.add(BudgetAnalysisColumnVO.of(columnId++, "差额", lastGroup,
                DataTypeEnum.BIG_DECIMAL, BudgetConfigTypeEnum.COMPUTED));
        columns.add(BudgetAnalysisColumnVO.of(columnId++, "完成率", lastGroup,
                DataTypeEnum.BIG_DECIMAL, BudgetConfigTypeEnum.COMPUTED));
        String currentGroup = "本年";
        columns.add(BudgetAnalysisColumnVO.of(columnId++, "预算数", currentGroup,
                DataTypeEnum.BIG_DECIMAL, BudgetConfigTypeEnum.NORMAL));
        columns.add(BudgetAnalysisColumnVO.of(columnId++, "完成数", currentGroup,
                DataTypeEnum.BIG_DECIMAL, BudgetConfigTypeEnum.NORMAL));
        columns.add(BudgetAnalysisColumnVO.of(columnId++, "差额", currentGroup,
                DataTypeEnum.BIG_DECIMAL, BudgetConfigTypeEnum.COMPUTED));
        columns.add(BudgetAnalysisColumnVO.of(columnId, "完成率", currentGroup,
                DataTypeEnum.BIG_DECIMAL, BudgetConfigTypeEnum.COMPUTED));
        return columns;
    }

    /**
     * 项目聚合
     */
    private static class ProjectAgg {
        private Long projectId;
        private String projectName;
        private String projectNumber;
        private Integer projectType;
        private final Map<Long, ConfigAgg> configs = new LinkedHashMap<>();
    }

    /**
     * 科目聚合
     */
    private static class ConfigAgg {
        private Long configId;
        private String name;
        private final Map<String, DetailAgg> details = new LinkedHashMap<>();
    }

    /**
     * 明细聚合
     */
    private static class DetailAgg {
        private String detailName;
        private BigDecimal amount;
        private BigDecimal execAmount;
        private BigDecimal lastAmount;
        private BigDecimal lastExecAmount;
    }

}
