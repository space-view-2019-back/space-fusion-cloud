package com.ht.cloud.model.entity;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;

import com.ht.cloud.util.ServiceUtil;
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
@TableName("B_PARA_CLASS")
public class BParaClass implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "PARA_CLASS_GUID", type = IdType.ASSIGN_ID)
    private Long paraClassGuid;

    private Long parentGuid;

    private Long styleGuid;

    private String className;

//    private Integer inheritType;
//
//    private LocalDateTime modifyDate;
//
//    private Long modifyUser;

    private String modifyDesc;

    public String showCode() {
        return className +  modifyDesc;
    }


    public static String getPkgKey(Long groupId,String dbName){
        return String.format("%s_%s", groupId, dbName);
    }

    public String groupKey(String dbName) {
        return getPkgKey(parentGuid, dbName);
    }
}
