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
 * @since 2021-07-12
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("B_Command")
public class MSBCommand implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId("GU_ID")
    private String guId;

    @TableField("CLASS_GUID")
    private String classGuid;

    @TableField("CMD_CODE")
    private String cmdCode;

    @TableField("CMD_NAME")
    private String cmdName;

    @TableField("TYPE_ID")
    private Integer typeId;

    @TableField("CMD_LENG")
    private Integer cmdLeng;

    @TableField("CMD_CONTENT")
    private String cmdContent;

    @TableField("LEVEL")
    private Integer level;

    @TableField("SEND_FLAG")
    private Integer sendFlag;

    @TableField("DFT_PRE_GUID")
    private String dftPreGuid;

    @TableField("DFT_NEXT_GUID")
    private String dftNextGuid;

    @TableField("STLT_CODE")
    private String stltCode;

    @TableField("MODIFY_DESC")
    private String modifyDesc;

    @TableField("MODIFY_USER")
    private String modifyUser;

    @TableField("MODIFY_DATE")
    private Date modifyDate;

    @TableField("INHERIT_TYPE")
    private Integer inheritType;


}
