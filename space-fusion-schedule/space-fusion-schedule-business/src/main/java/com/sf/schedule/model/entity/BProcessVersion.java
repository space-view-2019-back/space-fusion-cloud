package com.sf.schedule.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * <p>
 * 流程版本表，存储流程的各个版本信息
 * </p>
 *
 * @author Wh
 * @since 2025-09-12
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("b_process_version")
public class BProcessVersion implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID，唯一标识每个流程版本
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 流程定义ID，外键关联b_process_definition表
     */
    private Long processDefinitionId;

    /**
     * 版本号，标识版本顺序
     */
    private Integer version;

    /**
     * 版本特定名称，每个版本的独立名称
     */
    private String versionName;

    /**
     * 流程配置JSON，存储流程节点和规则等
     */
    private String processJson;

    /**
     * 转换后的BPMN XML，用于Flowable引擎部署
     */
    private String convertedXml;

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
     * 是否已发布，标识版本是否已部署到Flowable
     */
    private Boolean published;

    /**
     * Flowable部署ID，关联Flowable的部署记录
     */
    private String deploymentId;

    /**
     * 是否是最新版本，标识此版本是否为最新版本
     */
    private Boolean isLatest;
}
