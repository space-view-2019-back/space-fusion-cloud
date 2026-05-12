package com.ht.cloud.model.bo;

import com.ht.cloud.model.enums.AitWebSocketTypeEnum;
import com.ht.cloud.model.enums.WebSocketPushTypeEnum;
import io.netty.channel.Channel;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.HashSet;
import java.util.Set;

@Data
@NoArgsConstructor
public class WebSocketClientInfo {

    /**
     * 客户端ID
     */
    private String clientId;

    /**
     * 订阅参数Set
     */
    private Set<String> paramsSet = new HashSet<>();

    /**
     * 推送类型
     */
    private AitWebSocketTypeEnum type;

    private Channel channel;


    public WebSocketClientInfo(Channel channel) {
        super();
        this.channel = channel;
        this.clientId = channel.id().asLongText();
    }

    public void resetChannel(Channel channel) {
        this.channel = channel;
        this.clientId = channel.id().asLongText();
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj)
            return true;
        if (obj == null)
            return false;
        if (getClass() != obj.getClass())
            return false;
        WebSocketClientInfo other = (WebSocketClientInfo) obj;
        if (clientId == null) {
            if (other.clientId != null)
                return false;
        } else if (!clientId.equals(other.clientId))
            return false;
        return true;
    }

    @Override
    public int hashCode() {
        final int prime = 31;
        int result = 1;
        result = prime * result + ((clientId == null) ? 0 : clientId.hashCode());
        return result;
    }

}
