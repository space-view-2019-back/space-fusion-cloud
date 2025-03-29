package com.ht.cloud.model.dto.meeting;

import cn.hutool.core.date.DatePattern;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ht.cloud.enums.MeetingNotifyWayEnum;
import com.ht.cloud.enums.MeetingStatusEnum;
import com.ht.cloud.enums.MeetingExternalTypeEnum;
import com.ht.cloud.enums.MeetingWarnWayEnum;
import com.ht.cloud.model.entity.BMeeting;
import com.sf.core.model.bo.CommonResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/**
 * 添加会议室DTO
 */
@Data
@NoArgsConstructor
public class SaveMeetingDTO {



    /**
     * 会议主题
     */
    @NotBlank(message = "会议主题必填")
    private String subject;

    /**
     * 会议议题
     */
    @NotBlank(message = "会议议题必填")
    private String topic;

    /**
     * 会议室id
     */
    @NotNull(message = "会议室id必传，请联系管理员！")
    private Long meetingRoomId;

    /**
     * 抄送人
     */
    private String applyCopyUserIds;

    /**
     * 是否私密
     */
    private Boolean whetherPrivate;

    /**
     * 提醒时机
     * @see MeetingWarnWayEnum
     */
    private String warnWays;

    /**
     * 提醒方式 1钉钉通知
     */
    private MeetingNotifyWayEnum notifyWay;

    /**
     * 是否视频会议
     */
    private Boolean whetherVideo;

    /**
     * 是否视频会议
     */
    private Boolean whetherNoPaper;

    /**
     * 是否涉密会议
     */
    private Boolean whetherInSecret;

    /**
     * 会议开始时间
     */
    @NotNull(message = "会议开始时间不存在，请联系管理员！")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN)
    private LocalDateTime startTime;

    /**
     * 会议结束时间
     */
    @NotNull(message = "会议结束时间不存在，请联系管理员！")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN)
    private LocalDateTime endTime;

    /**
     * 备注
     */
    private String remark;

    /**
     * 会议状态
     */
    private MeetingStatusEnum status;

    /**
     * 主持人user_id
     */
    @NotNull(message = "主持人必选")
    private Long hostUserId;

    /**
     * 外部会议类型
     */
    @NotNull(message = "外部会议必选")
    private MeetingExternalTypeEnum externalType;


    /**
     * 是否上级领导来访
     */
    @NotNull(message = "是否上级领导来访必选")
    private Boolean whetherSuperiorLeadersVisit;

    /**
     * 是否需要报批
     */
    private Boolean whetherReportApply;

    /**
     * 是否双流
     */
    private Boolean whetherDoubleStream;

    /**
     * 参会人UserId List
     */
    private List<Long> meetingJoinUserIds;

    /**
     * 承办部门id
     */
    private Long chargeDeptId;

    /**
     * 联调时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN)
    private LocalDateTime unionDebugTime;

    /**
     * 会提流程信息
     */
    @NotNull
    @Valid
    private SaveMeetingProcessDTO processDTO;


    public BMeeting transEty() {
        return new BMeeting(subject, topic, meetingRoomId, applyCopyUserIds, whetherPrivate, warnWays, notifyWay, whetherVideo, whetherNoPaper, whetherInSecret, startTime, endTime, remark, status, hostUserId, externalType, whetherSuperiorLeadersVisit, whetherReportApply, whetherDoubleStream, chargeDeptId, unionDebugTime);
    }

    // 校验参数
    public CommonResponse<?> valid() {
        if(whetherVideo){
            if(Objects.isNull(unionDebugTime)){
                return CommonResponse.validateError("视频会议，联调时间必填");
            }
        }
        if(whetherInSecret){
            if(Objects.isNull(whetherReportApply)){
                return CommonResponse.validateError("涉密会议，是否需要报批必选");
            }
            if(Objects.isNull(whetherDoubleStream)){
                return CommonResponse.validateError("涉密会议，是否双流必选");
            }
        }
        return CommonResponse.success();
    }

}
