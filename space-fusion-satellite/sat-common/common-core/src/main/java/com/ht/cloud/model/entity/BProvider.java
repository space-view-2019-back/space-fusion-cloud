package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;

/**
 * <p>
 *
 * </p>
 *
 * @author lijinghua
 * @since 2021-06-02
 */
@Data
@EqualsAndHashCode(callSuper = false)
public class BProvider implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键int8-雪花算法
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 供应商中文名称
     */
    private String name;

    /**
     * 供应商英文名称
     */
    private String enName;

    /**
     * 管控地址
     */
    private String srcMark;

    /**
     * 供应商地址
     */
    private String tarMark;

    /**
     * 是否禁用
     */
    private Boolean isDisable;

    /**
     * 加密方式
     */
    @TableField(exist = false)
    private String encryptionType;

    /**
     * 是否为高字节
     */
    private Boolean isHighBit;

    /**
     * 心跳标记。如果未配置，按照卫星标识来发送
     */
    private String heartbeatMark;


    /**
     * 使用供应商目标地址，做为目标地址
     */
    private Boolean isUseTarMark;
}
