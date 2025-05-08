package com.ht.cloud.thread;

import cn.hutool.core.collection.CollectionUtil;
import com.ht.cloud.constant.OaCustomDictGlobalConstant;
import com.ht.cloud.constant.OaRedisGlobalConstant;
import com.ht.cloud.model.dto.ding.DingRobotConfigDTO;
import com.ht.cloud.model.dto.ding.DingRobotMessageDTO;
import com.ht.cloud.service.IDCustomDictService;
import com.ht.cloud.utils.DingTalkUtil;
import com.sf.core.service.IRedisService;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.SpringUtil;
import com.sf.core.utils.ThreadUtil;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;

import java.util.Map;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * 钉钉机器人消息通知线程
 *
 * 功能特性：
 * 1. 线程安全的消息队列管理（内存+Redis双存储）
 * 2. 消息失败自动重试机制（10秒间隔）
 * 3. 智能线程调度（队列空时自动挂起，消息到达时唤醒）
 */
@Slf4j
public class DingRobotNotifyThread extends Thread {

    private final Queue<DingRobotMessageDTO> dataQueue;

    private final IRedisService redisService;
    private final IDCustomDictService customDictService;

    @Getter
    private volatile boolean paused;

    /**
     * 构造函数初始化组件
     * 1. 创建并发队列实例
     * 2. 通过SpringUtil获取服务Bean
     * 3. 初始化Redis中持久化的消息
     */
    public DingRobotNotifyThread() {
        this.dataQueue = new ConcurrentLinkedQueue<>(); // 使用并发队列
        this.paused = false;
        redisService = SpringUtil.getBean(IRedisService.class);
        customDictService = SpringUtil.getBean(IDCustomDictService.class);
        initQueue();
        log.info("启动钉钉机器人发送队列");
    }

    /**
     * 初始化消息队列
     * 从Redis哈希表加载待发送消息（HASH_SMC_OA_LOCK_MEETING_DING_ROBOT_SEND_QUEUE）
     * 反序列化消息对象后加入内存队列
     */
    private void initQueue() {
        Map<Object, Object> redisObjMap = redisService.hGetAll(OaRedisGlobalConstant.HASH_SMC_OA_LOCK_MEETING_DING_ROBOT_SEND_QUEUE);
        if (CollectionUtil.isNotEmpty(redisObjMap)) {
            redisObjMap.forEach((key, val) -> {
                DingRobotMessageDTO data = JacksonUtil.parseObject(val.toString(), DingRobotMessageDTO.class);
                dataQueue.add(data);
                log.info("【钉钉机器人】初始化添加==>>{}", data.getTitle());
            });
        }
    }

    /**
     * 添加新消息到发送队列
     *
     * @param data 待发送的钉钉消息对象
     * 操作流程：
     * 1. 加入内存队列
     * 2. 持久化到Redis哈希表
     * 3. 唤醒暂停的线程
     */
    public void addData(DingRobotMessageDTO data) {
        dataQueue.add(data); // 将数据加入队列
        redisService.hSet(OaRedisGlobalConstant.HASH_SMC_OA_LOCK_MEETING_DING_ROBOT_SEND_QUEUE,data.getMsgId(),data.toJson());
        resumeThread();
        log.info("添加消息至【钉钉机器人】队列==>>{}", data.getTitle());
    }


    /**
     * 暂停线程运行（设置暂停标志）
     */
    private void pauseThread() {
        this.paused = true;
    }

    /**
     * 恢复线程运行（清除暂停标志并通知等待线程）
     */
    private void resumeThread() {
        this.paused = false;
        synchronized (this) {
            notify();
        }
    }

    /**
     * 线程主运行逻辑
     *
     * 执行流程：
     * 1. 无限循环检测消息队列
     * 2. 队列为空时自动挂起线程
     * 3. 处理队列时：
     *   a. 获取机器人配置信息
     *   b. 调用钉钉工具发送消息
     *   c. 发送失败时重新入队并休眠10秒
     *   d. 发送成功时清除Redis对应记录
     * 4. 使用wait/notify机制实现线程状态控制
     */
    @Override
    public void run() {
        while (true) {
            if (dataQueue.isEmpty()) {
                log.info("【钉钉机器人】队列为空，暂停..");
                pauseThread();
            }
            while (!dataQueue.isEmpty()) {
                DingRobotMessageDTO curData = dataQueue.poll();
                DingRobotConfigDTO dingRobotConfigDTO =  customDictService.getObject(OaCustomDictGlobalConstant.LOCK_MEETING_DING_ROBOT_CONFIG, DingRobotConfigDTO.class);
                boolean isSuccess = DingTalkUtil.createDingRobotNotify(curData, dingRobotConfigDTO);
                if(!isSuccess){
                    dataQueue.add(curData);
                    ThreadUtil.safeSleep(10*1000);
                    continue;
                }
                redisService.hDel(OaRedisGlobalConstant.HASH_SMC_OA_LOCK_MEETING_DING_ROBOT_SEND_QUEUE,curData.getMsgId());
            }
            if (paused) {
                synchronized (this) {
                    try {
                        log.info("【钉钉机器人】队列处理完成，等待数据写入");
                        wait();
                    } catch (InterruptedException e) {
                        e.printStackTrace();
                    }
                }
            }
        }
    }
}
