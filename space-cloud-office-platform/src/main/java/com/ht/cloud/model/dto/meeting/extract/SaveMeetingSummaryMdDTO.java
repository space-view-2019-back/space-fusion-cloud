package com.ht.cloud.model.dto.meeting.extract;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;


@Data
@NoArgsConstructor
public class SaveMeetingSummaryMdDTO {

    /**
     * 语音记录ID
     */
    @NotNull
    private Long audioId;

    /**
     * 会议纪要MD
     */
    @NotBlank
    private String meetingSummaryMd;
}
