package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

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
public class BDataTransmissionTask implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键-int8雪花算法
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 任务代号，卫星英文名_yyMMddHHmm
     */
    private String code;

    /**
     * 预计开始时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime scheduledStartTime;

    /**
     * 预计结束时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime scheduledEndTime;

    /**
     * 预计持续时间，单位 秒
     */
    private Integer scheduledDuration;

    /**
     * 最高仰角
     */
    private Float maxElevation;

    /**
     * 最低仰角
     */
    private Float minElevation;

    /**
     * 数传任务指令模板配置，JSON格式存储
     */
    private String instructionConfig;

    /**
     * 任务模板id，对应b_instruction_template表id
     */
    private Long instructionTemplateId;

    /**
     * 数传任务描述
     */
    private String description;

    /**
     * 数传整包数据dat绝对路径
     */
    private String datFilePath;

    /**
     * 数传文件dat大小
     */
    private Long datFileSize;

    /**
     * 数传整包数据dat开始帧地址，十六进制字符串
     */
    private String datFileFrameStartAddress;

    /**
     * 数传整包数据dat结束帧地址，十六进制字符串
     */
    private String datFileFrameEndAddress;

    /**
     * 数传帧数据质量
     */
    private Float datFileQuality;

    /**
     * 数传帧数据质量详情（含接收总帧数、正确帧数、错误帧数），JSON格式存储
     */
    private String datFileQualityDetail;

    /**
     * 各虚拟信道的推送标识（0-未推送 1-推送中 2-推送成功 3-推送失败），JSON格式存储
     */
    private String virtualChannelDataPushFlag;

    /**
     * 指令上注标识，0-未上注 1-上注成功 2-上注失败
     */
    private Integer instructionSendFlag;

    /**
     * 数传整包数据dat解析标识，0-未解析 1-解析中 2-解析成功 3-解析失败
     */
    private Integer datFileParseFlag;

    /**
     * 遥测圈次id，对应b_telemetry_plan表id
     */
    private Long telemetryPlanId;

    /**
     * 地面站id，对应b_station表id
     */
    private Long stationId;

    /**
     * 卫星id，对应b_satellite表id
     */
    private Long satelliteId;

    /**
     * 关联的成像任务id，对应b_imaging_task表，id之间逗号分割
     */
    private String imagingTaskIds;

    /**
     * 任务实际开始时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime actualStartTime;

    /**
     * 任务实际结束时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime actualEndTime;

    /**
     * 实际持续时间，单位 秒
     */
    private Integer actualDuration;

    /**
     * 数传任务创建时间
     */
    private LocalDateTime createTime;

    /**
     * 最近更新时间
     */
    private LocalDateTime updateTime;

    /**
     * 值班日志
     */
    private String dutyLog;

    /**
     * 码速率
     */
    private Double codeRate;

    /**
     * 各虚拟信道连续性质量详情（总帧数、连续帧数、不连续帧数）
     */
    private String virtualChannelQualityDetail;

    /**
     * 任务圈号
     */
    private Integer periodNum;

    /**
     * 是否是测试圈次
     */
    private Boolean isTest;

    /**
     * 状态 1 正常 2 取消  3禁用编辑
     */
    private Integer status = 1;

    /*==================自定义字段=================*/

    /**
     * 卫星对象
     */
    @TableField(exist = false)
    private String satelliteName;

    /**
     * 地面站对象
     */
    @TableField(exist = false)
    private BStation station;

    /**
     * 数传任务对应指令上注的测控圈次
     */
    @TableField(exist = false)
    private BTelemetryPlan telemetryPlan;

    /**
     * 所用地面站对应的地面站运营商
     */
    @TableField(exist = false)
    private BProvider provider;

    /**
     * 指令模板名称,对应b_instruction_template中的name
     */
    @TableField(exist = false)
    private String instructionTemplateName;

    @TableField(exist = false)
    private Integer taskType = 2;

    /**
     * 数传任务对应的指令
     */
    @TableField(exist = false)
    private List<RTelemetryPlanInstruction> planInstructions;

    /**
     * 数传任务对应的任务数据
     */
    @TableField(exist = false)
    private List<BTaskData> taskDataList;

    /**
     * 接收站点
     */
    @TableField(exist = false)
    private String receiveStation;
}
