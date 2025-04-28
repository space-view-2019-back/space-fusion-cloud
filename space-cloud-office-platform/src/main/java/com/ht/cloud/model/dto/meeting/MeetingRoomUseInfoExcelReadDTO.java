package com.ht.cloud.model.dto.meeting;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.annotation.TableField;
import com.ht.cloud.enums.*;
import com.ht.cloud.model.entity.BMeeting;
import com.ht.cloud.model.entity.RMeetingJoinUser;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import com.sf.core.utils.JacksonUtil;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Data
@NoArgsConstructor
public class MeetingRoomUseInfoExcelReadDTO {

    @TableField("会议主题")
    private String meetingSubject;

    @TableField("会议室")
    private String meetingRoom;

    @TableField("是否无纸化会议")
    //是、否
    private String paperless;

    @TableField("会议预订人")
    private String booker;

    @TableField("主持人")
    private String host;

    @TableField("参会人员")
    private String participants;

    @TableField("是否涉密会")
    //是、否
    private String confidential;

    @TableField("是否视频会议")
    //是、否
    private String videoConference;

    @TableField("是否报批")
    //是、否
    private String approved;

    @TableField("会议议题")
    private String topic;

    @TableField("会议开始时间")
    //2025-04-13 23:00
    private String meetingStartTime;

    @TableField("会议结束时间")
    //2025-04-13 23:00
    private String meetingEndTime;

    @TableField("会议预定日期")
    //2025-03-28
    private String meetingBookDate;

    @TableField("会议描述")
    private String meetingDescription;

    @TableField("抄送人")
    private String ccPersons;

    @TableField("是否审批")
    //是、否
    private Boolean approvedFlag;

    @TableField("会议状态")
    // 已取消、未进行、审批拒绝、审批撤销
    private String meetingStatus;

    @TableField("视频双流")
    //接收双流、无双流 、空
    private String videoDualStream;

    public String calcHost() {
        return StrUtil.isBlank(host)?booker:host;
    }

    public boolean transBoolean(String data) {
        if (StrUtil.isBlank(data)) {
            return false;
        }
        return Objects.equals(data, "是");
    }

    public List<String> splitUser(String data){
      return  StrUtil.split(data,"、");
    }

    public LocalDateTime toTime(String data){
        return  LocalDateTimeUtil.parse(data, DatePattern.NORM_DATETIME_MINUTE_PATTERN);
    }

    public MeetingStatusEnum meetingStatus(){
        switch (meetingStatus){
            case "已取消","审批撤销":
                return MeetingStatusEnum.CANCEL;
            case "未进行":
                return MeetingStatusEnum.PROCESS_COMPLETED;
            case "审批拒绝":
                return MeetingStatusEnum.REJECT;
            default:
                return MeetingStatusEnum.PROCESS_COMPLETED;
        }
    }

    public MeetingVideoDoubleStreamTypeEnum streamTypeEnum(){
        if(StrUtil.isBlank(videoDualStream)){
            return MeetingVideoDoubleStreamTypeEnum.NO_DOUBLE_STREAM;
        }
        switch (videoDualStream){
            case "接收双流":
                return MeetingVideoDoubleStreamTypeEnum.RECEIVE_DOUBLE_STREAM;
            default:
                return MeetingVideoDoubleStreamTypeEnum.NO_DOUBLE_STREAM;
        }
    }

    public String toUserJson(String data, Map<String, UserBasicInfoVo> userNameToIdMap){
        // userNameToIdMap.get( item)存在才getId，不存在则返回null，然后过滤掉null的
        return JacksonUtil.toJsonString(splitUser(data).stream().map(item-> Objects.nonNull(userNameToIdMap.get(item)) ? userNameToIdMap.get(item).getId() : null).filter(Objects::nonNull).toList());
    }

    public BMeeting transEty(Map<String, Long> roomNameToIdMap , Map<String, UserBasicInfoVo> userNameToIdMap, List<RMeetingJoinUser> addJoinUserList){
        BMeeting bMeeting = new BMeeting();
        bMeeting.setId(IdUtil.getSnowflakeNextId());
        bMeeting.setSubject(meetingSubject);
        bMeeting.setTopic(topic);
        bMeeting.setMeetingRoomId(roomNameToIdMap.get(meetingRoom));
        bMeeting.setApplyCopyUserIds(toUserJson(ccPersons,userNameToIdMap));
        bMeeting.setWarnWays(JacksonUtil.toJsonString(List.of(MeetingWarnWayEnum.BEFORE_FIFTEEN_MIN)));
        bMeeting.setNotifyWay(MeetingNotifyWayEnum.DINGDING);
        bMeeting.setWhetherVideo(transBoolean(videoConference));
        bMeeting.setWhetherInSecret(transBoolean(confidential));
        bMeeting.setStartTime(toTime(meetingStartTime));
        bMeeting.setEndTime(toTime(meetingEndTime));
        bMeeting.setRemark(meetingDescription);
        bMeeting.setCreateTime(LocalDateTimeUtil.parse(meetingBookDate, DatePattern.NORM_DATE_PATTERN));
        bMeeting.setStatus(meetingStatus());
        bMeeting.setPromoterUserId(Objects.nonNull(userNameToIdMap.get(booker)) ? userNameToIdMap.get(booker).getId() : null);
        bMeeting.setCreateUserId(Objects.nonNull(userNameToIdMap.get(booker)) ? userNameToIdMap.get(booker).getId() : null);
        bMeeting.setHostUserId(Objects.nonNull(userNameToIdMap.get(calcHost())) ? userNameToIdMap.get(calcHost()).getId() : null);
        bMeeting.setWhetherReportApply(transBoolean(approved));
        bMeeting.setDoubleStreamType(streamTypeEnum());
        bMeeting.setMeetingJoinUserIds(toUserJson(participants,userNameToIdMap));
        bMeeting.setUnionDebugType(MeetingUnionDebugTypeEnum.NO_RECORD);
        // 这个数据有入库的需要
         addJoinUserList.addAll(
             JacksonUtil.jsonToList( bMeeting.getMeetingJoinUserIds(),Long.class).stream().map(userId-> new RMeetingJoinUser().setMeetingId(bMeeting.getId()).setUserId(userId)).toList());
        bMeeting.setChargeDeptId(Objects.nonNull(userNameToIdMap.get(booker)) ? userNameToIdMap.get(booker).getRootDeptId() : null);
        return bMeeting;
    }

}
