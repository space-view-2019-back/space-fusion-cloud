package com.ht.cloud.model.dto.meeting;

import cn.hutool.core.date.DatePattern;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ht.cloud.model.vo.meeting.MeetingRoomVo;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.List;


@Data
@NoArgsConstructor
public class QueryAppointDateMeetingDTO {

    /**
     * 指定日期
     */
    @NotNull(message = "指定日期不能为空，请联系管理员！")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN)
    private LocalDate appointDate;

    /**
     * 指定会议室
     */
    @NotNull(message = "必要参数不能为空，请联系管理员")
    private Long meetingRoomId;

}
