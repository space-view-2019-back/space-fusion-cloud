package com.ht.cloud.model.dto.meeting;

import cn.hutool.core.date.DatePattern;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ht.cloud.enums.MeetingStatusEnum;
import com.sf.core.model.bo.CommonResponse;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Objects;


@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QueryMeetingJoinUserConflictDTO {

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
     * 会议参与人名称，前端传，用于回显提示
     */
    @NotBlank(message = "会议参与人名称不能为空")
    private String meetingJoinUserName;

    /**
     * 会议参与人id
     */
    @NotNull(message = "会议参与人id不能为空")
    private Long meetingJoinUserId;


    public CommonResponse<?> checkParams() {
        //如果选择了开始或者结束时间，任意一个，则另外一个不能不选
        if (Objects.nonNull(startTime) ^ Objects.nonNull(endTime)) {
            return CommonResponse.validateError("检测开始时间和结束时间必须同时传");
        }
        // 如果两个时间不为空则开始时间不能在结束时间之后
        if (Objects.nonNull(startTime) && Objects.nonNull(endTime) && startTime.isAfter(endTime)) {
            return CommonResponse.validateError("检测开始时间不能在结束时间之后");
        }
        return CommonResponse.success();
    }

}

