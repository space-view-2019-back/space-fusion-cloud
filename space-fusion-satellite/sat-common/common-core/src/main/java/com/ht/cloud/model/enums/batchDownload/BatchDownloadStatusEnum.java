package com.ht.cloud.model.enums.batchDownload;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;

/**
 * 批量下载任务状态枚举
 */
@Getter
public enum BatchDownloadStatusEnum {

    PENDING("PENDING", "等待中"),
    PROCESSING("PROCESSING", "处理中"),
    DONE("DONE", "已完成"),
    FAILED("FAILED", "失败");

    @EnumValue
    @JsonValue
    private final String value;
    private final String desc;

    BatchDownloadStatusEnum(String value, String desc) {
        this.value = value;
        this.desc = desc;
    }
}
