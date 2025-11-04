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
     * 流程策划版本表id
     */
    private Long processPlanVersionId;

    /**
     * 流程策划节点表id
     */
    private Long processPlanNodeId;

    /**
     * 目标表单id
     */
    private Long targetFormId;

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

    /**
     * 检查/记录人员列表(json数组)
     */
    private String checkRecordUserIds;

    /**
     * 复核人员列表(json数组)
     */
    private String reviewUserIds;

    /**
     * 批准人员列表(json数组)
     */
    private String approveUserIds;
}
