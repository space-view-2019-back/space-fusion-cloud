package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;

/**
 * <p>
 *
 * </p>
 *
 * @author JiachengLai
 * @since 2021-07-20
 */
@Data
@EqualsAndHashCode(callSuper = false)
public class BFtpConfig implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键-int8雪花算法
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long providerId;

    private String name;

    private String host;

    private Integer port;

    private String type;

    private String ftpUser;

    private String ftpPwd;

    private String uploadPath;

    private String copyPath;

    private String downloadPath;

    /**
     * 1 扫描  2 推送
     */
    private Integer function;

    /**
     * 供应商使用的卫星ID
     */
    private String satelliteCatlogNum;

    /**
     * 文件前缀
     */
    private String filePrefix;

    /**
     * 文件时间与当前时间相差时长（秒）
     */
    private Long betweenSecond;

}
