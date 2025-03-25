package com.sf.basic.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * <p>
 *
 * </p>
 *
 * @author wang
 * @since 2023-01-20
 */
@Data
@EqualsAndHashCode(callSuper = false)
public class SSmsCodeLog implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * ID
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 发送手机号
     */
    private String mobile;

    /**
     * 验证码
     */
    private String code;

    /**
     * 1-登录
     */
    private Integer type;

    /**
     * 发送时间
     */
    private LocalDateTime createTime;

    /**
     * 过期时间
     */
    private LocalDateTime expirationTime;

    public SSmsCodeLog(String mobile, String code, Integer type) {
        super();
        this.mobile = mobile;
        this.code = code;
        this.type = type;
        this.createTime = LocalDateTime.now();
    }

}
