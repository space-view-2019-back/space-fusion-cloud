package com.sf.basic.socket;

import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.sf.basic.utils.ServiceUtil;
import com.sf.core.constant.SfRocketMQGlobalConstant;
import com.sf.core.model.bo.ding.DingCardNotifyBO;
import com.sf.core.model.bo.websocket.SendWebSocketMessage;
import com.sf.core.socket.SocketDataFormat;
import com.sf.core.utils.CommonUtil;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import jakarta.websocket.*;
import jakarta.websocket.server.ServerEndpoint;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;


@ServerEndpoint("/socket/global")
@Component
@Slf4j
public class GlobalWebSocket {

    public static final Map<String, Session> USER_SOCKET_SESSION_MAP = new ConcurrentHashMap<>();

    @OnOpen
    public void onOpen(Session session) {
        try {
            String loginId = subscribeInfo(session);
            if (loginId == null) {
                log.error("订阅信息解析失败，关闭连接: {}", session.getId());
                session.close();
                return;
            }

            // 使用同步块确保线程安全
            synchronized (USER_SOCKET_SESSION_MAP) {
                USER_SOCKET_SESSION_MAP.put(loginId, session);
                log.info("成功创建WebSocket连接: {}", loginId);
            }
        } catch (Exception e) {
            log.error("WebSocket连接建立失败: {}", session.getId(), e);
            try {
                sendMessage(session, SocketDataFormat.makeErrorData("连接建立失败: " + e.getMessage()));
                session.close();
            } catch (IOException ex) {
                log.error("关闭异常连接失败: {}", session.getId(), ex);
            }
        }
    }

    @OnMessage
    public void onMessage(Session session, String message) throws IOException {
        try {
            String loginId = subscribeInfo(session);
            log.info("{} 接收消息 {}", loginId, message);
        } catch (Exception e) {
            log.error("处理WebSocket消息失败: {}", session.getId(), e);
        }
    }


    @OnClose
    public void onClose(Session session) {
        try {
            String loginId = subscribeInfo(session);
            if(StrUtil.isNotBlank(loginId)){
                log.info("{} 断开链接", loginId);
                USER_SOCKET_SESSION_MAP.remove(loginId);
            }
        } catch (Exception e) {
            log.error("WebSocket连接关闭处理异常: {}", session.getId(), e);
        }
    }

    @OnError
    public void onError(Session session, Throwable error) {
        log.error("WebSocket连接发生错误: {}", session.getId(), error);
        try {
            sendMessage(session, "连接发生错误: " + error.getMessage());
        } catch (Exception e) {
            log.error("发送错误消息失败: {}", session.getId(), e);
        }
    }

    private String subscribeInfo(Session session) {
        try {
            Map<String, String> paramsMap = CommonUtil.httpParamsToMap(session.getQueryString());
            if (paramsMap == null || paramsMap.isEmpty()) {
                log.error("WebSocket连接参数为空: {}", session.getId());
                return null;
            }
            // 解析登录ID
            try {
                String loginIdStr = SpaceFusionStpUtil.getLoginId(paramsMap.get("auth"));
                if (StrUtil.isBlank(loginIdStr)) {
                    log.error("授权token解析失败，loginId为空: {}", session.getId());
                    sendMessage(session, "授权验证失败");
                    return null;
                }
                return loginIdStr;
            } catch (Exception e) {
                log.error("socket 授权解析异常: {}", session.getId(), e);
                session.close();
                return null;
            }
        } catch (Exception e) {
            log.error("订阅信息处理异常: {}", session.getId(), e);
            return null;
        }
    }


    public static void sendMessage(Session session, String message) {
        try {
            if (ObjectUtil.isNull(session) ) {
              log.error("当前用户未链接 {}",message);
              return;
            }
            if (session.isOpen()) {
                session.getBasicRemote().sendText(message);
            } else {
                log.warn("尝试向已关闭的session发送消息: {}", session.getId());
            }
        } catch (IOException e) {
            log.error("发送消息给 session {} 失败: ", session.getId(), e);
        }
    }

    public static void sendMessage(SendWebSocketMessage sendWebSocketMessage ) {
        String message =  sendWebSocketMessage.sendJson();
        sendWebSocketMessage.getUserIds().forEach(userId -> {
            sendMessage(USER_SOCKET_SESSION_MAP.get(userId), message);
        });
    }

    public static void sendMessage(Set<String> userIds, String message) {
        userIds.forEach(userId -> {
            sendMessage(USER_SOCKET_SESSION_MAP.get(userId), message);
        });
    }
}
