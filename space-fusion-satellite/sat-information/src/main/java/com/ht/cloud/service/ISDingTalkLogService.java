package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.bo.DingTalkMessage;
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
     * @return
     */
    SDingTalkLog saveData(DingTalkMessage msg);

}
