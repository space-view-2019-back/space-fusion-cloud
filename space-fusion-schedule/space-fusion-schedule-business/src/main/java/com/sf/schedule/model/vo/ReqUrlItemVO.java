package com.sf.schedule.model.vo;

import lombok.Data;
import lombok.experimental.Accessors;

/**
 * 请求URL项VO
 * 用于返回req_urls数组中的每一项
 *
 * @author Wh
 * @since 2025-11-24
 */
@Data
@Accessors(chain = true)
public class ReqUrlItemVO {

    /**
     * 标签名称
     */
    private String label;

    /**
     * URL值
     */
    private String value;
}

