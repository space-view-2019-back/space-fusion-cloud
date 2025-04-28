package com.ht.cloud.model.dto.ding;

import cn.hutool.core.util.IdUtil;
import com.sf.core.utils.JacksonUtil;
import lombok.Data;
import lombok.NoArgsConstructor;


@Data
@NoArgsConstructor
public class DingRobotMessageDTO {

    /**
     * 消息ID
     */
    private String msgId;
    /**
     * 标题
     */
    private String title;

    /**
     * 内容
     */
    private String content;

    public String toJson() {
        return JacksonUtil.toJsonString(this);
    }

    public DingRobotMessageDTO(String title, String content) {
        this.title = title;
        this.content = content;
        this.msgId = IdUtil.getSnowflakeNextIdStr();
    }
}
