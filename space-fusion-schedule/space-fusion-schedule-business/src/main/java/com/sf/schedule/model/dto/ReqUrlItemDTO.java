package com.sf.schedule.model.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.experimental.Accessors;

/**
 * 请求URL项DTO
 * 用于接收req_urls数组中的每一项
 *
 * @author Wh
 * @since 2025-11-24
 */
@Data
@Accessors(chain = true)
public class ReqUrlItemDTO {

    /**
     * 标签名称
     */
    @NotBlank(message = "标签名称不能为空")
    private String label;

    /**
     * URL值
     */
    @NotBlank(message = "URL值不能为空")
    private String value;
}

