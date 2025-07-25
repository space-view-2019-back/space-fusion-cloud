package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.io.Serializable;

import lombok.*;
import lombok.experimental.Accessors;

/**
 * <p>
 *
 * </p>
 *
 * @author wh
 * @since 2025-02-06
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("r_tcp_config")
public class RTcpConfig implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键-int8雪花算法
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * b_provider_tcp的ID
     */
    private Long tcpId;

    /**
     * b_satellite的ID
     */
    private Long satelliteId;

    /**
     * 卫星标识(16进制)
     */
    private String satelliteCode;

}
