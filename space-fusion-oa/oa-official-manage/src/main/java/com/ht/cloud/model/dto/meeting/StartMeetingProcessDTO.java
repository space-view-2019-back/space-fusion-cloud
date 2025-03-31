package com.ht.cloud.model.dto.meeting;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.util.StrUtil;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ht.cloud.enums.MeetingNotifyWayEnum;
import com.ht.cloud.enums.MeetingStatusEnum;
import com.ht.cloud.enums.MeetingUnionDebugTypeEnum;
import com.ht.cloud.enums.MeetingVideoDoubleStreamTypeEnum;
import com.ht.cloud.enums.MeetingWarnWayEnum;
import com.ht.cloud.model.entity.BMeeting;
import com.sf.core.model.bo.CommonResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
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
public class StartMeetingProcessDTO {


    /**
     * 会议id
     */
    @NotNull(message = "会议id不能为空，请联系管理员！")
    private Long meetingId;


    /**
     * 会议流程信息
     */
    @NotNull(message = "会议流程信息不能为空，请联系管理员！")
    @Valid
    private SaveMeetingProcessDTO processDTO;

}
