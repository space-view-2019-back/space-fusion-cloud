package com.ht.cloud.model.dto.meeting.extract;

import lombok.Data;
import lombok.NoArgsConstructor;


@Data
@NoArgsConstructor
public class UpdateMeetingSubjectDTO {

    /**
     * 音频Id
     */
    private Long audioId;


    /**
     * 源内容
     */
    private String subject;

}
