package com.sf.suite.model.entity;

import cn.hutool.core.util.IdUtil;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;

import lombok.Data;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * <p>
 * 
 * </p>
 *
 * @author Wh
 * @since 2025-09-12
 */
@Data
@NoArgsConstructor
@Accessors(chain = true)
@TableName("r_fm_computer_user")
public class RFmComputerUser implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 计算机编码
     */
    private Long computerId;

    /**
     * 登录用户名
     */
    private String userName;

    /**
     * 最后扫描时间
     */
    private LocalDateTime lastScanTime;

    /**
     * 添加时间
     */
    private LocalDateTime createAt;

    public RFmComputerUser( Long computerId,String userName) {
        this.id = IdUtil.getSnowflakeNextId();
        this.computerId = computerId;
        this.userName = userName;
        this.createAt = LocalDateTime.now();
        this.lastScanTime = LocalDateTime.now().minusYears(15);
    }

    public static RFmComputerUser make(Long computerId, String userName) {
        return new RFmComputerUser(computerId,userName);
    }
}
