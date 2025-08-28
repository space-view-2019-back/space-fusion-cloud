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
    void save(DingTalkLogEnum dingTalkLogEnum, String title, String content
            , String webhook, Long satelliteId, Boolean isSendSuccess);
}
