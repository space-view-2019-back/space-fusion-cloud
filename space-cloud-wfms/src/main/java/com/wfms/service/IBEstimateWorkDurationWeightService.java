package com.wfms.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.wfms.dto.estimateWorkDurationWeight.BatchDeleteEstimateWorkDurationWeightDTO;
import com.wfms.dto.estimateWorkDurationWeight.QueryEstimateWorkDurationWeightDTO;
import com.wfms.dto.estimateWorkDurationWeight.SaveEstimateWorkDurationWeightDTO;
import com.wfms.entity.BEstimateWorkDurationWeight;
import com.wfms.vo.estimateWorkDurationWeight.EstimateWorkDurationWeightVo;

/**
 * <p>
 * 预计工时加权配置表 服务类
 * </p>
 *
 * @author Wh
 * @since 2026-03-13
 */
public interface IBEstimateWorkDurationWeightService extends IService<BEstimateWorkDurationWeight> {

    /**
     * 分页查询预计工时加权配置列表
     */
    Page<EstimateWorkDurationWeightVo> getListPage(QueryEstimateWorkDurationWeightDTO query);

    /**
     * 新增/修改预计工时加权配置（id 为空时新增，不为空时修改）
     */
    EstimateWorkDurationWeightVo saveOrUpdateWeight(SaveEstimateWorkDurationWeightDTO dto);

    /**
     * 删除预计工时加权配置（逻辑删除）
     */
    void removeWeight(Long id);

    /**
     * 批量删除预计工时加权配置（逻辑删除）
     */
    void batchRemoveWeight(BatchDeleteEstimateWorkDurationWeightDTO dto);
}
