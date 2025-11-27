package com.sf.schedule.model.vo;

import lombok.Data;
import lombok.experimental.Accessors;

import java.time.LocalDateTime;

/**
 * 流程定义视图对象
 *
 * @author system
 * @since 2025-01-15
 */
@Data
@Accessors(chain = true)
public class ProcessDefinitionVO {

    /**
     * 主键ID
     */
    private Long id;

    /**
     * 业务ID
     */
    private Long busId;

    /**
     * 业务类型
     */
    private Integer busType;

    /**
     * 流程名称
     */
    private String processName;

    /**
     * 流程描述
     */
    private String description;

    /**
     * 是否激活
     */
    private Boolean isActive;

    /**
     * 创建人用户ID
     */
    private Long createBy;

    /**
     * 记录创建时间
     */
    private LocalDateTime createAt;

    /**
     * 记录最后更新时间
     */
    private LocalDateTime updateAt;

    /**
     * 最后更新人用户ID
     */
    private Long updateBy;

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
