package com.ht.cloud.model.socket;

import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.enums.UserCourseStatusEnum;
import com.ht.cloud.model.entity.RUserCourseContent;
import com.ht.cloud.service.IRUserCourseContentService;
import com.sf.core.model.enums.SocketFormatEnums;
import com.sf.core.socket.SocketDataFormat;
import com.sf.core.utils.EntityValidateUtil;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.SpringUtil;
import jakarta.websocket.Session;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.util.List;

@Slf4j
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CourseStudySocketHandleDTO {
    /**
     * 订阅消息
     */

    private CourseStudySocketSubscribeDTO subscribeDTO;

    /**
     * 会话
     */
    private Session session;

    /**
     * 用户课程信息
     */
    private RUserCourseContent userCourseContent;

    public static CourseStudySocketHandleDTO make(CourseStudySocketSubscribeDTO subscribeDTO, Session session, RUserCourseContent userCourse) {
        log.info("创建session 信息{}", session.getId());
        return new CourseStudySocketHandleDTO(subscribeDTO, session, userCourse);
    }

    public void write(String message) {
        try {
            log.debug("收到WebSocket消息: {}", message);
            SocketDataFormat dataFormat = JacksonUtil.parseObject(message, SocketDataFormat.class);
            EntityValidateUtil.valid(dataFormat);
            
            if (SocketFormatEnums.HEART.equals(dataFormat.getType())) {
                log.debug("收到心跳消息，忽略处理");
                return;
            }
            
            int progress = Integer.parseInt(dataFormat.getData());
            int subSec = progress - userCourseContent.getLastPositionSeconds();
            
            if (subSec > 1) {
//                log.warn("异常传值: {}, 进度差值: {}, 用户: {}, 课程: {}",
//                        message, subSec, subscribeDTO.getLoginId(), subscribeDTO.getDataId());
//                sendErrorText(session, String.format("异常传值 %s，进度差值%s", message, subSec));
            } else if (subSec == 1 && progress <= userCourseContent.getCourseContent().getDurationSeconds()) {
                // 正常进度更新
                userCourseContent.addStudySec();
                SpringUtil.getBean(IRUserCourseContentService.class).lambdaUpdate()
                        .eq(RUserCourseContent::getId, userCourseContent.getId())
                        .set(RUserCourseContent::getLastPositionSeconds, userCourseContent.getLastPositionSeconds())
                        .set(RUserCourseContent::getAccumulatedSeconds, userCourseContent.getAccumulatedSeconds())
                        .set(ObjectUtil.isNotNull(userCourseContent.getUpdatedAt()), RUserCourseContent::getUpdatedAt, userCourseContent.getUpdatedAt())
                        .set(RUserCourseContent::getStatus, userCourseContent.getStatus())
                        .update();
                
                sendText(session, SocketDataFormat.makeJsonData(userCourseContent.getLastPositionSeconds()));
                
                if (UserCourseStatusEnum.END.equals(userCourseContent.getStatus())) {
                    log.info("[{}] 课程已结束，判断数据来源做下一步处理", userCourseContent.getCourseContent().getSubTitle());
                    SpringUtil.getBean(IRUserCourseContentService.class).handleRootStatus(userCourseContent);
                    sendText(session, SocketDataFormat.makeEndData());
                }
            } else {
                // 累积学习时间更新
                userCourseContent.addAccStudySec();
                SpringUtil.getBean(IRUserCourseContentService.class).lambdaUpdate()
                        .eq(RUserCourseContent::getId, userCourseContent.getId())
                        .set(RUserCourseContent::getAccumulatedSeconds, userCourseContent.getAccumulatedSeconds())
                        .update();
                sendText(session, SocketDataFormat.makeJsonData(progress));
            }
        } catch (Exception e) {
            log.error("数据写入异常: [{}]===>>>>>  {}, 消息内容: {}", 
                    subscribeDTO.subscribeKey(), e.getMessage(), message, e);
            sendErrorText(session, "数据不合法标准： " + message);
        }
    }

    public void resetSession(Session session) {
        Session oldSession = this.session;
        if(ObjectUtil.isNotNull(oldSession)) {
            String message = String.format("页面多开，强制下线， 新【%s】## 旧【%s】", session.getId(), oldSession.getId());
            try {
                // 发送关闭信息
                sendText(oldSession, SocketDataFormat.makeCloseData(message));
                
                // 标记为主动关闭
                oldSession.getRequestParameterMap().put("close", List.of("1"));
                
                // 关闭 WebSocket 连接
                if (oldSession.isOpen()) {
                    oldSession.close();
                }
                
                log.info("[{}]===>>>>>  {}", message, subscribeDTO.subscribeKey());
            } catch (Exception e) {
                log.error("关闭旧连接异常： [{}]===>>>>>  {}", message, subscribeDTO.subscribeKey(), e);
            }
        }
        
        // 更新为新的session
        this.session = session;
        log.info("Session已重置: {} -> {}", 
                oldSession != null ? oldSession.getId() : "null", 
                session.getId());
    }

    public static void sendText(Session session, String message) {
        try {
            if (session != null && session.isOpen()) {
                session.getBasicRemote().sendText(message);
                log.debug("消息发送成功: Session={}, Message={}", session.getId(), message);
            } else {
                log.warn("尝试向无效的session发送消息: Session={}, Message={}", 
                        session != null ? session.getId() : "null", message);
            }
        } catch (IOException e) {
            log.error("消息发送异常: Session={}, Message={}", session.getId(), message, e);
        } catch (Exception e) {
            log.error("发送消息时发生未知异常: Session={}, Message={}", 
                    session != null ? session.getId() : "null", message, e);
        }
    }

    public static void sendErrorText(Session session, String message) {
        log.error("发送错误消息: Session={}, Error={}", 
                session != null ? session.getId() : "null", message);
        sendText(session, SocketDataFormat.makeErrorData(message));
    }

}
