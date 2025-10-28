package com.sf.form.model.entity;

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
 * 流程策划节点关联流程表
 * </p>
 *
 * @author Wh
 * @since 2025-10-28
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("r_wave_process_plan_node_join")
public class RWaveProcessPlanNodeJoin implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 流程策划表id
     */
    private Long processPlanId;

    /**
     * 流程策划节点表id
     */
    private Long processPlanVersionId;

    /**
     * 目标流程id
     */
    private Long targetProcessId;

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
