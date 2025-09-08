package com.sf.process.model.vo;

import com.sf.process.model.enums.ProcessBusTypeEnum;
import lombok.Data;
import lombok.experimental.Accessors;

/**
 * 流程转换响应VO
 *
 * @author system
 * @since 2025-01-15
 */
@Data
@Accessors(chain = true)
public class ProcessConvertResponseVO {

    /**
     * 转换记录ID
     */
    private Long id;

    /**
     * 业务ID
     */
    private Long busId;

    /**
     * 业务类型
     */
    private ProcessBusTypeEnum busType;

    /**
     * 转换后的BPMN XML
     */
    private String bpmnXml;

    /**
     * 转换是否成功
     */
    private Boolean success;

    /**
     * 转换消息
     */
    private String message;
} 