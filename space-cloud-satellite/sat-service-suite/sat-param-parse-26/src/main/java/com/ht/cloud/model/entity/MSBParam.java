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
@TableName("B_Param")
public class MSBParam implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId("GU_ID")
    private String guId;

    @TableField("PARA_GUID")
    private String paraGuid;

    @TableField("PARA_CODE")
    private String paraCode;

    @TableField("PARA_NAME")
    private String paraName;

    @TableField("PARA_VALUE_TYPE")
    private Integer paraValueType;

    @TableField("RAW_VALUE_TYPE")
    private Integer rawValueType;

    @TableField("PARA_MODE")
    private Integer paraMode;

    @TableField("PARA_LEN")
    private Integer paraLen;

    @TableField("FRM_NUM")
    private String frmNum;

    @TableField("OFFSET_1")
    private Integer offset1;

    @TableField("OFFSET_2")
    private Integer offset2;

    @TableField("OFFSET_3")
    private Integer offset3;

    @TableField("OFFSET_4")
    private Integer offset4;

    @TableField("PARA_MASK")
    private String paraMask;

    @TableField("PROC_ID")
    private Integer procId;

    @TableField("PROC_DESC")
    private String procDesc;

    @TableField("VALUE_DESC")
    private String valueDesc;

    @TableField("UPDATE_TIME")
    private Integer updateTime;

    @TableField("PARA_UNIT")
    private String paraUnit;

    @TableField("MIN_VALUE")
    private Float minValue;

    @TableField("MAX_VALUE")
    private Float maxValue;

    @TableField("INHERIT_TYPE")
    private Integer inheritType;

    @TableField("MODIFY_DATE")
    private Date modifyDate;

    @TableField("MODIFY_USER")
    private String modifyUser;

    @TableField("MODIFY_DESC")
    private String modifyDesc;

    @TableField(exist = false)
    private String pkgCode;

    public void setParaCode(String paraCode) {
        this.paraCode = paraCode;
        this.pkgCode = RegexUtil.getAll("[A-Z]{0,5}", this.paraCode).get(0);
    }

}
