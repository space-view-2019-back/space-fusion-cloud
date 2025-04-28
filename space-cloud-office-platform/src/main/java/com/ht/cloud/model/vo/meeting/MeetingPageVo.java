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
import com.ht.cloud.model.entity.BMeeting;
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
public class MeetingPageVo extends BMeeting {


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
     * 设备名称 json数组
     */
    private String meetingRoomDeviceNames;

    /**
     * 设备id json数组
     */
    private String meetingRoomDeviceIds;

    /**
     * 会议室审批人
     */
    private String meetingRoomApplyUserIds;

    /**
     * 服务器时间
     * 用于给前端显示多属性判断的状态
     * 已预约  审批完成且未超过会议开始时间
     * 进行中  审批完成且在会议起始时间范围内
     * 已完结  审批完成且超过会议结束时间
     */
    private LocalDateTime serverSystemTime;

}
