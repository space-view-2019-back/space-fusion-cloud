package com.sf.schedule.model.dto;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * 流程版本查询请求DTO
 *
 * @author system
 * @since 2025-01-15
 */
@Data
@Accessors(chain = true)
@EqualsAndHashCode(callSuper = false)
public class ProcessVersionQueryDTO extends Page<Object> {

    /**
     * 流程定义ID
     */
    private Long processDefinitionId;

    /**
     * 业务ID
     */
    private Long busId;

    /**
     * 业务类型
     */
    private Integer busType;

    /**
     * 版本名称（模糊查询）
     */
    private String versionName;

    /**
     * 是否已发布
     */
    private Boolean published;

    /**
     * 是否最新版本
     */
    private Boolean isLatest;
}
