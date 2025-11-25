package com.sf.quality.model.dto.processPlan;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.quality.model.enums.ProcessPlanVersionStatus;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * 流程策划查询请求DTO
 *
 * @author system
 * @since 2025-01-15
 */
@Data
@Accessors(chain = true)
@EqualsAndHashCode(callSuper = false)
public class ProcessPlanQueryDTO extends Page<Object> {

    /**
     * 流程策划定义ID
     */
    private Long processPlanDefinitionId;

    /**
     * 型号ID
     */
    private Long modelId;

    /**
     * 流程策划名称（模糊查询）
     */
    private String name;

    /**
     * 版本状态
     */
    private ProcessPlanVersionStatus status;

    /**
     * 是否最新版本
     */
    private Boolean isLatest;
}
