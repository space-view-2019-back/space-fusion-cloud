package com.ht.cloud.model.entity;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.util.IdUtil;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ht.cloud.model.dto.formation.OrbitControllerConditionDTO;
import com.ht.cloud.model.dto.formation.OrbitControllerResultDTO;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * <p>
 * 
 * </p>
 *
 * @author Wh
 * @since 2025-06-11
 */
@Data
@NoArgsConstructor
@Accessors(chain = true)
@TableName("b_alnes_orbit_ctl")
public class BAlnesOrbitCtl implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 卫星ID
     */
    private Long satelliteId;

    /**
     * 类型 0： 自动规划  1：手动规划
     */
    private Integer type;

    /**
     * 规划条件
     */
    private String condition;

    /**
     * 圈次ID
     */
    private Long telemetryPlanId;

    /**
     * 规划状态  0 规划中 1规划成功  2 规划失败
     */
    private Integer status;

    /**
     * 描述
     */
    private String description;

    /**
     * 规划详情
     */
    private String planDetail;

    /**
     * 创建时间
     */
    private LocalDateTime createAt;

    /**
     * 创建人
     */
    private String createBy;

    /**
     * 是否使用该策略
     */
    private  boolean useData;

    /**
     *  开始时间("yyyy-MM-dd HH:mm:ss")
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN, timezone = "GMT+8")
    private LocalDateTime startTime;

    /**
     * 轨控类型: 是否为聚合规划
     */
    private boolean groupPlan;

    /**
     *  结束时间(""yyyy-MM-dd HH:mm:ss")
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN, timezone = "GMT+8")
    private LocalDateTime endTime;

    /**
     *  结束时间(""yyyy-MM-dd HH:mm:ss")
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN, timezone = "GMT+8")
    private LocalDateTime calcEndTime;

    @TableField(exist = false)
    private Long calcSec;

    @TableField(exist = false)
    private Object planList;

    @TableField(exist = false)
    private String satelliteName;

    @TableField(exist = false)
    private OrbitControllerResultDTO conditionDetail;

    public BAlnesOrbitCtl(Long satelliteId, Integer type, String condition, String createBy, LocalDateTime startTime, LocalDateTime endTime) {
        this.id = IdUtil.getSnowflakeNextId();
        this.satelliteId = satelliteId;
        this.type = type;
        this.condition = condition;
        this.startTime = startTime;
        this.endTime = endTime;
        this.createBy = createBy;
        this.status = 0;
        this.createAt = LocalDateTime.now();
    }

    public BAlnesOrbitCtl(Long satelliteId, Integer type, String condition, Long telemetryPlanId, String createBy, LocalDateTime startTime, LocalDateTime endTime) {
        this(satelliteId, type, condition, createBy,startTime,endTime);
        this.telemetryPlanId = telemetryPlanId;
    }


    public static Integer failStatus(){
        return 2;
    }

    public  static Integer successStatus(){
        return 1;
    }
}
