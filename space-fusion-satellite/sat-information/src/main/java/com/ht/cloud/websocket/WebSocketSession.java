package com.ht.cloud.websocket;

import com.ht.cloud.model.bo.WebSocketMessage;
import com.ht.cloud.model.enums.WebSocketPushTypeEnum;
import com.ht.cloud.model.vo.WebSocketClientInfo;
import com.ht.cloud.model.vo.param.PushPackageDataVo;
import com.ht.cloud.model.vo.param.PushParamDataVo;
import com.sf.core.utils.JacksonUtil;
import io.netty.channel.Channel;
import io.netty.handler.codec.http.websocketx.TextWebSocketFrame;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ObjectUtils;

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
     */
    private static ConcurrentHashMap<WebSocketPushTypeEnum, CopyOnWriteArraySet<WebSocketClientInfo>> webSocketMap = new ConcurrentHashMap<>();

    static {
        // 初始化Map
        for (WebSocketPushTypeEnum enums : WebSocketPushTypeEnum.values()) {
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
    public static void sendMessage(WebSocketMessage socketMessage) {
        // 包和回放包需要特殊处理，添加额外推送
        if (isPackageMessage(socketMessage.getType())) {
            handlePackageMessage(socketMessage);
        }
        if(isAlgorithmMessage(socketMessage.getType())){
            handleAlgorithmMessage(socketMessage);
        }
        // 向客户端发送普通消息
        sendToClients(Boolean.FALSE, socketMessage.getType(), socketMessage.getTargetSet(), socketMessage.getContent());
    }

    /**
     * 是否需要进行从包提取进行推送
     *
     * @param pushType pushType
     */
    public static boolean isPackageMessage(WebSocketPushTypeEnum pushType) {
        return pushType.equals(WebSocketPushTypeEnum.PACKAGE);
    }


    private static boolean isAlgorithmMessage(WebSocketPushTypeEnum pushType) {
        return pushType.equals(WebSocketPushTypeEnum.ALGORITHM);
    }

    /**
     * 处理特殊消息（包和回放包）
     *
     * @param socketMessage WebSocket消息
     */
    private static void handlePackageMessage(WebSocketMessage socketMessage) {
        PushPackageDataVo packageData = JacksonUtil.parseObject(socketMessage.getContent(), PushPackageDataVo.class);
        packageData.getParamDataList().forEach(paramData -> {
            paramData.setInsertTime(packageData.getInsertTime());
            paramData.setSatelliteTime(packageData.getSatelliteTime());
            paramData.setPackageId(packageData.getPackageId());
            String pushKey = createPushKey(socketMessage, packageData, paramData);
            sendToClients(Boolean.TRUE, WebSocketPushTypeEnum.PARAM, Set.of(pushKey), paramData);
        });
    }


    private static void handleAlgorithmMessage(WebSocketMessage socketMessage) {
        PushPackageDataVo packageData = JacksonUtil.parseObject(socketMessage.getContent(), PushPackageDataVo.class);
        packageData.getParamDataList().forEach(paramData -> {
            paramData.setInsertTime(packageData.getInsertTime());
            paramData.setSatelliteTime(packageData.getSatelliteTime());
            paramData.setPackageId(packageData.getPackageId());
            String pushKey = paramData.getParamId().toString();
            sendToClients(Boolean.TRUE, WebSocketPushTypeEnum.ALGORITHM, Set.of(pushKey), paramData);
        });
    }

    /**
     * 创建推送键
     *
     * @param socketMessage WebSocket消息
     * @param paramData     参数数据
     * @return 推送键
     */
    private static String createPushKey(WebSocketMessage socketMessage, PushPackageDataVo packageData, PushParamDataVo paramData) {
        return socketMessage.getType() == WebSocketPushTypeEnum.PACKAGE ?
                paramData.getParamId().toString() :
                packageData.getPlaybackKey() + "_" + paramData.getParamId();
    }

    /**
     * 向客户端发送消息
     *
     * @param isSpecialMessage 特殊处理
     * @param pushType         消息类型
     * @param targetSet        目标客户端集合
     * @param content          消息内容
     */
    private static void sendToClients(boolean isSpecialMessage, WebSocketPushTypeEnum pushType, Set<String> targetSet, Object content) {
        for (WebSocketClientInfo infoWebSocket : webSocketMap.get(pushType)) {
            if (!infoWebSocket.getChannel().isActive()) {
                continue;  // 跳过非活动连接
            }
            Set<String> paramSet = infoWebSocket.getParamsSet();
            // 向所有客户端发送信息或向订阅相关参数的客户端发送信息
            if (ObjectUtils.isEmpty(targetSet) || hasRetain(paramSet, targetSet)) {
                sendMessage(infoWebSocket.getChannel(), isSpecialMessage ? JacksonUtil.toJsonString(content) : content.toString());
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

    /**
     * 获取 WebSocketMap，用于查看当前客户端会话信息。
     *
     * @return WebSocketMap
     */
    public static ConcurrentHashMap<WebSocketPushTypeEnum, CopyOnWriteArraySet<WebSocketClientInfo>> getWebSocketMap() {
        return webSocketMap;
    }
}
