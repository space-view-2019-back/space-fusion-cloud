package com.ht.cloud.model.dto.meeting.stream;

import com.sf.core.utils.JacksonUtil;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;


@Data
@NoArgsConstructor
@AllArgsConstructor
public class AudioStreamNotifyDTO {

    /**
     * 用户Id
     */
    private String id;

    /**
     * 时间
     */
    private String time;

    /**
     * 解析后的文本
     */
    private String text;


    public String toJson() {
        return JacksonUtil.toJsonString(this);
    }

}
