package com.ht.cloud.model.dto.meeting.extract;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;


@Data
@NoArgsConstructor
@AllArgsConstructor
public class ExtractDiscussionPointDTO {
    /**
     * 表示发言人的标识。
     */
    @JsonProperty(value = "USER")
    private String user;

    /**
     * 表示对该发言人所发表内容的总结。
     */
    @JsonProperty(value = "CONTENT")
    private String content;


}
