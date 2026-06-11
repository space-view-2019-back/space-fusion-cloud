package com.ht.cloud.model.bo;

import com.ht.cloud.model.enums.batchDownload.BatchDownloadStatusEnum;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 遥测数据批量导出任务（存入 Redis）
 */
@Data
public class TelemetryDownloadTaskBO {

    private String taskId;

    /** 提交任务的用户ID */
    private Long userId;

    /** 序列化的 ParamDataQueryConditionDTO JSON，供异步消费时反序列化还原查询条件 */
    private String queryConditionJson;

    /** 任务状态 */
    private BatchDownloadStatusEnum status;

    /** 导出 Excel 文件名 */
    private String fileName;

    /** 生成完成后 OBS 预签名下载 URL */
    private String obsUrl;

    /** OBS 上传的文件名（含路径前缀） */
    private String obsFileName;

    private LocalDateTime createTime;

    /** 失败原因 */
    private String errorMsg;
}
