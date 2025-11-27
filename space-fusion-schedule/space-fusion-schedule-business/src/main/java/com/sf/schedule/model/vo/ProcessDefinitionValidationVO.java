package com.sf.schedule.model.vo;

import lombok.Data;
import lombok.experimental.Accessors;

/**
 * 流程定义验证结果VO
 *
 * @author system
 * @since 2025-01-01
 */
@Data
@Accessors(chain = true)
public class ProcessDefinitionValidationVO {

    /**
     * 是否验证通过
     */
    private Boolean valid;

    /**
     * 验证消息
     */
    private String message;
} 