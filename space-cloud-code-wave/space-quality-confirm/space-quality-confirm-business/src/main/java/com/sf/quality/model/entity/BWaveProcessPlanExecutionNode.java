package com.sf.quality.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;

import com.sf.quality.model.enums.ProcessPlanExecutionNodeStatusEnum;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * <p>
 * 流程计划执行节点表
 * </p>
 *
 * @author Wh
 * @since 2025-11-04
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("b_wave_process_plan_execution_node")
public class BWaveProcessPlanExecutionNode implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 流程执行实例ID，关联到 b_wave_process_plan_execution 表的 id
     */
    private Long processPlanExecutionId;

    /**
     * 流程策划节点ID，关联到 b_wave_process_plan_node 表的 id，标识这是哪个策划节点
     */
    private Long processPlanNodeId;

    /**
     * 流程策划节点关联ID，关联到 r_wave_process_plan_node_join 表的 id。关键字段：一个节点可能有多个关联记录，每个关联记录对应一个表单，支持并行执行
     */
    private Long processPlanNodeJoinId;

    /**
     * 关联的表单ID，对应流程策划节点关联的表单ID（targetFormId），用于标识该节点需要处理哪个表单
     */
    private Long targetFormId;

    /**
     * 关联的流程实例ID，关联到 b_wave_process 表的 id，对应基于该表单发起的实际流程实例
     */
    private Long waveProcessId;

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
     * 发布状态 0成功 1失败
     */
    private ProcessPlanExecutionNodeStatusEnum status;

    /**
     * 系统备注
     */
    private String systemRemark;

    /**
     * 流程策划版本ID，关联到 b_wave_process_plan_version 表的 id
     */
    private Long processPlanVersionId;

    /**
     * 是否开启流程
     */
    private Boolean whetherStartProcess;

    /**
     * 目标表单主表数据主键id
     */
    private Long targetFormDataMainId;
}
