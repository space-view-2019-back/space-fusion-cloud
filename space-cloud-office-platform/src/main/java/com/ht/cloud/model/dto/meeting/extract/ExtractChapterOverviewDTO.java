package com.ht.cloud.model.dto.meeting.extract;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;


@Data
@NoArgsConstructor
@AllArgsConstructor
public class ExtractChapterOverviewDTO {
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

}
