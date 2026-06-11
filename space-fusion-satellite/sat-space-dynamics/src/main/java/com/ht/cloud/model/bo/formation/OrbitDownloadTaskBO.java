package com.ht.cloud.model.bo.formation;

import com.ht.cloud.model.enums.batchDownload.BatchDownloadStatusEnum;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 批量下载任务（存入 Redis）
 */
@Data
public class OrbitDownloadTaskBO {

    private String taskId;

    /** 提交任务的用户ID */
    private Long userId;

    private List<OrbitDownloadItemBO> items;

    /** 任务状态 */
    private BatchDownloadStatusEnum status;

    /** 导出 Excel 文件名 */
    private String fileName;

    /** 生成完成后 OBS 预签名下载 URL */
    private String obsUrl;

    /** zip 文件名 */
    private String obsFileName;

    private LocalDateTime createTime;

    /** 失败原因 */
    private String errorMsg;
}
