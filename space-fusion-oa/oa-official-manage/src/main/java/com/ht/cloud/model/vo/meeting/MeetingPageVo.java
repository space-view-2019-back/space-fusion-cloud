package com.ht.cloud.model.vo.meeting;

import cn.hutool.core.date.DatePattern;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.ht.cloud.enums.MeetingNotifyWayEnum;
import com.ht.cloud.enums.MeetingRoomStatusEnum;
import com.ht.cloud.enums.MeetingStatusEnum;
import com.ht.cloud.enums.MeetingUnionDebugTypeEnum;
import com.ht.cloud.enums.MeetingVideoDoubleStreamTypeEnum;
import com.ht.cloud.enums.MeetingWarnWayEnum;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 我的会议，会议分页列表
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class MeetingPageVo {


    /**
     * 会议室名称
     */
    private String meetingRoomName;

    /**
     * 会议室图片
     */
    private String meetingRoomPic;

    /**
     * 会议室地点
     */
    private String meetingLocation;

    /**
     * 设备id json数组
     */
    private String meetingRoomDeviceNames;


    /**
     * 主键id
     */
    private Long id;

    /**
     * 会议主题
     */
    private String subject;

    /**
     * 会议议题
     */
    private String topic;

    /**
     * 会议室id
     */
    private Long meetingRoomId;

    /**
     * 抄送人
     */
    private String applyCopyUserIds;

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
     * 是否内网视频会议
     */
    private Boolean whetherVideo;


    /**
     * 是否涉密会议
     */
    @NotNull(message = "是否涉密会议必选")
    private Boolean whetherInSecret;

    /**
     * 会议开始时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN)
    private LocalDateTime startTime;

    /**
     * 会议结束时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN)
    private LocalDateTime endTime;

    /**
     * 备注
     */
    private String remark;

    /**
     * 添加人
     */
    private Long createUserId;

    /**
     * 添加时间
     */
    private LocalDateTime createTime;

    /**
     * 更新人
     */
    private Long updateUserId;

    /**
     * 更新时间
     */
    private LocalDateTime updateTime;

    /**
     * 会议状态
     */
    private MeetingStatusEnum status;

    /**
     * 主持人user_id
     */
    private Long hostUserId;

    /**
     * 会议发起人
     */
    private Long promoterUserId;

    /**
     * 会议联调类型
     */
    private MeetingUnionDebugTypeEnum unionDebugType;

    /**
     * 是否上级领导来访
     */
    private Boolean whetherSuperiorLeadersVisit;

    /**
     * 参会人user_ids
     */
    private String meetingJoinUserIds;

    /**
     * 是否需要报批
     */
    private Boolean whetherReportApply;

    /**
     * 是否双流
     */
    private Boolean whetherDoubleStream;

    /**
     * 承办部门id
     */
    private Long chargeDeptId;

    /**
     * 联调时间
     */
    private LocalDateTime unionDebugTime;

    /**
     * 视频双流类型
     */
    private MeetingVideoDoubleStreamTypeEnum doubleStreamType;

    /**
     *  联调信息json
     * @see com.ht.cloud.model.dto.meeting.UnionDebugMeetingRecordDTO
     */
    private String unionDebugInfo;

    /**
     * 协作人user_ids json
     */
    private String collaboratorUserIds;



}
