package com.ht.cloud.model.entity;

import com.ht.cloud.model.enums.DataTransmissionConfigTypeEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;

/**
 * <p>
 *
 * </p>
 *
 * @author JiachengLai
 * @since 2021-04-07
 */
@Data
@EqualsAndHashCode(callSuper = false)
public class BDataTransmissionFrameConfig implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键-int8雪花算法
     */
    private Long id;

    /**
     * 字段名称
     */
    private String name;

    /**
     * 字段偏移量（位）
     */
    private Integer bitOffset;

    /**
     * 字段长度（位）
     */
    private Integer bitLength;

    /**
     * 处理方式类型
     */
    private DataTransmissionConfigTypeEnum handleType;

    /**
     * 处理方式内容
     */
    private String handleDetail;

    /**
     * 处理方式描述
     */
    private String handleDesc;

    /**
     * 卫星id
     */
    private Long satelliteId;

}
