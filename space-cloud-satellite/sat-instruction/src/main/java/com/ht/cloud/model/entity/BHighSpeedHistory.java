package com.ht.cloud.model.entity;

import cn.hutool.core.date.DatePattern;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ht.cloud.model.enums.HighSpeedHandle;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * <p>
 *
 * </p>
 *
 * @author wh
 * @since 2024-06-27
 */
@Getter
@Setter
@TableName("b_high_speed_history")
public class BHighSpeedHistory implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 卫星ID
     */
    private Long satelliteId;

    /**
     * 开始时间
     */
    private LocalDateTime startTime;

    /**
     * 结束时间
     */
    private LocalDateTime endTime;

    /**
     * 执行状态
     */
    private HighSpeedHandle status;

    /**
     * 插入时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN, timezone = "GMT+8")
    private LocalDateTime insertTime;

    /**
     * 文件名
     */
    private String fileName;

    /**
     * 文件大小
     */
    private Long fileSize;

    /**
     * 处理描述
     */
    private String description;

    /**
     * 处理描述
     */
    private String handleDescription;

    /**
     * 下载信息
     */
    private Long downloadHistoryId;

    /**
     * 上传信息
     */
    private Long uploadHistoryId;


    /**
     * 处理人
     */
    private String handleUser;

    /**
     * 处理时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN)
    private LocalDateTime handleTime;


    /*========虚拟字段========*/

    /**
     * 卫星名
     */
    @TableField(exist = false)
    private String sateName;

    public void changeHandel(HighSpeedHandle status, String description) {
        this.status = status;
        this.handleDescription = description;
    }
}
