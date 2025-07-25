package com.ht.cloud.model.entity;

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
 * @author JiachengLai
 * @since 2021-07-16
 */
@Data
@EqualsAndHashCode(callSuper = false)
public class BFileHistory implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 供应商使用的卫星ID
     */
    private String satelliteCatlogNum;

    /**
     * 云或其他文件路径
     */
    private String tarFilePath;

    /**
     * ftp id
     */
    private Long ftpId;

    /**
     * 1 等待上传
     * 2 上传完成
     * 3 下载完成
     */
    private Integer status;

    /**
     * 插入时间
     */
    private LocalDateTime insertTime;

    /**
     * 更新时间
     */
    private LocalDateTime updateTime;

    /**
     * 文件名  含后缀
     */
    private String fileName;

    /**
     * 文件大小
     */
    private Long fileSize;

    /**
     * 文件路径
     */
    private String srcFilePath;

    /**
     * MD5
     */
    private String md5;
    /**
     * 文件类型
     */
    private String type;

    private String description;

}
