package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;

import com.ht.cloud.model.enums.AlgorithmTypeEnum;
import com.ht.cloud.model.enums.algorithmCalc.TriggerTimingTypeEnum;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * <p>
 * 算法配置表
 * </p>
 *
 * @author Wh
 * @since 2026-03-01
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("s_algorithm")
public class SAlgorithm implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键id
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 算法名称
     */
    private String algorithmName;

    /**
     * 算法类类型枚举值
     */
    private AlgorithmTypeEnum algorithmType;

    /**
     * 触发时机类型
     */
    private TriggerTimingTypeEnum triggerTimingType;
}
