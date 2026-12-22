package com.sf.biz.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.biz.dao.mapper.OpsOverviewMapper;
import com.sf.biz.model.dto.ops.OpsProjectTableQueryDTO;
import com.sf.biz.model.dto.ops.OpsReceiptQueryDTO;
import com.sf.biz.model.enums.ProjectTypeEnum;
import com.sf.biz.model.vo.ops.OpsKpiVO;
import com.sf.biz.model.vo.ops.OpsProjectReceiptVO;
import com.sf.biz.model.vo.ops.OpsProjectTableVO;
import com.sf.biz.model.vo.ops.OpsReceiptSummaryVO;
import com.sf.biz.service.IOpsOverviewService;
import com.sf.biz.service.feign.SpaceFusionBasicFeignService;
import com.sf.biz.util.BudgetAmountUtil;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collections;
import java.util.Map;
import java.util.Objects;

/**
 * <p>
 * 经营管理总览 服务实现类（只读）
 * </p>
 * <p>仅输出统计口径已确定且数据源齐备的指标；口径未定的指标不返回。</p>
 *
 * @author Wh
 * @since 2026-11-23
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OpsOverviewServiceImpl implements IOpsOverviewService {

    /**
     * 预算数据口径：1-项目预算，与预算分析表保持一致
     */
    private static final int DEFAULT_BUDGET_DATA_SCOPE = 1;

    /**
     * 预算明细行数阈值：大于 0 视为已建预算
     */
    private static final int BUDGET_ITEM_EXISTS = 0;

    private final OpsOverviewMapper opsOverviewMapper;

    private final SpaceFusionBasicFeignService spaceFusionBasicFeignService;

    @Override
    public OpsKpiVO kpi() {
        OpsKpiVO kpi = opsOverviewMapper.selectKpi();
        if (ObjectUtil.isNull(kpi)) {
            kpi = new OpsKpiVO();
        }
        BigDecimal contractAmount = BudgetAmountUtil.nullToZero(kpi.getContractAmount());
        BigDecimal receivedAmount = BudgetAmountUtil.nullToZero(kpi.getReceivedAmount());

        kpi.setContractAmount(contractAmount);
        kpi.setReceivedAmount(receivedAmount);
        kpi.setUnreceivedAmount(BudgetAmountUtil.diff(contractAmount, receivedAmount));
        kpi.setReceiptRate(BudgetAmountUtil.rate(contractAmount, receivedAmount));
        return kpi;
    }

    @Override
    public Page<OpsProjectTableVO> projectTable(OpsProjectTableQueryDTO queryDTO) {
        queryDTO.setBudgetYear(ObjectUtil.isNull(queryDTO.getBudgetYear())
                ? LocalDate.now().getYear() : queryDTO.getBudgetYear());
        queryDTO.setBudgetDataScope(DEFAULT_BUDGET_DATA_SCOPE);

        Page<OpsProjectTableVO> page = opsOverviewMapper.selectProjectTable(queryDTO);
        if (CollectionUtil.isEmpty(page.getRecords())) {
            return page;
        }

        Map<Long, UserBasicInfoVo> userMap = getUserMap();
        page.getRecords().forEach(vo -> {
            ProjectTypeEnum projectType = ProjectTypeEnum.fromValue(vo.getProjectType());
            if (Objects.nonNull(projectType)) {
                vo.setProjectTypeLabel(projectType.getLabel());
            }

            UserBasicInfoVo leader = userMap.get(vo.getProjectLeaderId());
            if (Objects.nonNull(leader)) {
                vo.setProjectLeaderName(leader.getNickname());
            }

            vo.setReceiptRate(BudgetAmountUtil.rate(vo.getContractAmount(), vo.getReceivedAmount()));

            boolean budgetCreated = ObjectUtil.isNotNull(vo.getBudgetItemCount())
                    && vo.getBudgetItemCount() > BUDGET_ITEM_EXISTS;
            vo.setBudgetCreated(budgetCreated);
            if (budgetCreated) {
                vo.setBudgetExecRate(BudgetAmountUtil.rate(vo.getBudgetAmount(), vo.getBudgetExecAmount()));
            } else {
                // 未建预算：预算数、完成数、执行率均不下发，由前端展示「未建预算」
                vo.setBudgetAmount(null);
                vo.setBudgetExecAmount(null);
                vo.setBudgetExecRate(null);
            }
        });
        return page;
    }

    @Override
    public OpsReceiptSummaryVO receiptSummary(OpsReceiptQueryDTO queryDTO) {
        fillReceiptQuery(queryDTO);
        OpsReceiptSummaryVO summary = opsOverviewMapper.selectReceiptSummary(queryDTO);
        if (ObjectUtil.isNull(summary)) {
            summary = new OpsReceiptSummaryVO();
        }
        summary.setContractAmount(BudgetAmountUtil.nullToZero(summary.getContractAmount()));
        summary.setAnnualPlanAmount(BudgetAmountUtil.nullToZero(summary.getAnnualPlanAmount()));
        summary.setReceivedAmount(BudgetAmountUtil.nullToZero(summary.getReceivedAmount()));
        summary.setDueReceivableAmount(BudgetAmountUtil.nullToZero(summary.getDueReceivableAmount()));
        return summary;
    }

    @Override
    public Page<OpsProjectReceiptVO> receiptProjectList(OpsReceiptQueryDTO queryDTO) {
        fillReceiptQuery(queryDTO);
        Page<OpsProjectReceiptVO> page = new Page<>(queryDTO.getCurrent(), queryDTO.getSize());
        Page<OpsProjectReceiptVO> result = opsOverviewMapper.selectProjectReceiptPage(page, queryDTO);
        if (CollectionUtil.isEmpty(result.getRecords())) {
            return result;
        }

        Map<Long, UserBasicInfoVo> userMap = getUserMap();
        result.getRecords().forEach(vo -> {
            ProjectTypeEnum projectType = ProjectTypeEnum.fromValue(vo.getProjectType());
            if (Objects.nonNull(projectType)) {
                vo.setProjectTypeLabel(projectType.getLabel());
            }

            UserBasicInfoVo leader = userMap.get(vo.getProjectLeaderId());
            if (Objects.nonNull(leader)) {
                vo.setProjectLeaderName(leader.getNickname());
            }
        });
        return result;
    }

    /**
     * 补齐回款统计的年度与基准日参数
     * <p>年度为空取当前年；年度计划回款按自然年切片，到期应收款以当天为判定基准。</p>
     */
    private void fillReceiptQuery(OpsReceiptQueryDTO queryDTO) {
        int year = ObjectUtil.isNull(queryDTO.getYear()) ? LocalDate.now().getYear() : queryDTO.getYear();
        queryDTO.setYear(year);
        queryDTO.setYearStart(LocalDate.of(year, 1, 1));
        queryDTO.setYearEnd(LocalDate.of(year, 12, 31));
        queryDTO.setToday(LocalDate.now());
    }

    /**
     * 获取人员基础信息，失败时降级为空集合（不影响列表主数据返回）
     */
    private Map<Long, UserBasicInfoVo> getUserMap() {
        try {
            Map<Long, UserBasicInfoVo> infoMap = spaceFusionBasicFeignService.getBasicInfoAll().getInfo();
            return Objects.isNull(infoMap) ? Collections.emptyMap() : infoMap;
        } catch (Exception e) {
            log.warn("经营总览获取人员基础信息失败，负责人姓名降级处理", e);
            return Collections.emptyMap();
        }
    }

}
