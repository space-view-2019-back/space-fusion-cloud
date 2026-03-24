package com.wfms.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.wfms.enums.WorkTypeEnum;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * <p>
 * 预计工时加权配置表
 * </p>
 *
 * @author Wh
 * @since 2026-03-13
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("b_estimate_work_duration_weight")
public class BEstimateWorkDurationWeight implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键id
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 型号ID
     */
    private Long styleId;

    /**
     * 工作类型
     */
    private WorkTypeEnum workType;

    /**
     * 专业组id
     */
    private Long techGroupId;

    /**
     * 权重
     */
    private BigDecimal weight;

    /**
     * 创建人
     */
    private Long createUserId;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

    /**
     * 更新人
     */
    private Long updateUserId;

    /**
     * 更新时间
     */
    private LocalDateTime updateTime;

    /**
     * 删除标记
     */
    private Boolean deleteFlag;
}
