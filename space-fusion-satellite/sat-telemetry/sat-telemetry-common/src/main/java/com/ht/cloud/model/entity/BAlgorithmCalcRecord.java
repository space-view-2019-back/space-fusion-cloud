package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import com.ht.cloud.model.enums.algorithmCalc.AlgorithmTypeEnum;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * <p>
 * 算法计算结果记录表
 * </p>
 *
 * @author Wh
 * @since 2026-03-01
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("b_algorithm_calc_record")
public class BAlgorithmCalcRecord implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键id
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 算法id
     */
    private Long algorithmId;

    /**
     * 卫星id
     */
    private Long satelliteId;

    /**
     * 计算结果
     */
    private BigDecimal calcResult;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

    /**
     * 计算过程数据
     */
    private String calcProcessData;

    /**
     * 算法类类型枚举值(冗余)
     */
    private AlgorithmTypeEnum algorithmType;

    /**
     * 计算日期
     */
    private LocalDate calcDate;

    /**
     * 算法关联卫星id
     */
    private Long algorithmSatelliteId;
}
