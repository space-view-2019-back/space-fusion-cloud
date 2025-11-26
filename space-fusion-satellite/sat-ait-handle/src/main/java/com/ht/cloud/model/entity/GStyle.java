package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

/**
 * <p>
 * 
 * </p>
 *
 * @author wh
 * @since 2025-11-10
 */
@Getter
@Setter
@TableName("G_STYLE")
public class GStyle implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "STYLE_GUID", type = IdType.ASSIGN_ID)
    private Long styleGuid;

    private String styleName;

    private String styleCode;

    private Integer styleSerialnum;

    private String styleDesc;

    private String styleDbName;

    private String styleDbIp;

    private Integer styleDbPort;

    private String styleDbUser;

    private String sytleDbPass;

//    private String styleFName;
//
//    private String styleFIp;
//
//    private Integer styleFPort;
//
//    private String styleFUser;
//
//    private String styleFPwd;
//
//    private String backStyleFName;
//
//    private String backStyleFIp;
//
//    private Integer backStyleFPort;
//
//    private String backStyleFUser;
//
//    private String backSytleFPwd;
//
//    private LocalDateTime updateTime;
//
//    private Long userGuid;
//
//    private String styleDbDriver;
}
