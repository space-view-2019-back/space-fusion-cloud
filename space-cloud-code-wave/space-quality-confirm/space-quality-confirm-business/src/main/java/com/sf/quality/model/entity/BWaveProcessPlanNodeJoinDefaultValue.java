package com.sf.quality.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * <p>
 * 流程策划节点关联默认值配置表
 * </p>
 *
 * @author system
 * @since 2025-01-09
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("b_wave_process_plan_node_join_default_value")
public class BWaveProcessPlanNodeJoinDefaultValue implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 流程策划版本ID（冗余字段，便于查询）
     */
    private Long processPlanVersionId;

    /**
     * 流程策划节点ID（冗余字段，便于查询）
     */
    private Long processPlanNodeId;

    /**
     * 节点关联表单的表ID（外键）
     */
    private Long processPlanNodeJoinId;

    /**
     * 字段名称
     */
    private String fieldName;

    /**
     * 默认值（根据控件类型可以是字符串、JSON等）
     */
    private String defaultValue;

    /**
     * 创建时间
     */
    private LocalDateTime createAt;

    /**
     * 更新时间
     */
    private LocalDateTime updateAt;

    /**
     * 创建人ID
     */
    private Long createBy;

    /**
     * 更新人ID
     */
    private Long updateBy;
}
