package com.ht.cloud.model.vo.meeting;

import cn.hutool.core.date.DatePattern;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.ht.cloud.enums.MeetingRoomStatusEnum;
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
     * 地点，会议室名称
     */
    private String meetingRoomName;

    /**
     * 会议类型
     */
    private String meetingType;

    /**
     * 是否涉密会议（产生会议类型）
     */
    @JsonIgnore
    private Boolean whetherInSecret;

    /**
     * 是否视频会议（产生会议类型）
     */
    @JsonIgnore
    private Boolean whetherVideo;

    /**
     * 会议主题
     */
    private String subject;

    /**
     * 主持人user_id
     */
    @JsonIgnore
    private Long hostUserId;

    /**
     * 主持人名称
     */
    private String hostUserName;

    /**
     * 参会人员ids
     */
    private String meetingJoinUserIds;

    /**
     * 承办部门id
     */
    private Long chargeDeptId;

    /**
     * 会议备注
     */
    private String remark;



}
