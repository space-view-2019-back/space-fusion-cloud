package com.ht.cloud.model.dto.meeting;

import cn.hutool.core.date.DatePattern;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ht.cloud.enums.MeetingStatusEnum;
import com.ht.cloud.enums.MeetingStatusShowEnum;
import com.ht.cloud.model.vo.meeting.MeetingRoomVo;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;


@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QueryMeetingExportToSendDTO {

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
     * 会议室id List
     */
    private List<Long> meetingRoomIdList;


    private MeetingStatusEnum meetingStatusEnum;


    public CommonResponse<?> checkParams() {
        //如果选择了开始或者结束时间，任意一个，则另外一个不能不选
        if (Objects.nonNull(startTime) ^ Objects.nonNull(endTime)) {
            return CommonResponse.validateError("开始时间和结束时间必须同时选择");
        }
        // 如果两个时间不为空则开始时间不能在结束时间之后
        if (Objects.nonNull(startTime) && Objects.nonNull(endTime) && startTime.isAfter(endTime)) {
            return CommonResponse.validateError("开始时间不能在结束时间之后");
        }
        return CommonResponse.success();
    }

}

