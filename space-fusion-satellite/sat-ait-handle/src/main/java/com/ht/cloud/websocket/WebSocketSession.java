package com.ht.cloud.websocket;

import cn.hutool.core.collection.CollectionUtil;
import com.ht.cloud.model.bo.WebSocketClientInfo;
import com.ht.cloud.model.bo.WebSocketMessage;
import com.ht.cloud.model.dto.socket.AitWebSocketMessage;
import com.ht.cloud.model.enums.AitWebSocketTypeEnum;
import com.ht.cloud.model.enums.WebSocketPushTypeEnum;
import com.ht.cloud.model.vo.param.PushPackageDataVo;
import com.ht.cloud.model.vo.param.PushParamDataVo;
import com.sf.core.utils.JacksonUtil;
import io.netty.channel.Channel;
import io.netty.handler.codec.http.websocketx.TextWebSocketFrame;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;

import java.util.Iterator;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArraySet;

/**
 * WebSocketSession 类用于管理 WebSocket 客户端会话，包括添加客户端、发送消息等操作。
 */
@Slf4j
public class WebSocketSession {

    /**
     * 用来存放每种消费类型客户端对应的 WebSocketClientInfo 集合的线程安全 Map
     * -- GETTER --
     *  获取 WebSocketMap，用于查看当前客户端会话信息。
     *
     * @return WebSocketMap

     */
    @Getter
    private static ConcurrentHashMap<AitWebSocketTypeEnum, CopyOnWriteArraySet<WebSocketClientInfo>> webSocketMap = new ConcurrentHashMap<>();

    static {
        // 初始化Map
        for (AitWebSocketTypeEnum enums : AitWebSocketTypeEnum.values()) {
            webSocketMap.put(enums, new CopyOnWriteArraySet<>());
        }
    }

    /**
     * 向指定类型的客户端集合中添加一个客户端。
     *
     * @param type   客户端类型
     * @param client 要添加的客户端信息
     */
    public static synchronized void addClient(String type, WebSocketClientInfo client) {
        webSocketMap.get(type).add(client);
    }

    /**
     * 向客户端集合发送消息列表。
     *
     * @param socketMessage 要发送的消息
     */
    public static void sendMessage(AitWebSocketMessage socketMessage) {
        // 包和回放包需要特殊处理，添加额外推送
//        if (isPackageMessage(socketMessage.getType())) {
//            handlePackageMessage(socketMessage);
//        }
        // 向客户端发送普通消息
        sendToClients(socketMessage.getType(), socketMessage.getTargetSet(), socketMessage.getContent());
    }




    /**
     * 向客户端发送消息
     *
     * @param pushType         消息类型
     * @param targetSet        目标客户端集合
     * @param content          消息内容
     */
    private static void sendToClients(AitWebSocketTypeEnum pushType, Set<String> targetSet, Object content) {
        for (WebSocketClientInfo infoWebSocket : webSocketMap.get(pushType)) {
            if (!infoWebSocket.getChannel().isActive()) {
                continue;  // 跳过非活动连接
            }
            Set<String> paramSet = infoWebSocket.getParamsSet();
            // 向所有客户端发送信息或向订阅相关参数的客户端发送信息
            // 向所有客户端发送信息或向订阅相关参数的客户端发送信息
            if (CollectionUtil.isEmpty(targetSet) || hasRetain(paramSet, targetSet)) {
                sendMessage(infoWebSocket.getChannel(), content.toString());
            }
        }
    }


    /**
     * 查询两个集合是否有交集。
     *
     * @param set1 第一个集合
     * @param set2 第二个集合
     * @return 如果两个集合有交集，返回 true；否则返回 false
     */
    private static boolean hasRetain(Set<String> set1, Set<String> set2) {
        // 取长度最小的集合做迭代器
        Iterator<String> iterator = set1.size() > set2.size() ? set2.iterator() : set1.iterator();
        // 取长度最小的集合用来查找
        Set<String> checkSet = set1.size() > set2.size() ? set1 : set2;
        while (iterator.hasNext()) {
            String key = iterator.next();
            if (checkSet.contains(key)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 向指定的 WebSocket 客户端通道发送消息。
     *
     * @param channel  客户端通道
     * @param sendData 要发送的数据
     */
    public static void sendMessage(Channel channel, String sendData) {
        if (null == sendData) {
            channel.writeAndFlush(new TextWebSocketFrame("success"));
        } else {
            channel.writeAndFlush(new TextWebSocketFrame(sendData));
        }
    }

}
