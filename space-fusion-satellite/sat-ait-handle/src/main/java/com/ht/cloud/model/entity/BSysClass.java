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
@TableName("B_SYS_CLASS")
public class BSysClass implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "GU_ID", type = IdType.ASSIGN_ID)
    private Long guId;

    private String sysName;

    private String sysCode;

//    private Integer sysType;
//
//    private Long pGuid;
//
//    private Integer inheritType;
//
//    private LocalDateTime modifyDate;
//
//    private Long modifyUser;

    private String modifyDesc;

    public String showCode() {
        return sysName;
    }
}
