package com.ht.cloud.model.dto.meeting;

import cn.hutool.core.date.DatePattern;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ht.cloud.enums.MeetingStatusEnum;
import com.sf.core.model.bo.CommonResponse;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;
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
     * 会议参与人idList
     */
    @NotEmpty(message = "会议参与人idList不能为空")
    @Size(min = 1, message = "会议参与人idList至少有一个")
    private List<Long> meetingJoinUserIdList;

    /**
     * 会议id，编辑的时候传，用于排除自己
     */
    private Long meetingId;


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

