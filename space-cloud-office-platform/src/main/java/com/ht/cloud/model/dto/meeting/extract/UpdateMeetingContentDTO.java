package com.ht.cloud.model.dto.meeting.extract;

import com.ht.cloud.enums.MeetingDataUpdateTypeEnum;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;


@Data
@NoArgsConstructor
public class UpdateMeetingContentDTO {


    /**
     * 语音记录ID
     */
    @NotNull
    private Long audioId;

    /**
     * 源内容
     */
    private String srcData;

    /**
     * 目标内容
     */
    @NotBlank
    private String tarData;

    /**
     * ID
     */
    private Long id;

    /**
     * 类型
     */
    private MeetingDataUpdateTypeEnum type;

}
