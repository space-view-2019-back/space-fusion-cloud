package com.ht.cloud.model.bo.formation;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 批量下载任务（存入 Redis）
 */
@Data
public class OrbitDownloadTaskBO {

    /** 任务状态：等待中 */
    public static final String STATUS_PENDING    = "PENDING";
    /** 任务状态：处理中 */
    public static final String STATUS_PROCESSING = "PROCESSING";
    /** 任务状态：已完成 */
    public static final String STATUS_DONE       = "DONE";
    /** 任务状态：失败 */
    public static final String STATUS_FAILED     = "FAILED";

    private String taskId;

    /** 提交任务的用户ID */
    private Long userId;

    private List<OrbitDownloadItemBO> items;

    /** 任务状态：PENDING / PROCESSING / DONE / FAILED */
    private String status;

    /** 生成完成后 OBS 预签名下载 URL */
    private String obsUrl;

    /** zip 文件名 */
    private String obsFileName;

    private LocalDateTime createTime;

    /** 失败原因 */
    private String errorMsg;
}
