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
 * @since 2021-03-15
 */
@Data
@EqualsAndHashCode(callSuper = false)
public class DEnumerate implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键-int8雪花算法
     */
    private Long id;

    /**
     * 字典名称
     */
    private String name;

    /**
     * 字典标签
     */
    private String label;

    /**
     * 字典值
     */
    private String value;

    /**
     * 显示顺序
     */
    private Integer sort;

    /**
     * 生效状态(0-无效 1-有效)
     */
    private Integer status;


}
