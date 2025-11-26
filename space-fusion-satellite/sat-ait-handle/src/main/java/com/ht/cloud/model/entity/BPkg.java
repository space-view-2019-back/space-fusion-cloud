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
@TableName("B_PKG")
public class BPkg implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "PKG_GUID", type = IdType.ASSIGN_ID)
    private Long pkgGuid;

    private Long parentGuid;

    private String pkgCode;

    private String pkgFlag;

    private Integer pkgLen;

    private String subMask;

    private String subFlag;

    private String pkgDesc;

    private Integer updateTime;

    private Integer validFlag;

    private Integer inheritType;

    private LocalDateTime modifyDate;

    private Long modifyuserGuid;

    private String modifyDesc;

    private Integer subPos;
}
