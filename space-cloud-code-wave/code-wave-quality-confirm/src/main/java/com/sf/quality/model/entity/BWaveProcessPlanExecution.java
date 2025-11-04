package com.sf.quality.model.entity;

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
 * 流程策划执行实例表
 * </p>
 *
 * @author Wh
 * @since 2025-11-04
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("b_wave_process_plan_execution")
public class BWaveProcessPlanExecution implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 流程策划版本ID，关联到 b_wave_process_plan_version 表
     */
    private Long processPlanVersionId;

    /**
     * 流程策划定义ID，冗余字段，便于查询，关联到 b_wave_process_plan_definition 表
     */
    private Long processPlanDefinitionId;

    /**
     * 执行标题，用于标识本次流程策划执行，可由用户自定义
     */
    private String executionTitle;

    /**
     * 创建时间
     */
    private LocalDateTime createAt;

    /**
     * 创建人ID
     */
    private Long createBy;

    /**
     * 更新时间
     */
    private LocalDateTime updateAt;

    /**
     * 更新人ID
     */
    private Long updateBy;

    /**
     * 备注信息
     */
    private String remark;
}
