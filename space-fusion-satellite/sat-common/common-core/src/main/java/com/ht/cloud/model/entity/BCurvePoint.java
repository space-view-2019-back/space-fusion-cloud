package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;

/**
 * <p>
 *
 * </p>
 *
 * @author JiachengLai
 * @since 2021-03-25
 */
@Data
@EqualsAndHashCode(callSuper = false)
public class BCurvePoint implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键-UUID
     */
    @TableId(type = IdType.ASSIGN_UUID)
    private String id;

    /**
     * 曲线表id
     */
    private String curveId;

    /**
     * X轴坐标
     */
    private Double pointX;

    /**
     * Y轴坐标
     */
    private Double pointY;

    /**
     * 卫星表id
     */
    private Long satelliteId;


}
