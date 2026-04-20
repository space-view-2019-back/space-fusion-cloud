package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * <p>
 * 
 * </p>
 *
 * @author Wh
 * @since 2026-04-02
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("b_telemetry_plan")
public class BTelemetryPlan implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键-雪花算法
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 圈次代码
     */
    private String code;

    /**
     * 计划开始时间
     */
    private LocalDateTime scheduledStartTime;

    /**
     * 计划结束时间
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
     * 最高仰角
     */
    private String maxElevation;

    /**
     * 最低仰角
     */
    private String minElevation;

    /**
     * 值班人员b_user_id表id
     */
    private Long caretakerUserId;

    /**
     * 数据更新时间
     */
    private LocalDateTime updateTime;

    /**
     * b_satellite表id
     */
    private Long satelliteId;

    /**
     * 是否是系统自动添加的圈次
     */
    private Boolean isAutoAdd;

    /**
     * 圈次描述
     */
    private String description;

    /**
     * 状态 1 正常 2 取消  3禁用编辑
     */
    private Short status;

    /**
     * 遥测接收地面站id
     */
    private Long receiveStationId;

    /**
     * 指令发送地面站id
     */
    private Long sendStationId;

    /**
     * 计划类型 0：应急 1：普通
     */
    private Integer planType;

    /**
     * 遥测数据dat绝对路径
     */
    private String datFilePath;

    /**
     * 遥测数据文件dat大小
     */
    private Integer datFileSize;

    /**
     * 遥测数据dat解析标识，0-未解析 1-解析中 2-解析成功 3-解析失败
     */
    private Short datFileParseFlag;

    /**
     * 合并详情
     */
    private String mergeDetail;

    /**
     * 圈次异常日志
     */
    private String errorLog;

    /**
     * 圈次值班日志
     */
    private String dutyLog;

    /**
     * 上注圈次标识，true-数据上注圈次 false-普通圈次
     */
    private Boolean uploadFlag;

    /**
     * 任务圈号
     */
    private Integer periodNum;

    /**
     * 是否为测试
     */
    private Boolean isTest;
}
