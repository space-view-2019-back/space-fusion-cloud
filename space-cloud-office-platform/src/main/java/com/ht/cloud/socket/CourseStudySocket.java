package com.ht.cloud.socket;

import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.ht.cloud.model.entity.RUserCourse;
import com.ht.cloud.model.entity.RUserCourseContent;
import com.ht.cloud.model.socket.CourseStudySocketHandleDTO;
import com.ht.cloud.model.socket.CourseStudySocketSubscribeDTO;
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
    public static Map<String, CourseStudySocketHandleDTO> USER_SOCKET_DTO_MAP = new ConcurrentHashMap<>();

    @OnOpen
    public void onOpen(Session session) {
        CourseStudySocketSubscribeDTO subscribeDTO = subscribeInfo(session);
        String subKey = subscribeDTO.subscribeKey();
        CourseStudySocketHandleDTO cacheHandleDTO =   USER_SOCKET_DTO_MAP.get(subKey);
        if (ObjectUtil.isNotNull(cacheHandleDTO)) {
            //已经存在唯一订阅，页面多开的情况
            cacheHandleDTO.resetSession(session);
        }else {
            RUserCourseContent userCourseContent = SpringUtil.getBean(IRUserCourseContentService.class).getAssignCourseContent(subscribeDTO);
            USER_SOCKET_DTO_MAP.put(subKey, CourseStudySocketHandleDTO.make(subscribeDTO,session,userCourseContent));
        }
    }

    @OnMessage
    public void onMessage(Session session, String message) throws IOException {
        //更新学习进度
        USER_SOCKET_DTO_MAP.get(subscribeInfo(session).subscribeKey()).write(message);
    }

    private CourseStudySocketSubscribeDTO subscribeInfo(Session session) {
        Map<String, String> parasmMap = CommonUtil.httpParamsToMap(session.getQueryString());
        CourseStudySocketSubscribeDTO subscribeInfo = JacksonUtil.parseObject(JacksonUtil.toJsonString(parasmMap), CourseStudySocketSubscribeDTO.class);
        try {
            EntityValidateUtil.valid(subscribeInfo);
        } catch (Exception e) {
            sendMessage(session,e.getMessage());
        }
        try {
            subscribeInfo.setLoginId(Long.parseLong(SpaceFusionStpUtil.getLoginId(subscribeInfo.getAuth())));
        } catch (Exception e) {
            throw  new InvalidParamException("socket 授权解析异常");
        }
        return subscribeInfo;
    }


    private Long getUserId(Session session) {
        return subscribeInfo(session).getDataId();
    }


    @OnClose
    public void onClose(Session session) {
    }

    public void sendMessage(Session session, String message) {
        try {
            session.getBasicRemote().sendText(message);
        } catch (IOException e) {
            log.error("发送消息给 session {} 失败: ", session.getId(),e);
        }
    }

}
