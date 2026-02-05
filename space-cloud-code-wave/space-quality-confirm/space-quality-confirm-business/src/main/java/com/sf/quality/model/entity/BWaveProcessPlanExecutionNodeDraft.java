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
 * 流程计划执行节点待办表单草稿
 * </p>
 *
 * @author Wh
 * @since 2026-02-03
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("b_wave_process_plan_execution_node_draft")
public class BWaveProcessPlanExecutionNodeDraft implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键id
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 流程策划执行节点ID，关联 b_wave_process_plan_execution_node.id
     */
    private Long processPlanExecutionNodeId;

    /**
     * 用户id
     */
    private Long userId;

    /**
     * 草稿内容，可以是json
     */
    private String draftData;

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
}
