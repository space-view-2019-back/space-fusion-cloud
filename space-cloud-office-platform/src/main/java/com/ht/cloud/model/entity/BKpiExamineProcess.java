package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.ht.cloud.enums.ExamProcessNodeEnum;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * <p>
 * 考核计划流程
 * </p>
 *
 * @author Wh
 * @since 2025-06-10
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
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
    private ExamProcessNodeEnum nodeType;

    /**
     * 节点配置（1 直属上级）
     */
    private Integer nodeCfg;

    /**
     * 权重
     */
    private BigDecimal weight;

    /**
     * 评估人ID，节点类型为3时，用这个值
     */
    private Long assessUserId;

    public String mappingType() {
        return nodeType.getDesc();
    }
}
