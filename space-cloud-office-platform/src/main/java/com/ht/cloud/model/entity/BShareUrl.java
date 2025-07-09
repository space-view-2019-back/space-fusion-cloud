package com.ht.cloud.model.entity;

import cn.hutool.core.util.IdUtil;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;

import com.sf.core.model.bo.user.LoginUserInfo;
import com.sf.core.utils.AESUtil;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.MD5Utils;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

/**
 * <p>
 * 
 * </p>
 *
 * @author Wh
 * @since 2025-06-17
 */
@Data
@NoArgsConstructor
@Accessors(chain = true)
@TableName("b_share_url")
public class BShareUrl implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    private Long refId;

    private String cacheUser;

    private String md5;

    private LocalDateTime createAt;

    private Long createBy;

    public BShareUrl(Long refId, LoginUserInfo cacheUser) {
        this.id = IdUtil.getSnowflakeNextId();
        this.refId = refId;
        this.cacheUser = cacheUser.getUsername();
        this.createBy = cacheUser.getUserId();
        this.createAt = LocalDateTime.now();
        this.md5 = MD5Utils.toMD5(String.format("%s_%s_%s",id,refId,createBy));
    }

    public String generateAesKey() {
        return AESUtil.encrypt(JacksonUtil.toJsonString(this));
    }

}
