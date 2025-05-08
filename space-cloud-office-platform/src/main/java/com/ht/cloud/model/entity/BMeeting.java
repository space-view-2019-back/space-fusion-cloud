package com.ht.cloud.model.entity;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.util.StrUtil;
import cn.hutool.extra.spring.SpringUtil;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Objects;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.ht.cloud.enums.MeetingNotifyWayEnum;
import com.ht.cloud.enums.MeetingStatusEnum;
import com.ht.cloud.enums.MeetingUnionDebugTypeEnum;
import com.ht.cloud.enums.MeetingVideoDoubleStreamTypeEnum;
import com.ht.cloud.enums.MeetingWarnWayEnum;
import com.ht.cloud.model.dto.ding.CustomCardDataDTO;
import com.ht.cloud.service.IBMeetingRoomService;
import com.ht.cloud.service.feign.SpaceFusionBasicFeignService;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * <p>
 * 会议表
 * </p>
 *
 * @author Wh
 * @since 2025-03-25
 */
@NoArgsConstructor
@Getter
@Setter
@Accessors(chain = true)
@TableName("b_meeting")
public class BMeeting extends DingCardEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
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
    @Deprecated
    private Boolean whetherDoubleStream;

    /**
     * 承办部门id
     */
    private Long chargeDeptId;

    /**
     * 联调时间
     */
    @Deprecated
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN)
    private LocalDateTime unionDebugTime;

    /**
     * 视频双流类型
     */
    private MeetingVideoDoubleStreamTypeEnum doubleStreamType;

    /**
     *  联调信息json
     */
    private String unionDebugInfo;

    /**
     * 协作人user_ids json
     */
    private String collaboratorUserIds;

    /**
     * 提醒钉钉日历id
     */
    private String warnDingCalendarId;

    /**
     * 领导来访接待信息json
     */
    private String receptionInfo;

    /**
     * 流程ID
     */
    private Long processId;

    /**
     * 外部主持人姓名
     */
    private String externalHostUserName;


    /**
     * 外部参会人姓名json数组
     */
    private String externalMeetingJoinUserNames;


    public BMeeting(String subject, String topic, Long meetingRoomId, String applyCopyUserIds, String warnWays, MeetingNotifyWayEnum notifyWay, Boolean whetherVideo, Boolean whetherInSecret, LocalDateTime startTime, LocalDateTime endTime, String remark, MeetingStatusEnum status, Long hostUserId, MeetingUnionDebugTypeEnum unionDebugType, Boolean whetherSuperiorLeadersVisit, String meetingJoinUserIds, Boolean whetherReportApply, Boolean whetherDoubleStream, Long chargeDeptId, LocalDateTime unionDebugTime, MeetingVideoDoubleStreamTypeEnum doubleStreamType, String unionDebugInfo, String collaboratorUserIds, String receptionInfo, String externalHostUserName, String externalMeetingJoinUserNames) {
        this.subject = subject;
        this.topic = topic;
        this.meetingRoomId = meetingRoomId;
        this.applyCopyUserIds = applyCopyUserIds;
        this.warnWays = warnWays;
        this.notifyWay = notifyWay;
        this.whetherVideo = whetherVideo;
        this.whetherInSecret = whetherInSecret;
        this.startTime = startTime;
        this.endTime = endTime;
        this.remark = remark;
        this.status = status;
        this.hostUserId = hostUserId;
        this.unionDebugType = unionDebugType;
        this.whetherSuperiorLeadersVisit = whetherSuperiorLeadersVisit;
        this.meetingJoinUserIds = meetingJoinUserIds;
        this.whetherReportApply = whetherReportApply;
        this.whetherDoubleStream = whetherDoubleStream;
        this.chargeDeptId = chargeDeptId;
        this.unionDebugTime = unionDebugTime;
        this.doubleStreamType = doubleStreamType;
        this.unionDebugInfo = unionDebugInfo;
        this.collaboratorUserIds = collaboratorUserIds;
        this.receptionInfo = receptionInfo;
        this.externalHostUserName = externalHostUserName;
        this.externalMeetingJoinUserNames = externalMeetingJoinUserNames;
    }

    @Override
    public void putCardParams(Map<String, CustomCardDataDTO> customCardDataMaps) {
        SpaceFusionBasicFeignService spaceFusionBasicFeignService = SpringUtil.getBean(SpaceFusionBasicFeignService.class);
        CommonResponse<Map<Long, UserBasicInfoVo>> useredBasicMap = spaceFusionBasicFeignService.userBasicMap();
        IBMeetingRoomService meetingRoomService = SpringUtil.getBean(IBMeetingRoomService.class);
        BMeetingRoom bMeetingRoom = meetingRoomService.getById(meetingRoomId);
        UserBasicInfoVo userBasicInfoVo = useredBasicMap.getInfo().get(promoterUserId);
        String promoterUserName = Objects.nonNull(userBasicInfoVo) ? userBasicInfoVo.getNickname() : null;
        customCardDataMaps.get("topic").setValue(topic);
        customCardDataMaps.get("promoter_user_name").setValue(promoterUserName);
        customCardDataMaps.get("start_date").setValue(
                cn.hutool.core.date.DateUtil.format(startTime, "yyyy-MM-dd")
        );
        customCardDataMaps.get("start_to_end").setValue(
                cn.hutool.core.date.DateUtil.format(startTime, "yyyy-MM-dd HH:mm") + "-" + cn.hutool.core.date.DateUtil.format(endTime, "yyyy-MM-dd HH:mm")
        );
        customCardDataMaps.get("meeting_room_name").setValue(bMeetingRoom.getName());
        customCardDataMaps.get("location").setValue(bMeetingRoom.getLocation());
    }
}
