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
 * @since 2021-07-28
 */
@Data
@EqualsAndHashCode(callSuper = false)
public class RUserSatellite implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键 雪花算法
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * user表主键
     */
    private Long userId;

    /**
     * satellite表主键
     */
    private Long satelliteId;

    /**
     * 是否推送卫星消息(卫星出入境信息/遥测信息等)
     * t-推送  f-不推送
     */
    private Boolean isSatelliteInfoReminder;
    /**
     * 是否推送该卫星的参数判读错误消息  t-推送  f-不推送
     */
    private Boolean isParamErrorAlarm;


}
