package com.ht.cloud.model.dto.meeting.extract;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;


@Data
@NoArgsConstructor
@AllArgsConstructor
public class ExtractImportantInsightsDTO extends ExtractTimeFormatDTO{
    /**
     * 时间，格式为 `HH:MM:SS`
     */
    @JsonProperty(value = "TIME")
    private String time;

    /**
     * 用户。
     */
    @JsonProperty(value = "USER")
    private String user;

    /**
     * 问题。
     */
    @JsonProperty(value = "PROBLEM")
    private String problem;

    /**
     * 问题回复。
     */
    @JsonProperty(value = "PROBLEM_REPLY")
    private String problemReply;

    public void setTime(String time) {
        if (getTimeIdx() < 0) {
            this.time  =  initTimeIex(time);
        }else {
            this.time = time;
        }
    }
}
