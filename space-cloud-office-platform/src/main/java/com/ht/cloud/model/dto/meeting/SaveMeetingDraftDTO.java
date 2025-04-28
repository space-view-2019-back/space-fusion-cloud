package com.ht.cloud.model.dto.meeting;

import cn.hutool.core.collection.CollectionUtil;
import com.ht.cloud.enums.MeetingVideoDoubleStreamTypeEnum;
import com.ht.cloud.enums.MeetingWarnWayEnum;
import com.ht.cloud.model.entity.BMeeting;
import com.sf.core.utils.JacksonUtil;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

@Data
@NoArgsConstructor
public class SaveMeetingDraftDTO extends BMeeting {

    /**
     * 提醒时机
     */
    private List<MeetingWarnWayEnum> warnWayList;

    /**
     * 抄送人
     */
    private List<Long> applyCopyUserIdList;

    /**
     * 协作人
     */
    private List<Long> collaboratorUserIdList;

    /**
     * 参会人
     */
    private List<Long> meetingJoinUserIdsList;


    /**
     * 上级领导来访信息 DTO定义
     */
    private MeetingReceptionDTO meetingReceptionDTO;

    /**
     * 联调信息DTO定义
     */
    private UnionDebugMeetingRecordDTO unionDebugMeetingRecordDTO;

    /**
     * 外部参会人名称List
     */
    private List<String> externalMeetingJoinUserNameList;

    public void transEty() {
        if(CollectionUtil.isNotEmpty(warnWayList)){
            setWarnWays(JacksonUtil.toJsonString(warnWayList.stream()
                    .map(meetingWarnWayEnum -> String.valueOf(meetingWarnWayEnum.getType())).collect(Collectors.toList())));
        } else {
            setWarnWays(JacksonUtil.toJsonString(new ArrayList<>()));
        }

        // unionDebugMeetingRecordDTO转换成json
        if(Objects.nonNull(unionDebugMeetingRecordDTO)){
            setUnionDebugInfo(JacksonUtil.toJsonString(unionDebugMeetingRecordDTO));
        }

        // meetingReceptionDTO转换成json
        if(Objects.nonNull(meetingReceptionDTO)){
            setReceptionInfo(JacksonUtil.toJsonString(meetingReceptionDTO));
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

        String meetingJoinUserIds = null;
        if(CollectionUtil.isNotEmpty(meetingJoinUserIdsList)){
            // 转换成String List
            meetingJoinUserIds = JacksonUtil.toJsonString(meetingJoinUserIdsList.stream().map(String::valueOf).collect(Collectors.toList()));
        } else {
            meetingJoinUserIds = JacksonUtil.toJsonString(new ArrayList<>());
        }

        String externalMeetingJoinUserNames = null;
        if(CollectionUtil.isNotEmpty(externalMeetingJoinUserNameList)){
            // 转换成json
            externalMeetingJoinUserNames = JacksonUtil.toJsonString(externalMeetingJoinUserNameList);
        } else {
            externalMeetingJoinUserNames = JacksonUtil.toJsonString(new ArrayList<>());
        }

        setApplyCopyUserIds(applyCopyUserIds);

        setCollaboratorUserIds(collaboratorUserIds);

        setMeetingJoinUserIds(meetingJoinUserIds);

        setExternalMeetingJoinUserNames(externalMeetingJoinUserNames);

    }
}
