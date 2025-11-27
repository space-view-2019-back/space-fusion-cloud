package com.sf.schedule.model.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 条件选项DTO
 * 用于条件配置中的选项
 *
 * @author system
 * @since 2025-01-15
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class DingTalkConditionOptionDTO {

    /**
     * 选项标签
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private String label;

    /**
     * 选项值
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private String value;
}

