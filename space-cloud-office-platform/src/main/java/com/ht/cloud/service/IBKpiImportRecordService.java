package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.dto.kpi.QueryKpiImportRecordDTO;
import com.ht.cloud.model.dto.kpi.SaveKpiImportRecordDTO;
import com.ht.cloud.model.entity.BKpiImportRecord;
import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.vo.kpi.KpiImportRecordPageVo;
import com.sf.core.model.bo.CommonResponse;

import java.util.List;

/**
 * <p>
 * 人事导入kpi数据 服务类
 * </p>
 *
 * @author Wh
 * @since 2026-01-22
 */
public interface IBKpiImportRecordService extends IService<BKpiImportRecord> {

    /**
     * 新增KPI导入记录
     *
     * @param dto 新增DTO
     * @param loginUserId 当前登录用户ID
     * @return 处理结果
     */
    CommonResponse<?> addRecord(SaveKpiImportRecordDTO dto, Long loginUserId);

    /**
     * 编辑KPI导入记录
     *
     * @param dto 编辑DTO
     * @param loginUserId 当前登录用户ID
     * @return 处理结果
     */
    CommonResponse<?> editRecord(SaveKpiImportRecordDTO dto, Long loginUserId);

    /**
     * 批量删除KPI导入记录
     *
     * @param ids 记录ID列表
     * @return 处理结果
     */
    CommonResponse<?> deleteRecord(List<Long> ids);

    /**
     * 分页查询KPI导入记录列表
     *
     * @param queryDto 查询条件
     * @return 分页结果
     */
    Page<KpiImportRecordPageVo> listPage(QueryKpiImportRecordDTO queryDto);
}
