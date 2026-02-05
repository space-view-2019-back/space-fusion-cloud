package com.ht.cloud.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.thread.ThreadUtil;
import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.constant.SatRedisGlobalConstant;
import com.ht.cloud.model.bo.DingTalkMessage;
import com.ht.cloud.model.dto.ding.QueryDingBootDTO;
import com.ht.cloud.model.entity.BDingTalkRobot;
import com.ht.cloud.dao.mapper.BDingTalkRobotMapper;
import com.ht.cloud.model.vo.ding.DingBootVo;
import com.ht.cloud.service.IBDingTalkRobotService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.utils.RobotHelperUtil;
import com.ht.cloud.utils.ServiceUtil;
import com.sf.core.exception.InvalidParamException;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author wh
 * @since 2025-02-13
 */
@Slf4j
@Service
public class BDingTalkRobotServiceImpl extends ServiceImpl<BDingTalkRobotMapper, BDingTalkRobot> implements IBDingTalkRobotService {


    @Resource
    public RedisTemplate<String, Object> redisTemplate;


    @Autowired
    public BDingTalkRobotMapper dingTalkRobotMapper;

    /**
     * 发送群消息到钉钉 true 发送成功 false 失败
     */
    @Override
    public void sendDingTalkMessage(DingTalkMessage msg) {
        try {
            ServiceUtil.instance.getDingTalkLogService().saveData( msg);
            DingBootVo robot = getSDingTalkRobot(msg);
            if (ObjectUtil.isNull(robot)) {
                /*没有匹配到机器人，休眠等待重发*/
                ThreadUtil.safeSleep(1000 * 30);
                log.info("机器人队列无空闲，待处理： {}", msg.msgKey());
                sendDingTalkMessage(msg);
                return;
            }
            boolean isSendSuccess = RobotHelperUtil.sendMessageByMarkdown(msg, robot);
            if (!isSendSuccess) {
                // 发送失败，寻找新的机器人匹配发送
                log.error("发送失败，{}", msg.msgKey());
                ThreadUtil.safeSleep(10000);
                sendDingTalkMessage(msg);
            }
        } catch (InvalidParamException e) {
            log.info("未配置机器人，内容：{}", msg.msgKey());
        }

    }

    /**
     * @param dingBootDTO
     * @return
     */
    @Override
    public List<DingBootVo> list(QueryDingBootDTO dingBootDTO) {
        dingBootDTO.setTest(ServiceUtil.instance.isTest());
        return dingTalkRobotMapper.list(dingBootDTO);
    }

    /**
     * 获取当前可以使用的机器人
     *
     * @param msg
     * @return
     */
    private synchronized DingBootVo getSDingTalkRobot(DingTalkMessage msg) {
        List<DingBootVo> robotList = ServiceUtil.instance.getDingTalkRobot(msg.getSatelliteId(), msg.getType());
        if (CollectionUtil.isEmpty(robotList)) {
            throw new InvalidParamException("未匹配上机器人： " + msg.msgKey());
        }
        for (DingBootVo robot : robotList) {
            String robotCountKey = String.format(SatRedisGlobalConstant.STRING_SMC_INFORMATION_DING_TALK_ROBOT_MSG_COUNT, robot.getId());
            Long robotCount = redisTemplate.opsForValue().increment(robotCountKey);
            if (robotCount.equals(1L)) {
                redisTemplate.expire(robotCountKey, 1, TimeUnit.MINUTES);
                return robot;
            }
            // 每分钟发送消息<20次
            if (robotCount <= 19) {
                return robot;
            }
        }
        return null;
    }
}
