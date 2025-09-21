package com.sf.process.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;

import com.sf.process.model.enums.ProcessBusTypeEnum;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * <p>
 * 
 * </p>
 *
 * @author Wh
 * @since 2025-09-08
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("b_process_config")
public class BProcessConfig implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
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
     * 流程名称
     */
    private String processName;

    /**
     * 流程描述
     */
    private String description;

    /**
     * 是否已发布
     */
    private Boolean published;

    /**
     * 流程配置JSON，存储流程节点和规则等
     */
    private String processJson;

    /**
     * 转换后的BPMN XML
     */
    private String convertedXml;

    /**
     * Flowable部署ID
     * 发布到Flowable引擎后的部署标识
     */
    private String deploymentId;

    /**
     * 流程定义版本
     * 用于版本管理和回滚
     */
    private Integer version = 1;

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
}
