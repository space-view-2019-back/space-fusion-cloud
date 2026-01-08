package com.sf.core.model.bo.websocket;

import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.StrUtil;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.HashSet;
import java.util.Set;


@Data
@NoArgsConstructor
public class SendWebSocketMessage {


    /**
     * 用户ID集合，如果为空，推送当前类型下所有已经连接的客户端
     */
    private Set<String> userIds = new HashSet<>();

    /**
     * 内容
     */
    private String content;

    /**
     * 详见 WebSocketMsgTypeEnum
     */
    @NotNull
    private WebSocketMsgTypeEnum type;

    /**
     * @param pushType  推送类型
     * @param userIds iD集合
     * @param content   消息内容
     */
    public SendWebSocketMessage(WebSocketMsgTypeEnum pushType, Set<String> userIds, String content) {
        super();
        this.content = content;
        this.userIds = userIds;
        this.type = pushType;
    }


    public SendWebSocketMessage(WebSocketMsgTypeEnum type, String content) {
      this(type, null, content);
    }

    public SendWebSocketMessage( WebSocketMsgTypeEnum type,Set<String> userIds) {
       this(type, userIds, StrUtil.EMPTY);
    }

    public static SendWebSocketMessage makeVo(WebSocketMsgTypeEnum pushType, Set<String> userIds, String content) {
        return new SendWebSocketMessage(pushType, userIds, content);
    }

    public static SendWebSocketMessage makeVo(WebSocketMsgTypeEnum pushType,String content) {
        return new SendWebSocketMessage(pushType, content);
    }

    public static SendWebSocketMessage makeVo(WebSocketMsgTypeEnum pushType, Set<String> userIds) {
        return new SendWebSocketMessage(pushType, userIds);
    }

    public String sendJson() {
        return JacksonUtil.toJsonString(new SendWebSocketMessage(type, content));
    }

}
