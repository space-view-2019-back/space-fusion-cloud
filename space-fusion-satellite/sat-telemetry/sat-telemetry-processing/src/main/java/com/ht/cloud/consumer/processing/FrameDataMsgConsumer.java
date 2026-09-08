package com.ht.cloud.consumer.processing;

import cn.hutool.core.collection.CollectionUtil;
import com.ht.cloud.cache.CacheManager;
import com.ht.cloud.constant.SatRedisGlobalConstant;
import com.ht.cloud.constant.SatRocketMQGlobalConstant;
import com.ht.cloud.factory.TelemetryFrameFactory;
import com.ht.cloud.model.bo.TelemetryFrameDataMessage;
import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.model.vo.FrameUnpackResult;
import com.ht.cloud.model.vo.TelemetryParseConfig;
import com.ht.cloud.service.IBSatelliteService;
import com.ht.cloud.telemetry.frame.BaseTelemetryFrame;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.service.IRedisService;
import com.sf.core.utils.StrUtil;
import com.sf.core.utils.ThreadUtil;
import com.sf.mq.utils.DslJsonUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.client.consumer.DefaultMQPushConsumer;
import org.apache.rocketmq.client.consumer.listener.ConsumeOrderlyStatus;
import org.apache.rocketmq.client.consumer.listener.MessageListenerOrderly;
import org.apache.rocketmq.common.message.MessageExt;
import org.apache.rocketmq.spring.autoconfigure.RocketMQProperties;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * @program: sat-manager-cloud
 * @description: TcpData消费类
 * @author: JiachengLai
 * @create: 2021-03-31
 **/

@Slf4j
@Order()
@Component
@ConditionalOnProperty(name = "consumer.persistence.enabled", havingValue = "true", matchIfMissing = true)
public class FrameDataMsgConsumer implements CommandLineRunner {

    @Autowired
    private RocketMQProperties properties;

    @Autowired
    private IRedisService redisService;

    @Autowired
    private IBSatelliteService satelliteService;

    /**
     * CAN 数据消费器实例
     * <p>
     * 该变量用于保存 CAN 数据消费器的实例，用于接收和处理来自 RocketMQ 的 CAN 数据消息。
     */
    private DefaultMQPushConsumer canFrameConsumer;

    /**
     * 标记 CAN 数据消费是否被暂停
     * <p>
     * 该变量用于标识当前 CAN 数据消费是否处于暂停状态。默认为 false，当实时遥测过境时会设置为 true，暂停消费。
     */
    private boolean canFrameConsumeSuspended = false;

    /**
     * 启动遥测解析消费线程
     * <p>
     * 该方法根据服务的角色，启动遥测解析消费线程。如果当前服务用于参数查询，则不启动消费线程。
     * 否则，对于每颗卫星启动一个独立的消费线程，同时启动一个通用的 TCP CAN 数据消费线程。
     *
     * @throws Exception 启动消费线程时可能抛出的异常
     */

    @Value("${spring.application.name}")
    private String producerGroup;

    @Override
    public void run(String... args) {
        log.info("遥测帧消费者[启动]...");

        // 筛选状态为启用且有遥测解析规则的卫星，建立遥测解析消费者
        this.satelliteService.lambdaQuery()
                .eq(BSatellite::getStatus, true)
                .isNotNull(BSatellite::getFrameParseConfig)
                .list()
                .forEach(satellite -> {
                    try {
                        String satelliteId = satellite.getId().toString();
                        buildConsumer(SatRocketMQGlobalConstant.TOPIC_TELEMETRY_FRAME_DATA_MSG.concat(satelliteId), SatRocketMQGlobalConstant.CONSUMER_TELEMETRY_FRAME_DATA_MSG_GROUP.concat(satelliteId));
                    } catch (Exception e) {
                       throw new InvalidParamException(e.getMessage());
                    }
                });

        // 建立CAN遥测数据消费者
        try {
            canFrameConsumer = buildConsumer(SatRocketMQGlobalConstant.TOPIC_TCP_CAN_DATA_MSG, SatRocketMQGlobalConstant.CONSUMER_TCP_CAN_DATA_MSG_GROUP);
        } catch (Exception e) {
           throw new InvalidParamException(e.getMessage());
        }

        this.scheduleConsumer();
    }

    /**
     * 对消费器进行调度
     * <p>
     * 该方法定期检查 Redis 中是否存在实时遥测过境标志。如果存在该标志，则暂停 CAN 数据消费；
     * 如果标志不存在，则恢复 CAN 数据消费。调度线程每隔 5000 毫秒检查一次。
     */
    public void scheduleConsumer() {
        final int interval = 5000;

        new Thread(() -> {
            while (true) {
                if (canFrameConsumer == null) {
                    ThreadUtil.safeSleep(interval);
                    continue;
                }

                try {
                    if (redisService.hasKey(SatRedisGlobalConstant.HASH_SMC_INFORMATION_RECEIVE_TELEMETRY)) {
                        if (!canFrameConsumeSuspended) {
                            log.info("实时遥测过境，CAN数据消费暂停...");
                            canFrameConsumer.suspend();
                            canFrameConsumeSuspended = true;
                        }
                    } else {
                        if (canFrameConsumeSuspended) {
                            log.info("实时遥测出境，CAN数据消费恢复...");
                            canFrameConsumer.resume();
                            canFrameConsumeSuspended = false;
                        }
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }

                ThreadUtil.safeSleep(interval);
            }
        }).start();
    }

    /**
     * 创建并配置消息消费器
     * <p>
     * 该方法用于构建和配置一个 RocketMQ 消费者实例，订阅指定的主题并设置消费参数。
     * 消费者启动后会监听消息队列，并对接收到的消息进行处理。
     *
     * @param topic 消费者订阅的主题
     * @param group 消费者所属的消费组
     * @return 已配置好的 DefaultMQPushConsumer 实例
     * @throws Exception 配置或启动消费者时可能抛出的异常
     */
    private DefaultMQPushConsumer buildConsumer(String topic, String group) throws Exception {
        DefaultMQPushConsumer consumer = new DefaultMQPushConsumer(group);
        consumer.setNamesrvAddr(properties.getNameServer());
        consumer.setPullBatchSize(1024); // consumer去broker中拉取的消费条数，[1,1024]
        consumer.setConsumeMessageBatchMaxSize(1); // 批量消费消息最大条数，[1,1024],默认1
        consumer.setConsumeThreadMin(1); // 最小消费线程数
        consumer.setConsumeThreadMax(1); // 最大消费线程数
        consumer.setConsumeConcurrentlyMaxSpan(5000); // 单队列并行消费允许的最大跨度
        consumer.setPullThresholdForTopic(5000); // 拉消息本地队列缓存消息最大数
        consumer.subscribe(topic, "*");
        consumer.setMessageListener((MessageListenerOrderly) (list, consumeConcurrentlyContext) -> {
            for (MessageExt messageExt : list) {
                String mqMsgId = messageExt.getMsgId();
                log.info("正在解析MQMessageId[{}]遥测帧..", mqMsgId);
                TelemetryFrameDataMessage frameDataMessage = DslJsonUtil.deserialize(messageExt.getBody(), TelemetryFrameDataMessage.class);
                if (frameDataMessage == null) {
                    log.info("[{}]..序列化异常!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!",mqMsgId);
                    return ConsumeOrderlyStatus.SUCCESS;
                }
//                if (StrUtil.isNotBlank(mqMsgId)) {
//                    log.info("Count ==>>>>  [{}]  ", frameDataMessage.getParseConfig().getTelemetryPlanId());
//
//                    return ConsumeOrderlyStatus.SUCCESS;
//                }
                /* 校验遥测帧是否重复 */
                Long satelliteId = frameDataMessage.getSatelliteId();
//                if (BaseTelemetryFrame.isDuplicated(satelliteId, frameDataMessage.getData())) {
//                    BSatellite satellite = CacheManager.getBSatellite(satelliteId);
//                    log.info("[{}]遥测帧重复已抛弃，MQ MessageID[{}]！", satellite.getCnName(), mqMsgId);
//                    return ConsumeOrderlyStatus.SUCCESS;
//                }
                /* 实时遥测过境时自动暂停CAN数据解析 */
                TelemetryParseConfig parseConfig = frameDataMessage.getParseConfig();
                if (SatRocketMQGlobalConstant.TOPIC_TCP_CAN_DATA_MSG.equals(messageExt.getTopic())) {
                    parseConfig.setDataTypeEnum(TelemetryParseConfig.DataTypeEnum.CAN);
                }
                try {
                    BaseTelemetryFrame frameHandler = TelemetryFrameFactory.makeTelemetryFrame(frameDataMessage);
                    /* 遥测帧解析 */
                    FrameUnpackResult frameUnpackResult = frameHandler.unpack();

                    /* 遥测数据健康判读 */
                    if (parseConfig.isSendToHealthCheckQueue() && frameUnpackResult != null) {
                        HealthCheckConsumer.consume(frameHandler.makeHealthCheckMessageBO(frameUnpackResult));

                    }
                } catch (Exception e) {
                    log.error(String.format("[%s]解析遥测帧异常！MQ MessageId[%s]", CacheManager.getBSatelliteCnName(satelliteId), mqMsgId), e);
                }
            }
            return ConsumeOrderlyStatus.SUCCESS;
        });

        String tag = CollectionUtil.toList(topic.split("_")).getLast();
        String topicLabel = "msg".equals(tag) ? "CAN" : CacheManager.getBSatelliteCnName(Long.parseLong(tag)) + "星";
        log.info("[{}]遥测解析订阅创建完成...", topicLabel);

        consumer.start();
        return consumer;
    }
}
