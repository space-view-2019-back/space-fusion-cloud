package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * <p>
 *
 * </p>
 *
 * @author wh
 * @since 2024-08-08
 */
@Data
@TableName("b_voyage_data")
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
public class BVoyageData implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 主键mmsi
     */
    private String mmsi;

    /**
     * IMO号
     */
    private String imo;

    /**
     * 船名
     */
    private String shipName;

    /**
     * 呼号
     */
    private String callSign;

    /**
     * 类型
     */
    private Integer shipType;

    /**
     * 船长
     */
    private Integer length;

    /**
     * 船宽
     */
    private Integer width;

    /**
     * 吃水
     */
    private Float draught;

    /**
     * 预计到达时间
     */
    private String eta;

    /**
     * 到达点
     */
    private String destination;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

    /**
     * 更新时间
     */
    private LocalDateTime timestamp;
}
