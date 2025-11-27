package com.sf.schedule.model.vo;

import lombok.Data;
import lombok.experimental.Accessors;

/**
 * 健康检查结果VO
 *
 * @author system
 * @since 2025-01-01
 */
@Data
@Accessors(chain = true)
public class HealthCheckVO {

    /**
     * 服务状态
     */
    private String status;

    /**
     * 服务名称
     */
    private String service;

    /**
     * 时间戳
     */
    private Long timestamp;
} 