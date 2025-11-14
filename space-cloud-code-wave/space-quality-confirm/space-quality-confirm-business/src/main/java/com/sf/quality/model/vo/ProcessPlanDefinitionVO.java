package com.sf.quality.model.vo;

import com.sf.quality.model.entity.BWaveProcessPlanDefinition;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * 流程策划定义视图对象
 *
 * @author system
 * @since 2025-01-15
 */
@Data
@Accessors(chain = true)
@EqualsAndHashCode(callSuper = true)
public class ProcessPlanDefinitionVO extends BWaveProcessPlanDefinition {

    /**
     * 最新版本号
     */
    private Integer latestVersion;

    /**
     * 最新版本名称
     */
    private String latestVersionName;

    /**
     * 已发布版本数量
     */
    private Integer publishedVersionCount;

    /**
     * 总版本数量
     */
    private Integer totalVersionCount;
}
