package com.ht.cloud.model.dto.meeting.extract;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;


@Data
@NoArgsConstructor
@AllArgsConstructor
public class ExtractActionItemDTO extends ExtractTimeFormatDTO{
    /**
     * 时间，格式为 `HH:MM:SS`
     */
    @JsonProperty(value = "TIME")
    private String time;

    /**
     * 待办事项内容。
     */
    @JsonProperty(value = "ITEM")
    private String item;

    public void setTime(String time) {
        if (getTimeIdx() < 0) {
            this.time  =  initTimeIex(time);
        }else {
            this.time = time;
        }
    }
}

