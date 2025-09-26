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
@TableName("b_fm_computer")
public class BFmComputer implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 雪花ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 设备编码
     */
    private String hostName;

    /**
     * 添加时间
     */
    private LocalDateTime createAt;

    public BFmComputer( String hostName) {
        this.id = IdUtil.getSnowflakeNextId();
        this.hostName = hostName;
        this.createAt = LocalDateTime.now();
    }

    public static BFmComputer make(String hostName) {
        return new BFmComputer(hostName);
    }
}
