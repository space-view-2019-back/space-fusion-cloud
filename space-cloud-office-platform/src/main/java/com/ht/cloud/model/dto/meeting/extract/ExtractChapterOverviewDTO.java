package com.ht.cloud.model.dto.meeting.extract;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;


@Data
@NoArgsConstructor
@AllArgsConstructor
public class ExtractChapterOverviewDTO extends ExtractTimeFormatDTO {
    /**
     * 章节的起始时间，格式为 `HH:MM:SS`
     */
    @JsonProperty(value = "TIME")
    private String time;

    /**
     * 章节的主题/标题。
     */
    @JsonProperty(value = "TOPIC")
    private String topic;

    /**
     * 章节的核心内容摘要。
     */
    @JsonProperty(value = "CONTENT")
    private String content;

    public void setTime(String time) {
        if (getTimeIdx() < 0) {
            this.time  =  initTimeIex(time);
        }else {
            this.time = time;
        }
    }

}
