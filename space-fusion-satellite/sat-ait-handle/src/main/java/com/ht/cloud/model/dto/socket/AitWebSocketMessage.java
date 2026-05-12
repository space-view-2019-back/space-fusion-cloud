package com.ht.cloud.model.dto.socket;

import com.ht.cloud.constant.SatSystemGlobalConstant;
import com.ht.cloud.model.enums.AitWebSocketTypeEnum;
import com.ht.cloud.model.enums.WebSocketPushTypeEnum;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.StrUtil;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;


@Data
@NoArgsConstructor
public class AitWebSocketMessage implements Serializable {

    /**
     *
     */
    private static final long serialVersionUID = 1L;

    /**
     * 用户ID，Param ID集合，如果为空，推送当前类型下所有已经连接的客户端
     */
    private Set<String> targetSet = new HashSet<>();

    /**
     * 内容
     */
    private String content;

    /**
     * 详见 WebSocketPushTypeEnum
     */
    private AitWebSocketTypeEnum type;

    /**
     * @param pushType 推送类型
     * @param target   推送目标，如果是空，推送所有，如果是iD集合，用逗号(,)隔开
     * @param content  消息内容
     */
    public AitWebSocketMessage(AitWebSocketTypeEnum pushType, String target, Object content) {
        this(pushType,target);
        this.content = JacksonUtil.toJsonString(content);
    }

    /**
     * @param pushType 推送类型
     * @param target   推送目标，如果是空，推送所有，如果是iD集合，用逗号(,)隔开
     */
    public AitWebSocketMessage(AitWebSocketTypeEnum pushType, String target) {
        super();
        this.type = pushType;
        if (StrUtil.isNotBlank(target)) {
            this.targetSet.addAll(Arrays.asList(target.split(SatSystemGlobalConstant.COMMA)));
        }
    }

    public static AitWebSocketMessage makeJson(AitWebSocketTypeEnum pushType, String target, String content){
        AitWebSocketMessage aitWebSocketMessage = new AitWebSocketMessage(pushType, target);
        aitWebSocketMessage.setContent(content);
        return aitWebSocketMessage;
    }


}
