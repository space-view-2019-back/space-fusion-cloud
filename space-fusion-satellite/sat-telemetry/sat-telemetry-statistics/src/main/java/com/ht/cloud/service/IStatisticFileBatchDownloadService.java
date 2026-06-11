package com.ht.cloud.service;

import com.ht.cloud.model.bo.TelemetryDownloadTaskBO;
import com.ht.cloud.model.dto.ParamDataQueryConditionDTO;
import org.apache.poi.ss.usermodel.Workbook;

import java.util.List;

/**
 * 遥测统计文件批量下载服务
 * <ul>
 *   <li>提供 {@link #buildExcelWorkbook} 共用方法，供同步导出（exportToExcel）与异步批量下载复用</li>
 *   <li>支持批量导出任务的提交与查询，任务通过 Redis 队列异步生成 Excel 后上传 OBS</li>
 * </ul>
 */
public interface IStatisticFileBatchDownloadService {

    /**
     * 根据查询条件构建 Excel Workbook（共用核心逻辑）
     * <p>同步导出（{@code exportToExcel}）和异步批量下载均调用此方法生成 Workbook。</p>
     *
     * @param queryCondition 遥测参数查询条件
     * @return 构建完毕的 Excel Workbook
     */
    Workbook buildExcelWorkbook(ParamDataQueryConditionDTO queryCondition) throws Exception;

    /**
     * 根据查询条件生成导出文件名
     *
     * @param queryCondition 遥测参数查询条件
     * @return 文件名（含 .xlsx 后缀）
     */
    String buildFileName(ParamDataQueryConditionDTO queryCondition);

    /**
     * 提交批量导出任务，将任务写入 Redis 队列，返回 taskId
     *
     * @param queryCondition 遥测参数查询条件
     * @return taskId，前端凭此 ID 轮询任务状态
     */
    String submitBatchDownload(ParamDataQueryConditionDTO queryCondition);

    /**
     * 查询当前用户的批量导出任务列表（7 天内有效任务）
     *
     * @return 任务列表
     */
    List<TelemetryDownloadTaskBO> getBatchDownloadList();
}
