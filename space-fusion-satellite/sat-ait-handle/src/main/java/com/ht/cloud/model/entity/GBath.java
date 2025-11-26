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
@TableName("G_BATH")
public class GBath implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "BATH_GUID", type = IdType.ASSIGN_ID)
    private Long bathGuid;

    private Long styleGuid;

    private String bathName;

    private String bathCode;

    private Integer bathSerialnum;

//    private String bathDesc;
//
//    private LocalDateTime updateTime;
//
//    private Long userGuid;
//
//    private Integer bathNo;
//
//    private String bathFName;
//
//    private String bathFIp;
//
//    private Integer bathFPort;
//
//    private String bathFUser;
//
//    private String bathFPwd;
//
//    private String backBathFName;
//
//    private String backBathFIp;
//
//    private Integer backBathFPort;
//
//    private String backBathFUser;
//
//    private String backBathFPwd;
//
//    private String bathDbName;
//
//    private String bathDbIp;
//
//    private Integer bathDbPort;
//
//    private String bathDbUser;
//
//    private String bathDbPass;
}
