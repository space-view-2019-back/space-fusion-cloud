package com.ht.cloud.model.socket;

import cn.hutool.core.util.ObjectUtil;
import jakarta.websocket.CloseReason;
import jakarta.websocket.Session;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;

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
    private   Session session;


    public void write(String message) {

    }

    public void resetSession(Session session) {
        if(ObjectUtil.isNotNull(this.session)){
            String message = "页面多开，强制下线";
            try {
                //发送关闭信息
                this.session.getBasicRemote().sendText(message);
                // 关闭 WebSocket 连接
                this.session.close();
                log.info("[{}]===>>>>>  {}",message,subscribeDTO.subscribeKey());
            } catch (IOException e) {
                log.info("关闭异常： [{}]===>>>>>  {}",message,subscribeDTO.subscribeKey());
            }
        }
        this.session = session;
    }
}
