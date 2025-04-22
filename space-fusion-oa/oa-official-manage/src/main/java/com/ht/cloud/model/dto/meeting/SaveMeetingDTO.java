package com.ht.cloud.model.dto.meeting;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.date.DatePattern;
import cn.hutool.core.util.StrUtil;
import cn.hutool.extra.validation.ValidationUtil;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ht.cloud.annotation.ValidJson;
import com.ht.cloud.enums.MeetingNotifyWayEnum;
import com.ht.cloud.enums.MeetingStatusEnum;
import com.ht.cloud.enums.MeetingUnionDebugTypeEnum;
import com.ht.cloud.enums.MeetingVideoDoubleStreamTypeEnum;
import com.ht.cloud.enums.MeetingWarnWayEnum;
import com.ht.cloud.model.entity.BMeeting;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.utils.EntityValidateUtil;
import com.sf.core.utils.JacksonUtil;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.apache.ibatis.javassist.expr.NewArray;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 添加会议室DTO
 */
@Data
@NoArgsConstructor
public class SaveMeetingDTO {


    /**
     * 会议id，数据更新使用
     */
    private Long id;

    /**
     * 会议主题
     */
    @NotBlank(message = "会议主题必填")
    @Size(max = 30, message = "会议主题不能超过30个字符")
    private String subject;

    /**
     * 会议议题
     */
    @Size(max = 500, message = "会议议题不能超过50个字符")
    private String topic;

    /**
     * 会议室id
     */
    @NotNull(message = "会议室id必传，请联系管理员！")
    private Long meetingRoomId;

    /**
     * 抄送人
     */
    private List<Long> applyCopyUserIdList;

    /**
     * 提醒时机 不需要序列化
     */
    @NotEmpty(message = "提醒时机不能为空")
    @Size(min = 1, message = "至少选择一个提醒时机")
    private List<MeetingWarnWayEnum> warnWayList;

    /**
     * 提醒方式 1钉钉通知
     */
    @NotNull(message = "提醒方式必选")
    private MeetingNotifyWayEnum notifyWay;

    /**
     * 是否内网视频会议
     */
    @NotNull(message = "是否内网视频会议必选")
    private Boolean whetherVideo = false;


    /**
     * 是否涉密会议
     */
    @NotNull(message = "是否涉密会议必选")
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
    @Size(max = 500, message = "备注不能超过500个字符")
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
     * 会议联调类型
     */
    private MeetingUnionDebugTypeEnum unionDebugType;


    /**
     * 是否上级领导来访
     */
    @NotNull(message = "是否上级领导来访必选")
    private Boolean whetherSuperiorLeadersVisit;

    /**
     * 是否需要报批
     */
    private Boolean whetherReportApply = false;

    /**
     * 是否双流
     */
    private Boolean whetherDoubleStream = false;

    /**
     * 参会人UserId List
     */
    @NotEmpty(message = "参会人不能为空")
    @Size(min = 1, message = "至少需要一个参会人")
    private List<Long> meetingJoinUserIdsList;

    /**
     * 承办部门id
     */
    @NotNull(message = "承办部门必选")
    private Long chargeDeptId;

    /**
     * 联调时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN)
    private LocalDateTime unionDebugTime;

    /**
     * 视频双流类型
     */
    private MeetingVideoDoubleStreamTypeEnum doubleStreamType;

    /**
     * 联调信息DTO定义
     */
    private UnionDebugMeetingRecordDTO unionDebugMeetingRecordDTO;


    /**
     * 上级领导来访信息 DTO定义
     */
    private MeetingReceptionDTO meetingReceptionDTO;


    /**
     * 协作人
     */
    private List<Long> collaboratorUserIdList;

    /**
     * 外部主持人姓名
     */
    private String externalHostUserName;

    /**
     * 外部参会人名称List
     */
    private List<String> externalMeetingJoinUserNameList;

    /**
     * 会议流程信息
     */
    private SaveMeetingProcessDTO processDTO;



    public BMeeting transEty() {
        String warnWays = null;
        if(CollectionUtil.isNotEmpty(warnWayList)){
            warnWays=JacksonUtil.toJsonString(warnWayList.stream()
                    .map(meetingWarnWayEnum -> String.valueOf(meetingWarnWayEnum.getType())).collect(Collectors.toList()));
        } else {
            warnWays=JacksonUtil.toJsonString(new ArrayList<>());
        }

        // unionDebugMeetingRecordDTO转换成json
        String unionDebugInfo = null;
        if(Objects.nonNull(unionDebugMeetingRecordDTO)){
            unionDebugInfo = JacksonUtil.toJsonString(unionDebugMeetingRecordDTO);
        }

        // meetingReceptionDTO转换成json
        String receptionInfo = null;
        if(Objects.nonNull(meetingReceptionDTO)){
            receptionInfo = JacksonUtil.toJsonString(meetingReceptionDTO);
        }



        String meetingJoinUserIds = null;
        if(CollectionUtil.isNotEmpty(meetingJoinUserIdsList)){
            // 转换成String List
            meetingJoinUserIds = JacksonUtil.toJsonString(meetingJoinUserIdsList.stream().map(String::valueOf).collect(Collectors.toList()));
        } else {
            meetingJoinUserIds = JacksonUtil.toJsonString(new ArrayList<>());
        }

        String applyCopyUserIds = null;
        if(CollectionUtil.isNotEmpty(applyCopyUserIdList)){
            // 转换成String List
            applyCopyUserIds = JacksonUtil.toJsonString(applyCopyUserIdList.stream().map(String::valueOf).collect(Collectors.toList()));
        } else {
            applyCopyUserIds = JacksonUtil.toJsonString(new ArrayList<>());
        }

        String collaboratorUserIds = null;
        if(CollectionUtil.isNotEmpty(collaboratorUserIdList)){
            // 转换成String List
            collaboratorUserIds = JacksonUtil.toJsonString(collaboratorUserIdList.stream().map(String::valueOf).collect(Collectors.toList()));
        } else {
            collaboratorUserIds = JacksonUtil.toJsonString(new ArrayList<>());
        }

        String externalMeetingJoinUserNames = null;
        if(CollectionUtil.isNotEmpty(externalMeetingJoinUserNameList)){
            // 转换成json
            externalMeetingJoinUserNames = JacksonUtil.toJsonString(externalMeetingJoinUserNameList);
        } else {
            externalMeetingJoinUserNames = JacksonUtil.toJsonString(new ArrayList<>());
        }

        return new BMeeting(subject, topic, meetingRoomId, applyCopyUserIds, warnWays, notifyWay, whetherVideo, whetherInSecret, startTime, endTime, remark, status, hostUserId, unionDebugType, whetherSuperiorLeadersVisit, meetingJoinUserIds, whetherReportApply, whetherDoubleStream, chargeDeptId, unionDebugTime, doubleStreamType, unionDebugInfo, collaboratorUserIds, receptionInfo, externalHostUserName,externalMeetingJoinUserNames);
    }

    // 校验参数
    public CommonResponse<?> valid() {
        if(whetherInSecret){
            if(Objects.isNull(whetherReportApply)){
                return CommonResponse.validateError("涉密会议，是否需要报批必选");
            }
        }

        if(Objects.isNull(whetherVideo)){
            return CommonResponse.validateError("是否内网视频会议必选");
        }
        if(whetherVideo) {
            if (MeetingUnionDebugTypeEnum.isUnionDebug(unionDebugType) && Objects.isNull(unionDebugMeetingRecordDTO)) {
                return CommonResponse.validateError("是内网视频会议，联调必须有联调信息");
            }
            if (Objects.isNull(doubleStreamType)) {
                return CommonResponse.validateError("是内网视频会议，双流类型必选");
            }
        }

        if(Objects.isNull(unionDebugType)){
            return CommonResponse.validateError("会议联调记录类型必选");
        }

        if(whetherSuperiorLeadersVisit){
            // 上级领导来访，必须校验领导来访信息，是否填写
            EntityValidateUtil.valid(this.meetingReceptionDTO);
        }

        return CommonResponse.success();
    }

}
