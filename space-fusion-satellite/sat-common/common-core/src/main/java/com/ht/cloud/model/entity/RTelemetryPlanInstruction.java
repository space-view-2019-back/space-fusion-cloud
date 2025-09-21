package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.ht.cloud.model.enums.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * <p>
 *
 * </p>
 *
 * @author JiachengLai
 * @since 2021-04-26
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RTelemetryPlanInstruction implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键-int8雪花算法
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 指令类型 1-直接指令 2-间接指令 3-程控指令块 4-程控数据块 ,参考：InstructionTypeEnum
     */
    private InstructionTypeEnum instructionType;

    /**
     * 指令内容
     */
    private String content;

    /**
     * 指令包装后内容
     */
    private String contentBlock;

    /**
     * 指令发送到地面站内容
     */
    private String contentSend;

    /**
     * 若为直接/间接指令，则填对应b_instruction表中id
     */
    private Long instructionId;

    /**
     * 指令执行顺序
     */
    private Integer sort;

    /**
     * 指令描述
     */
    private String description;

    /**
     * 0-等待处理
     * 12-前判中 13-前判通过
     * 21-等待发送 22-发送中 23-发送成功 24-发送失败
     * 31-等待后判 32-后判中 33-后判成功 34-后判失败
     * 41-上注成功
     */
    private InstructionStatusEnum sendStatus = InstructionStatusEnum.HANDLE_WAITING;

    /**
     * 发送描述
     */
    private String sendDesc;

    /**
     * 指令插入时间
     */
    private LocalDateTime insertTime;

    /**
     * 指令状态更新时间
     */
    private LocalDateTime updateTime;

    /**
     * 上注指令的遥测圈次id
     */
    private Long telemetryPlanId;

    /**
     * 指令对应的任务类型
     */
    private TaskTypeEnum taskType;

    /**
     * 指令对应的任务id
     */
    private Long taskId;

    /**
     * 0-正常上注 1-软件上注
     */
    private InstructionUploadTypeEnum sendType = InstructionUploadTypeEnum.NORMAL_UPLOAD;

    /**
     * 1 自动发送指令 2 听口令指令';
     */
    private InsSendTypeEnum instructionSendType = InsSendTypeEnum.AUTO;

    /**
     * 指令重新发送次数
     */
    @Builder.Default
    private Integer resendCount = 0;

    /**
     * 地面站标识
     */
    private String stationMark;

    /**
     * 指令插入人员
     */
    private Long insertUserId;

    /**
     * 卫星ID，软件上注指令，必存，其他类型可为空
     */
    private Long satelliteId;

    /**
     * 8511指令上注申请ID
     */
    private Long applicationId;

    /**
     * 指令实际发往的地面站ID
     */
    private Long sendStationId;

    @Builder.Default
    @TableField(exist = false)
    private Boolean isPass = false;

    /**
     * 指令代号类型
     */
    @TableField(exist = false)
    private String insCodeType;


    public RTelemetryPlanInstruction(InstructionTypeEnum instructionType, String content, Integer sort, Long telemetryPlanId, Long taskId, Long insertUserId, Long satelliteId) {
        this.instructionType = instructionType;
        this.content = content;
        this.sort = sort;
        this.telemetryPlanId = telemetryPlanId;
        this.taskId = taskId;
        this.insertUserId = insertUserId;
        this.satelliteId = satelliteId;
        this.insertTime = LocalDateTime.now();
    }


    public RTelemetryPlanInstruction(Long id, InstructionTypeEnum instructionType, String content, Long instructionId, String description, Long telemetryPlanId, Long satelliteId) {
        this.id = id;
        this.instructionType = instructionType;
        this.content = content;
        this.instructionId = instructionId;
        this.description = description;
        this.telemetryPlanId = telemetryPlanId;
        this.satelliteId = satelliteId;
    }
}
