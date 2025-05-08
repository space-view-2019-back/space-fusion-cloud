package com.ht.cloud.model.dto.meeting;

import cn.hutool.core.date.DatePattern;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.annotation.JsonFormat;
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
public class MeetingCalendarUserInfoDTO {

    /**
     * 创建人唯一id
     */
    private String createUserIdDingUnionId;


    /**
     * 参会人唯一id List
     */
    private List<String> meetingJoinUserIdUnionList;

}
