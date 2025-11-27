package com.sf.schedule.model.vo;

import lombok.Data;
import lombok.experimental.Accessors;

/**
 * 服务配置验证结果VO
 *
 * @author system
 * @since 2025-01-01
 */
@Data
@Accessors(chain = true)
public class ServiceConfigValidationVO {

    /**
     * 钉钉配置是否有效
     */
    private Boolean dingTalkConfig;

    /**
     * Flowable配置是否有效
     */
    private Boolean flowableConfig;

    /**
     * 数据库配置是否有效
     */
    private Boolean databaseConfig;

    /**
     * 验证消息
     */
    private String message;
} 