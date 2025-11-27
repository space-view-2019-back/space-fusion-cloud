package com.sf.schedule.model.dto;

import com.sf.schedule.model.enums.ProcessBusTypeEnum;
import lombok.Data;

/**
 * 流程查询DTO
 *
 * @author system
 * @since 2025-01-15
 */
@Data
public class ProcessQueryDTO {

    /**
     * 业务ID
     */
    private Long busId;

    /**
     * 业务类型
     */
    private ProcessBusTypeEnum busType;

    /**
     * 创建人ID
     */
    private Long createBy;

    /**
     * 页码，从1开始
     */
    private Integer pageNum = 1;

    /**
     * 每页大小
     */
    private Integer pageSize = 10;
} 