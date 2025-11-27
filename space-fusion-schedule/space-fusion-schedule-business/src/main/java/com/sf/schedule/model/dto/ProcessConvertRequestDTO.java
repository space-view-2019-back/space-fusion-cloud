package com.sf.schedule.model.dto;

import com.sf.schedule.model.enums.ProcessBusTypeEnum;
import lombok.Data;

/**
 * 流程转换请求DTO
 *
 * @author system
 * @since 2025-01-15
 */
@Data
public class ProcessConvertRequestDTO {

    /**
     * 业务ID
     */
    private Long busId;

    /**
     * 业务类型
     */
    private ProcessBusTypeEnum busType;

    /**
     * 钉钉流程JSON
     */
    private DingTalkProcessNodeDTO processJson;

    /**
     * 创建人ID
     */
    private Long createBy;
} 