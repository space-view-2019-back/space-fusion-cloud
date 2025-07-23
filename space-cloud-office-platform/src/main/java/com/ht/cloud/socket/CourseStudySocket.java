package com.ht.cloud.socket;

import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.ht.cloud.model.entity.RUserCourse;
import com.ht.cloud.model.entity.RUserCourseContent;
import com.ht.cloud.model.socket.CourseStudySocketHandleDTO;
import com.ht.cloud.model.socket.CourseStudySocketSubscribeDTO;
import com.ht.cloud.model.socket.SocketDataFormat;
import com.ht.cloud.service.IRUserCourseContentService;
import com.ht.cloud.service.IRUserCourseService;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.utils.CommonUtil;
import com.sf.core.utils.EntityValidateUtil;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.SpringUtil;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import jakarta.websocket.*;
import jakarta.websocket.server.PathParam;
import jakarta.websocket.server.ServerEndpoint;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;


@ServerEndpoint("/socket/course-study")
@Component
@Slf4j
public class CourseStudySocket {
    public static final Map<String, CourseStudySocketHandleDTO> USER_SOCKET_DTO_MAP = new ConcurrentHashMap<>();

    @OnOpen
    public void onOpen(Session session) {
        try {
            CourseStudySocketSubscribeDTO subscribeDTO = subscribeInfo(session);
            if (subscribeDTO == null) {
                log.error("订阅信息解析失败，关闭连接: {}", session.getId());
                session.close();
                return;
            }
            
            String subKey = subscribeDTO.subscribeKey();
            log.info("WebSocket连接建立 - 用户: {}, 课程: {}, Session: {}", 
                    subscribeDTO.getLoginId(), subscribeDTO.getDataId(), session.getId());
            
            // 使用同步块确保线程安全
            synchronized (USER_SOCKET_DTO_MAP) {
                CourseStudySocketHandleDTO cacheHandleDTO = USER_SOCKET_DTO_MAP.get(subKey);
                if (ObjectUtil.isNotNull(cacheHandleDTO)) {
                    // 已经存在唯一订阅，页面多开的情况
                    log.info("检测到页面多开，KEY: {}, 旧Session: {}, 新Session: {}", 
                            subKey, cacheHandleDTO.getSession().getId(), session.getId());
                    
                    // 重置会话，关闭旧连接
                    cacheHandleDTO.resetSession(session);
                } else {
                    // 创建新的连接
                    RUserCourseContent userCourseContent = SpringUtil.getBean(IRUserCourseContentService.class)
                            .getAssignCourseContent(subscribeDTO);
                    if (userCourseContent == null) {
                        log.error("未找到用户课程内容，关闭连接: {}", subKey);
                        sendMessage(session, "未找到课程内容信息");
                        session.close();
                        return;
                    }
                    
                    USER_SOCKET_DTO_MAP.put(subKey, CourseStudySocketHandleDTO.make(subscribeDTO, session, userCourseContent));
                    log.info("成功创建WebSocket连接: {}", subKey);
                }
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
            CourseStudySocketSubscribeDTO subscribeDTO = subscribeInfo(session);
            if (subscribeDTO == null) {
                log.error("消息处理时订阅信息解析失败: {}", session.getId());
                return;
            }
            
            String subKey = subscribeDTO.subscribeKey();
            CourseStudySocketHandleDTO handleDTO = USER_SOCKET_DTO_MAP.get(subKey);
            
            if (handleDTO == null) {
                log.error("未找到对应的连接处理对象: {}", subKey);
                sendMessage(session, "连接已失效，请重新连接");
                return;
            }
            
            // 验证session是否匹配
            if (!handleDTO.getSession().getId().equals(session.getId())) {
                log.warn("Session不匹配，可能是旧连接: {}", subKey);
                return;
            }
            
            handleDTO.write(message);
        } catch (Exception e) {
            log.error("处理WebSocket消息失败: {}", session.getId(), e);
            sendMessage(session, "消息处理失败: " + e.getMessage());
        }
    }

    private CourseStudySocketSubscribeDTO subscribeInfo(Session session) {
        try {
            Map<String, String> paramsMap = CommonUtil.httpParamsToMap(session.getQueryString());
            if (paramsMap == null || paramsMap.isEmpty()) {
                log.error("WebSocket连接参数为空: {}", session.getId());
                return null;
            }
            
            CourseStudySocketSubscribeDTO subscribeInfo = JacksonUtil.parseObject(
                    JacksonUtil.toJsonString(paramsMap), CourseStudySocketSubscribeDTO.class);
            
            if (subscribeInfo == null) {
                log.error("订阅信息解析失败: {}", session.getId());
                return null;
            }
            
            // 参数校验
            try {
                EntityValidateUtil.valid(subscribeInfo);
            } catch (Exception e) {
                log.error("订阅信息参数校验失败: {}", e.getMessage());
                sendMessage(session, "参数校验失败: " + e.getMessage());
                return null;
            }
            
            // 解析登录ID
            try {
                String loginIdStr = SpaceFusionStpUtil.getLoginId(subscribeInfo.getAuth());
                if (StrUtil.isBlank(loginIdStr)) {
                    log.error("授权token解析失败，loginId为空: {}", session.getId());
                    sendMessage(session, "授权验证失败");
                    return null;
                }
                subscribeInfo.setLoginId(Long.parseLong(loginIdStr));
            } catch (Exception e) {
                log.error("socket 授权解析异常: {}", session.getId(), e);
                sendMessage(session, "socket 授权解析异常");
                return null;
            }
            
            return subscribeInfo;
        } catch (Exception e) {
            log.error("订阅信息处理异常: {}", session.getId(), e);
            return null;
        }
    }

    @OnClose
    public void onClose(Session session) {
        try {
            CourseStudySocketSubscribeDTO subscribeDTO = subscribeInfo(session);
            if (subscribeDTO == null) {
                log.warn("关闭连接时无法解析订阅信息: {}", session.getId());
                return;
            }
            
            String subKey = subscribeDTO.subscribeKey();
            
            // 检查是否是主动关闭（通过close参数标识）
            boolean isActiveClose = session.getRequestParameterMap().containsKey("close");
            
            if (!isActiveClose) {
                // 被动关闭，清理资源
                synchronized (USER_SOCKET_DTO_MAP) {
                    CourseStudySocketHandleDTO handleDTO = USER_SOCKET_DTO_MAP.get(subKey);
                    if (handleDTO != null && handleDTO.getSession().getId().equals(session.getId())) {
                        USER_SOCKET_DTO_MAP.remove(subKey);
                        log.info("WebSocket连接关闭，清理资源: {} - {}", subKey, session.getId());
                    }
                }
            } else {
                log.info("WebSocket连接主动关闭: {} - {}", subKey, session.getId());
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

    public void sendMessage(Session session, String message) {
        try {
            if (session.isOpen()) {
                session.getBasicRemote().sendText(message);
            } else {
                log.warn("尝试向已关闭的session发送消息: {}", session.getId());
            }
        } catch (IOException e) {
            log.error("发送消息给 session {} 失败: ", session.getId(), e);
        }
    }
}
