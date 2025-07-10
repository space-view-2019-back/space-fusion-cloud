package com.ht.cloud.model.socket;

import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.enums.UserCourseStatusEnum;
import com.ht.cloud.model.entity.RUserCourseContent;
import com.ht.cloud.service.IRUserCourseContentService;
import com.sf.core.utils.SpringUtil;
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

    /**
     *  用户课程信息
     */
    private RUserCourseContent userCourseContent;

    public static CourseStudySocketHandleDTO make(CourseStudySocketSubscribeDTO subscribeDTO, Session session, RUserCourseContent userCourse) {
        return new CourseStudySocketHandleDTO(subscribeDTO, session, userCourse);
    }

    public void write(String message) {
        try {
          int progress = Integer.parseInt(message),subSec =  progress - userCourseContent.getLastPositionSeconds() ;
          if(subSec > 1){
              log.error("异常传值 {}，进度差值{}",message,subSec);
          } else if(subSec == 1){
              userCourseContent.addStudySec();
              SpringUtil.getBean(IRUserCourseContentService.class).lambdaUpdate()
                      .eq(RUserCourseContent::getId, userCourseContent.getId())
                      .set(RUserCourseContent::getLastPositionSeconds, userCourseContent.getLastPositionSeconds())
                      .set(RUserCourseContent::getAccumulatedSeconds, userCourseContent.getAccumulatedSeconds())
                      .set(ObjectUtil.isNotNull(userCourseContent.getUpdatedAt()),RUserCourseContent::getUpdatedAt, userCourseContent.getUpdatedAt())
                      .set(RUserCourseContent::getStatus, userCourseContent.getStatus())
                      .update();
              if(UserCourseStatusEnum.END.equals(userCourseContent.getStatus())){
                  log.error("[{}] 课程已结束，判断数据来源做下一步处理", userCourseContent.getCourseContent().getSubTitle());
                  SpringUtil.getBean(IRUserCourseContentService.class).handleRootStatus(userCourseContent);
              }
          }else {
              userCourseContent.addAccStudySec();
              SpringUtil.getBean(IRUserCourseContentService.class).lambdaUpdate()
                      .eq(RUserCourseContent::getId, userCourseContent.getId())
                      .set(RUserCourseContent::getAccumulatedSeconds, userCourseContent.getAccumulatedSeconds())
                      .update();
          }
        } catch (Exception e) {
            log.info("数据写入异常！！！！！： [{}]===>>>>>  {}",message,subscribeDTO.subscribeKey());
        }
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
