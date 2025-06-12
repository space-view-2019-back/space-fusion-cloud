package com.ht.cloud.model.entity;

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
 * 考核计划流程
 * </p>
 *
 * @author Wh
 * @since 2025-06-10
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("b_kpi_examine_process")
public class BKpiExamineProcess implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键增id
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 考核计划ID
     */
    private Long examPlanId;

    /**
     * 序号
     */
    private Integer sort;

    /**
     * 节点类型（0：自评  | 1：上级评价  | 2：部门负责人）
     */
    private Integer nodeType;

    /**
     * 节点配置（1 直属上级）
     */
    private String nodeCfg;

    /**
     * 记录创建时间
     */
    private LocalDateTime createdAt;
}
