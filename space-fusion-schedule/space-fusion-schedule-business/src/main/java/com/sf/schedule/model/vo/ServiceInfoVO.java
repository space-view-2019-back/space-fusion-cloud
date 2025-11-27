package com.sf.schedule.model.vo;

import lombok.Data;
import lombok.experimental.Accessors;

/**
 * 服务信息VO
 *
 * @author system
 * @since 2025-01-01
 */
@Data
@Accessors(chain = true)
public class ServiceInfoVO {

    /**
     * 服务名称
     */
    private String serviceName;

    /**
     * 版本号
     */
    private String version;

    /**
     * 服务描述
     */
    private String description;

    /**
     * 支持的业务类型
     */
    private String supportedBusTypes;

    /**
     * 功能特性列表
     */
    private String[] features;
} 