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
 * @author wh
 * @since 2021-07-16
 */
@Data
@EqualsAndHashCode(callSuper = false)
public class BLeoEvent implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键-int8雪花算法
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * LEO卫星号
     */
    private String leoCatalogNumber;

    /**
     * GNSS掩星卫星号
     */
    private String gnssCatalogNumber;

    /**
     * 掩星类型
     */
    private Integer type;

    /**
     * 开始时间
     */
    private LocalDateTime startTime;

    /**
     * 结束时间
     */
    private LocalDateTime endTime;

    /**
     * 开始切点高度
     */
    private String startHeight;

    /**
     * 结束切点高度
     */
    private String endHeight;

    /**
     * 开始纬度
     */
    private String startLatitude;

    /**
     * 结束纬度
     */
    private String endLatitude;

    /**
     * 开始经度
     */
    private String startLongitude;

    /**
     * 结束经度
     */
    private String endLongitude;

    /**
     * 开始时LEO星下点经度
     */
    private String startLeoLongitude;

    /**
     * 开始时LEO星下点纬度
     */
    private String startLeoLatitude;

    /**
     * 结束时LEO星下点经度
     */
    private String endLeoLongitude;

    /**
     * 结束时LEO星下点纬度
     */
    private String endLeoLatitude;

}
