package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.util.List;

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
public class BCurve implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键-UUID
     */
    @TableId(type = IdType.ASSIGN_UUID)
    private String id;

    /**
     * 曲线代号
     */
    private String code;

    /**
     * 曲线含义描述
     */
    private String curveDesc;

    /**
     * 在曲线点表中的数量
     */
    private Integer pointNum;

    /**
     * 卫星id
     */
    private Long satelliteId;

    /*============参数同步时用 ==============*/
    /**
     * 曲线点表
     */
    @TableField(exist = false)
    private List<BCurvePoint> curvePointList;

}
