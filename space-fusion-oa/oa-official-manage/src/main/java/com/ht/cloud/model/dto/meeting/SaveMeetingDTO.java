package com.ht.cloud.model.dto.meeting;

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
import com.sf.core.utils.JacksonUtil;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Set;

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
    @NotBlank(message = "会议议题必填")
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
    @NotBlank(message = "抄送人必选")
    @ValidJson(targetType = List.class, message = "抄送人，必须为JSON数组格式，并且至少选{minElements}人", minElements = 1)
    private String applyCopyUserIds;

    /**
     * 提醒时机，无提醒则则只传空数组
     * @see MeetingWarnWayEnum
     */
    @NotBlank(message = "提醒时机必选，可多选")
    @ValidJson(targetType = List.class, message = "提醒时机，必须为JSON数组格式，并且至少选{minElements}项", minElements = 0)
    private String warnWays;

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
     *  联调信息json，由前端定义和存储
     */
    private String unionDebugInfo;

    /**
     * 上级领导来访信息 DTO定义
     */
    private MeetingReceptionDTO meetingReceptionDTO;


    /**
     * 上级领导来访信息json，由前端定义和存储
     */
    private String receptionInfo;


    /**
     * 协作人user_ids json
     */
    @NotBlank(message = "协作人非必选，但是需要有结构")
    @ValidJson(targetType = List.class, message = "协作人，必须为JSON数组格式", minElements = 0)
    private String collaboratorUserIds;

    /**
     * 会议流程信息
     */
    private SaveMeetingProcessDTO processDTO;



    public BMeeting transEty() {
        return new BMeeting(subject, topic, meetingRoomId, applyCopyUserIds, warnWays, notifyWay, whetherVideo, whetherInSecret, startTime, endTime, remark, status, hostUserId, unionDebugType, whetherSuperiorLeadersVisit, whetherReportApply, whetherDoubleStream, chargeDeptId, unionDebugTime, doubleStreamType, unionDebugInfo, collaboratorUserIds, receptionInfo);
    }

    // 校验参数
    public CommonResponse<?> valid() {
        if(whetherVideo){
            if(Objects.isNull(unionDebugTime)){
                return CommonResponse.validateError("视频会议，联调时间必填");
            }
            if(Objects.isNull(unionDebugType)){
                return CommonResponse.validateError("视频会议，联调类型必选");
            }
            if(MeetingUnionDebugTypeEnum.isUnionDebug(unionDebugType) && StrUtil.isBlank(unionDebugInfo)){
                return CommonResponse.validateError("联调必须有联调信息");
            }
        }
        if(whetherInSecret){
            if(Objects.isNull(whetherReportApply)){
                return CommonResponse.validateError("涉密会议，是否需要报批必选");
            }
            if(Objects.isNull(whetherDoubleStream)){
                return CommonResponse.validateError("涉密会议，是否双流必选");
            }
            if(whetherDoubleStream){
                if(Objects.isNull(doubleStreamType)){
                    return CommonResponse.validateError("涉密会议，是双流，双流类型必选");
                }
            }
        }

        if(whetherSuperiorLeadersVisit){
            if(StrUtil.isBlank(receptionInfo)){
                return CommonResponse.validateError("上级领导来访，请填写来访信息");
            }
            // json转换成DTO
            try {
                this.meetingReceptionDTO = JacksonUtil.parseObject(receptionInfo, MeetingReceptionDTO.class);
            } catch (Exception e) {
                return CommonResponse.validateError("上级领导来访信息，json反序列化转换失败");
            }
            Set<ConstraintViolation<MeetingReceptionDTO>> validate = ValidationUtil.validate(this.meetingReceptionDTO);
            if(validate.size() > 0){
                List<String> list = validate.stream().map(ConstraintViolation::getMessage).toList();
                return CommonResponse.validateError("上级领导来访信息校验失败！" + list);
            }
        }

        if(StrUtil.isNotBlank(unionDebugInfo)){
            try {
                this.unionDebugMeetingRecordDTO = JacksonUtil.parseObject(unionDebugInfo, UnionDebugMeetingRecordDTO.class);
            } catch (Exception e) {
                return CommonResponse.validateError("联调信息，json反序列化转换失败");
            }
        }

        return CommonResponse.success();
    }

}
