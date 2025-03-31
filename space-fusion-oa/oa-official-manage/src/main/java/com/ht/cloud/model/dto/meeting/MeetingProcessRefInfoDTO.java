package com.ht.cloud.model.dto.meeting;

import cn.hutool.core.date.DatePattern;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ht.cloud.enums.MeetingExternalTypeEnum;
import com.ht.cloud.enums.MeetingStatusEnum;
import com.ht.cloud.model.entity.BMeeting;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 会议流程RefInfoDTO
 */
@Data
@NoArgsConstructor
public class MeetingProcessRefInfoDTO {

    /**
     * 会议信息
     */
    private BMeeting meeting;

    private Map<String, String> cardParamMap;

}
