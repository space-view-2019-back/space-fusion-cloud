package com.sf.biz.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sf.biz.model.entity.BModelSummary;
import com.sf.biz.model.entity.RModelNodes;
import com.sf.biz.dao.mapper.BModelSummaryMapper;
import com.sf.biz.service.IBModelSummaryService;
import com.sf.biz.service.IRModelNodesService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * <p>
 * 型号金额汇总表 服务实现类
 * </p>
 *
 * @author Wh
 * @since 2025-09-18
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BModelSummaryServiceImpl extends ServiceImpl<BModelSummaryMapper, BModelSummary> implements IBModelSummaryService {

    private final IRModelNodesService modelNodesService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BModelSummary calculateAndUpdatePlannedRevenue(Long modelId, Long loginUserId) {
        log.info("开始计算并更新型号计划确认收入金额，modelId: {}", modelId);

        // 获取该型号下所有节点的金额
        List<RModelNodes> modelNodes = modelNodesService.getByModelId(modelId);
        
        // 计算总金额
        BigDecimal totalAmount = modelNodes.stream()
                .map(RModelNodes::getNodeAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        log.info("型号 {} 的节点金额汇总: {}", modelId, totalAmount);

        // 查找现有的汇总记录
        BModelSummary existingSummary = getByModelId(modelId);
        LocalDateTime now = LocalDateTime.now();

        BModelSummary summary;
        if (existingSummary != null) {
            // 更新现有记录
            summary = existingSummary;
            summary.setPlannedRevenueAmount(totalAmount);
            summary.setUpdatedAt(now);
            summary.setUpdatedBy(loginUserId);
            this.updateById(summary);
            log.info("更新型号 {} 的汇总金额为: {}", modelId, totalAmount);
        } else {
            // 创建新记录
            summary = new BModelSummary()
                    .setModelId(modelId)
                    .setPlannedRevenueAmount(totalAmount)
                    .setConfirmedRevenueAmount(BigDecimal.ZERO)
                    .setCreatedAt(now)
                    .setCreatedBy(loginUserId)
                    .setUpdatedAt(now)
                    .setUpdatedBy(loginUserId);
            this.save(summary);
            log.info("创建型号 {} 的汇总记录，金额为: {}", modelId, totalAmount);
        }

        return summary;
    }

    @Override
    public BModelSummary getByModelId(Long modelId) {
        LambdaQueryWrapper<BModelSummary> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(BModelSummary::getModelId, modelId);
        return this.getOne(queryWrapper);
    }
}
