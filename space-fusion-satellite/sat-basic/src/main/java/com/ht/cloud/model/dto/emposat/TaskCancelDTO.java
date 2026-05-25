package com.ht.cloud.model.dto.emposat;

import lombok.Data;

import java.util.List;

/**
 * 卫星任务取消请求体
 * 接口路径: POST /traceplan/external/traceplan/cancelTracking
 */
@Data
public class TaskCancelDTO {

    /**
     * 任务id集合（必选）
     */
    private List<String> planIds;
}
