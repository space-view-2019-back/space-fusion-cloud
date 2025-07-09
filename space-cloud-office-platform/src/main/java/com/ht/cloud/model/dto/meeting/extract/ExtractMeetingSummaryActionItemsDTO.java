package com.ht.cloud.model.dto.meeting.extract;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;


@Data
@NoArgsConstructor
@AllArgsConstructor
public class ExtractMeetingSummaryActionItemsDTO extends ExtractTimeFormatDTO{
    /**
     * 会议议题
     */
    @JsonProperty(value = "ITEM")
    private String item;

    /**
     * 会议内容
     */
    @JsonProperty(value = "FORM")
    private String form;

    /**
     * 待办事项
     */
    @JsonProperty(value = "RESPONSIBLE_DEPARTMENT")
    private String responsible_department;

    /**
     * 待办事项
     */
    @JsonProperty(value = "DEADLINE")
    private String deadline;

}
