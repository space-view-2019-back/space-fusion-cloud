package com.ht.cloud.model.entity;

import cn.hutool.core.date.DatePattern;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * <p>
 *
 * </p>
 *
 * @author wh
 * @since 2024-06-06
 */
@Getter
@Setter
@TableName("b_param_image")
@NoArgsConstructor
public class BParamImage implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 图像ID
     */
    private Integer imageId;

    /**
     * 图像总包数
     */
    private Integer imagePkgTotal;

    /**
     * 卫星ID
     */
    private Long satelliteId;

    /**
     * 接收开始时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_MS_PATTERN, timezone = "GMT+8")
    private LocalDateTime startTime;

    /**
     * 接收结束时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_MS_PATTERN, timezone = "GMT+8")
    private LocalDateTime endTime;

    /**
     * 图像时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_MS_PATTERN, timezone = "GMT+8")
    private LocalDateTime imageTime;

    /**
     * 圈次ID
     */
    private Long telemetryPlanId;

    /**
     * 图形地址
     */
    private String imageUrl;

    /**
     * 是否完整
     */
    private boolean complete;

    /**
     * 是否完整
     */
    private String errorDesc;

    /**
     * 图像时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_MS_PATTERN, timezone = "GMT+8")
    private LocalDateTime createTime;

    /**
     * 数据来源
     */
    private String dataSource;

    /*========================*/

    /**
     * 卫星名称
     */
    @TableField(exist = false)
    private String sateName;

    /**
     * 圈次代号
     */
    @TableField(exist = false)
    private String planCode;

    public void setImageInfo(String dataSource,Integer imageId, Integer imagePkgTotal, Long satelliteId, LocalDateTime startTime) {
        this.dataSource = dataSource;
        this.imageId = imageId;
        this.imagePkgTotal = imagePkgTotal-1;
        this.satelliteId = satelliteId;
        this.startTime = startTime;
        this.imageTime = startTime;
        this.complete = false;
        this.createTime = LocalDateTime.now();
    }

}
