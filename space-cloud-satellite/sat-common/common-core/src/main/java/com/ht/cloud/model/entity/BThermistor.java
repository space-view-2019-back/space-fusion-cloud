package com.ht.cloud.model.entity;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;

/**
 * <p>
 *
 * </p>
 *
 * @author JiachengLai
 * @since 2021-10-25
 */
@Data
@EqualsAndHashCode(callSuper = false)
public class BThermistor implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键-雪花算法
     */
    private Long id;

    /**
     * 热敏电阻类型
     */
    private String type;

    /**
     * 热敏电阻描述
     */
    private String description;

    /**
     * 热敏电阻T-R转换公式
     */
    private String tRFormula;


}
