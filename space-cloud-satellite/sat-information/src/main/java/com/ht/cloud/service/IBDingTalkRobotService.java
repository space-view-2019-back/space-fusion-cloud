package com.ht.cloud.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.bo.DingTalkMessage;
import com.ht.cloud.model.dto.ding.QueryDingBootDTO;
import com.ht.cloud.model.entity.BDingTalkRobot;
import com.ht.cloud.model.vo.ding.DingBootVo;

import java.util.List;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author Wh
 * @since 2021-03-18
 */
public interface IBDingTalkRobotService extends IService<BDingTalkRobot> {

    /**
     * 自动匹配对应的钉钉机器人发送钉钉消息
     *
     * @param msg 消息对象
     */
    void sendDingTalkMessage(DingTalkMessage msg);

    List<DingBootVo> list(QueryDingBootDTO dingBootDTO);
}
