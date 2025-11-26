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
@TableName("G_SATELITE")
public class GSatelite implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "SATELITE_GUID", type = IdType.ASSIGN_ID)
    private Long sateliteGuid;

    private Long parentGuid;

    private String sateliteName;

    private String sateliteCode;

//    private Integer sateliteNo;
//
    private Long sateliteSerialnum;
//
//    private String sateliteFName;
//
//    private String sateliteFIp;
//
//    private Integer sateliteFPort;
//
//    private String sateliteFUser;
//
//    private String sateliteFPwd;
//
//    private String backSateliteFName;
//
//    private String backSateliteFIp;
//
//    private Integer backSateliteFPort;
//
//    private String backSateliteFUser;
//
//    private String backSateliteFPwd;
//
//    private String sateliteDesc;
//
//    private LocalDateTime updateTime;
//
//    private Long userGuid;
//
    private String sateliteDbName;
//
//    private String sateliteDbIp;
//
//    private Integer sateliteDbPort;
//
//    private String sateliteDbUser;
//
//    private String sateliteDbPass;
}
