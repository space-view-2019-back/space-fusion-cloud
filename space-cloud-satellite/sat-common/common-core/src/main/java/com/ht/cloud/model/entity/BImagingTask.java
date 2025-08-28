package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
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
 * @since 2021-09-16
 */
@Data
@EqualsAndHashCode(callSuper = false)
public class BImagingTask implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键-雪花算法
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 任务类型（可一次填多个任务类型，例如1,2）
     * 1-周期性任务
     * 2-一次性任务
     * 3-应急任务
     */
    private String type;

    /**
     * 任务代号，卫星英文名_yyMMddHHmm
     */
    private String code;

    /**
     * 需求id
     */
    private Long demandId;

    /**
     * 预计开始时间
     */
    private LocalDateTime scheduledStartTime;

    /**
     * 预计结束时间
     */
    private LocalDateTime scheduledEndTime;

    /**
     * 实际开始时间
     */
    private LocalDateTime actualStartTime;

    /**
     * 实际结束时间
     */
    private LocalDateTime actualEndTime;

    /**
     * 成像任务描述
     */
    private String description;

    /**
     * 指令模板id
     */
    private Long templateId;

    /**
     * 指令模板配置
     */
    private String templateConfig;

    /**
     * 测控圈次id
     */
    private Long telemetryPlanId;

    /**
     * 0-未上注 1-已上注 2-指令上注取消
     */
    private Integer instructionFlag;

    /**
     * 卫星id
     */
    private Long satelliteId;

    /**
     * 更新时间
     */
    private LocalDateTime updateTime;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

    /**
     * 侧摆角
     */
    private Double rollAngle;

    /**
     * 偏航角
     */
    private Double headingAngle;

    /**
     * 俯仰角
     */
    private Double pitchAngle;

    /**
     * 关联的数传任务id，对应b_data_transmission_task表，id之间逗号分割
     */
    private String dataTransmissionTaskIds;

    /**
     * 任务圈号
     */
    private Integer periodNum;

    /*==================自定义字段=================*/

    /**
     * 对应上注指令测控圈次
     */
    @TableField(exist = false)
    private BTelemetryPlan telemetryPlan;

    /**
     * 对应卫星
     */
    @TableField(exist = false)
    private BSatellite satellite;

    /**
     * 指令模板id
     */
    @TableField(exist = false)
    private String templateName;
}
