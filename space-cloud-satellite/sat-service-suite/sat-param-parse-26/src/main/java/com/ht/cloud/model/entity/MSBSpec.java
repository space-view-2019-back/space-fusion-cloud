package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.util.Date;

/**
 * <p>
 *
 * </p>
 *
 * @author JiachengLai
 * @since 2021-06-16
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("B_SPEC")
public class MSBSpec implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId("GU_ID")
    private String guId;

    @TableField("CODE")
    private String code;

    @TableField("SPEC_DESC")
    private String specDesc;

    @TableField("REF_V")
    private Float refV;

    @TableField("REF_C")
    private Float refC;

    @TableField("REF_R")
    private Integer refR;

    @TableField("VALUE_A")
    private Float valueA;

    @TableField("VALUE_B")
    private Float valueB;

    @TableField("VALUE_C")
    private Float valueC;

    @TableField("INHERIT_TYPE")
    private Integer inheritType;

    @TableField("MODIFY_DATE")
    private Date modifyDate;

    @TableField("MODIFY_USER")
    private String modifyUser;

    @TableField("MODIFY_DESC")
    private String modifyDesc;


}
