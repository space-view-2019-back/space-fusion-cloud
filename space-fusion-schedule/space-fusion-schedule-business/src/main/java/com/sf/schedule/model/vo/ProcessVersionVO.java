package com.sf.schedule.model.vo;

import lombok.Data;
import lombok.experimental.Accessors;

import java.time.LocalDateTime;

/**
 * 流程版本视图对象
 *
 * @author system
 * @since 2025-01-15
 */
@Data
@Accessors(chain = true)
public class ProcessVersionVO {

    /**
     * 主键ID
     */
    private Long id;

    /**
     * 流程定义ID
     */
    private Long processDefinitionId;

    /**
     * 版本号
     */
    private Integer version;

    /**
     * 版本名称
     */
    private String versionName;

    /**
     * 流程配置JSON
     */
    private String processJson;

    /**
     * 转换后的BPMN XML
     */
    private String convertedXml;

    /**
     * 是否已发布
     */
    private Boolean published;

    /**
     * Flowable部署ID
     */
    private String deploymentId;

    /**
     * 是否最新版本
     */
    private Boolean isLatest;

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
     * 流程定义名称
     */
    private String processDefinitionName;

    /**
     * 业务ID
     */
    private Long busId;

    /**
     * 业务类型
     */
    private Integer busType;
}
