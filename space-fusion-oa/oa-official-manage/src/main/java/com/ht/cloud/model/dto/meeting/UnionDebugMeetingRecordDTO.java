package com.ht.cloud.model.dto.meeting;

import cn.hutool.core.date.DatePattern;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ht.cloud.enums.MeetingVideoDoubleStreamTypeEnum;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 其他联调信息DTO
 */
@Data
@NoArgsConstructor
public class UnionDebugMeetingRecordDTO {



    /**
     * 联调时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN)
    private LocalDateTime unionDebugTime;

    /**
     * 开会开始时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN)
    private LocalDateTime startTime;

    /**
     * 开会结束时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN)
    private LocalDateTime endTime;

    /**
     * 会议名称
     */
    private String subject;

    /**
     * 双流联调类型
     */
    private MeetingVideoDoubleStreamTypeEnum doubleStreamType;


    //============= 密级基础信息 =============//
    /** 会议密级（示例值：绝密/机密/秘密） */
    private String secretLevel;

    /** 使用会议室数量 */
    private Integer roomCount;

    //============= 深圳会址信息 =============//
    /** 深圳会议室地点及名称 */
    private String szLocationAndRoomName;

    /** 深圳联系人姓名及电话 */
    private String szContactNameAndPhone;

    /** 深圳东方红联系人及电话 */
    private String szDongfanghongContactAndPhone;

    //============= 对方会址信息 =============//
    /** 对方会议室地点及名称 */
    private String counterpartLocationAndRoomName;


    /** 对方联系人及电话 */
    private String counterpartContactAndPhone;

    //============= 会务详情 =============//
    /** 是否连接参会设备（true/false） */
    private Boolean deviceConnection;

    /** 参会人数 */
    private Integer participantNumber;

    /** 是否需要桌签（true/false） */
    private Boolean needDeskSign;

}
