package com.ht.cloud.model.dto.meeting;

import cn.hutool.core.date.DatePattern;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ht.cloud.enums.MeetingRoomStatusEnum;
import com.ht.cloud.enums.MeetingStatusEnum;
import com.ht.cloud.enums.MeetingTypeEnum;
import com.ht.cloud.model.entity.BMeeting;
import com.ht.cloud.model.entity.BMeetingRoom;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 添加会议室DTO
 */
@Data
@NoArgsConstructor
public class SaveMeetingDTO {


    /**
     * ID
     */
    private Long id;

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
     * 提醒方式
     */
    private Integer warnWay;

    /**
     * 提醒方式 1钉钉通知
     */
    private Integer notifyWay;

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
    private String hostUserIds;

    /**
     * 会议类型
     */
    @NotNull(message = "外部会议必选")
    private MeetingTypeEnum type;


    /**
     * 是否上级领导来访
     */
    @NotNull(message = "是否上级领导来访必选")
    private Boolean whetherSuperiorLeadersVisit;

    /**
     * 参会人UserId List
     */
    private List<Long> meetingJoinUserIds;


    public BMeeting transEty() {
        return new BMeeting(subject, topic, meetingRoomId, applyCopyUserIds, whetherPrivate, warnWay, notifyWay, whetherVideo, whetherNoPaper, whetherInSecret, startTime, endTime, remark, status, hostUserIds, type, whetherSuperiorLeadersVisit);
    }

}
