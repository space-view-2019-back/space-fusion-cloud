package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.entity.SDingTalkLog;
import com.ht.cloud.model.enums.DingTalkLogEnum;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author JiachengLai
 * @since 2020-10-13
 */
public interface ISDingTalkLogService extends IService<SDingTalkLog> {

    /**
     * 保存钉钉机器人日志
     *
     * @param dingTalkLogEnum 日志类型
     * @param title           标题
     * @param content         内容
     * @param webhook         机器人的发送连接
     * @param satelliteId     卫星ID
     * @param isSendSuccess   是否发送成功
     * @return
     */
    SDingTalkLog save(DingTalkLogEnum dingTalkLogEnum, String title, String content, String webhook,
                      Long satelliteId, Long robotId, Boolean isSendSuccess);
}
