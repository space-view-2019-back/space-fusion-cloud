package com.ht.cloud.model.dto.meeting.extract;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;


@Data
@NoArgsConstructor
@AllArgsConstructor
public class ExtractMeetingSummaryDTO extends ExtractTimeFormatDTO{

    /**
     * 会议议题
     */
    @JsonProperty(value = "AGENDA")
    private List<String> agenda;

    /**
     * 会议内容
     */
    @JsonProperty(value = "CONTENT")
    private List<String> content;

    /**
     * 待办事项
     */
    @JsonProperty(value = "ACTION_ITEMS")
    private List<ExtractMeetingSummaryActionItemsDTO> actionItems;

}
