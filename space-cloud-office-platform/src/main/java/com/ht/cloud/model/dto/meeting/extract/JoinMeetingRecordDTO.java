package com.ht.cloud.model.dto.meeting.extract;

import com.ht.cloud.enums.MeetingDataUpdateTypeEnum;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;


@Data
@NoArgsConstructor
public class JoinMeetingRecordDTO {

    /**
     * 语音记录ID
     */
    @NotNull
    private Long audioId;

    /**
     * 会议记录ID
     */
    @NotNull
    private Long meetingRecordId;
}
