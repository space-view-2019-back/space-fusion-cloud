package com.ht.cloud.consumer.persistence.tdengine;

import cn.hutool.core.date.TimeInterval;
import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.constant.SatRocketMQGlobalConstant;
import com.ht.cloud.constant.TDengineConstant;
import com.ht.cloud.model.entity.BFrameData;
import com.ht.cloud.service.ITDBFrameDataService;
import com.sf.core.utils.Base64Util;
import com.sf.core.utils.DateUtil;
import com.sf.core.utils.JacksonUtil;
import com.sf.mq.utils.KryoUtils;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.client.consumer.DefaultMQPushConsumer;
import org.apache.rocketmq.client.consumer.listener.ConsumeOrderlyStatus;
import org.apache.rocketmq.client.consumer.listener.MessageListenerOrderly;
import org.apache.rocketmq.common.message.MessageExt;
import org.apache.rocketmq.spring.autoconfigure.RocketMQProperties;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.sql.Timestamp;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * @program: sat-manager-cloud
 * @description: TDengine入库遥测帧消费类
 * @author: JiachengLai
 * @create: 2023-10-27
 **/
@Slf4j
@Order()
@Component
@ConditionalOnProperty(name = "consumer.persistence.enabled", havingValue = "true", matchIfMissing = true)
public class TDFrameDataConsumer implements CommandLineRunner {
    @Autowired
    private RocketMQProperties rocketMQProperties;

    @Autowired
    private ITDBFrameDataService frameDataService;

    /**
     * 用于构建批量SQL插入语句的缓冲区
     */
    private static final StringBuilder sqlBuilder = new StringBuilder(TDengineConstant.SQL_MAX_LENGTH);

    /**
     * 插入头长度
     */
    private static final int INSERT_SQL_HEADER_LEN = TDengineConstant.INSERT_SQL_HEADER.length();

    /**
     * 计算一次入库操作的数据量
     */
    private static final AtomicInteger saveNumCounter = new AtomicInteger(0);

    /**
     * 计算一次入库操作的耗时（ms）
     */
    private static final TimeInterval saveTimer = DateUtil.timer(true);

    @Override
    public void run(String... args) throws Exception {
        try {
//            buildConsumer(SatRocketMQGlobalConstant.TOPIC_TDENGINE_FRAME_DATA_SAVE_MSG, SatRocketMQGlobalConstant.CONSUMER_TDENGINE_FRAME_DATA_SAVE_MSG_GROUP);
//            log.info("数据库类型[TDengine]，数据类型[b_frame_data]入库线程[启动]...");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /**
     * 构建RocketMQ消费者。
     *
     * @param topic 消息主题
     * @param group 消费者分组
     * @throws Exception 可能抛出的异常
     */
    private void buildConsumer(String topic, String group) throws Exception {
        KryoUtils.registerClass(BFrameData.class);
        DefaultMQPushConsumer consumer = new DefaultMQPushConsumer(group);
        consumer.setNamesrvAddr(this.rocketMQProperties.getNameServer());
        consumer.setPullBatchSize(512); // consumer去broker中拉取的消费条数，[1,1024]
        consumer.setConsumeMessageBatchMaxSize(512); // 批量消费消息最大条数，[1,1024]
        consumer.setConsumeThreadMin(1); // 最小消费线程数
        consumer.setConsumeThreadMax(1); // 最大消费线程数
        consumer.setConsumeConcurrentlyMaxSpan(5000); // 单队列并行消费允许的最大跨度
        consumer.setPullThresholdForTopic(40960); // 拉消息本地队列缓存消息最大数
        consumer.subscribe(topic, "*");
        consumer.setMessageListener((MessageListenerOrderly) (list, consumeConcurrentlyContext) -> {
            // 容许数据晚1小时
            long now = System.currentTimeMillis() + 360000;
            saveNumCounter.set(0);
            resetSqlBuffer();

            for (MessageExt messageExt : list) {
                try {
                    BFrameData frameData =  KryoUtils.deserialize(messageExt.getBody());
                    if (frameData == null) {
                        continue;
                    }
                    // 数据错误，直接剔除
                    if (!validData(frameData, now)) {
                        log.warn("存在错误数据{}", JacksonUtil.toJsonString(frameData));
                        continue;
                    }

                    /* 数据正确，进行拼接 */
                    concatSQL(frameData);
                    saveNumCounter.incrementAndGet();
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }

            try {
                triggerSave();
            } catch (Exception e) {
                e.printStackTrace();
                return ConsumeOrderlyStatus.SUSPEND_CURRENT_QUEUE_A_MOMENT;
            }

            return ConsumeOrderlyStatus.SUCCESS;
        });
        consumer.start();
    }

    /**
     * 保存批量数据。
     *
     * @throws RuntimeException 可能抛出的异常
     */
    private void triggerSave() throws Exception {
        // 避免插入空数据
        if (sqlBuilder.length() == INSERT_SQL_HEADER_LEN) {
            return;
        }
        saveTimer.restart();
        try {
            // 执行插入操作
            this.frameDataService.saveBatch(sqlBuilder.toString());
        } finally {
            // 打印入库速度
            double saveCostMS = DateUtil.nano2ms(saveTimer.interval());
            int saveNum = saveNumCounter.get();
            log.info("数据库类型[TDengine]，数据类型[b_frame_data]，入库条数[{}]，耗时[{}ms]，速度[{}条/秒]...",
                    saveNum, saveCostMS, saveNum * 1000.0 / saveCostMS);
        }
    }

    /**
     * 数据拼接到sqlBuff。
     *
     * @param frameData 数据帧对象
     */
    private static void concatSQL(BFrameData frameData) {
        sqlBuilder.append(" b_frame_data_")
                .append(frameData.getSatelliteId())
                .append("_")
                .append(frameData.getType())
                .append(" VALUES ")
                .append("(")
                .append(frameData.getSatelliteTime().getTime())
                .append(",'")
                .append(Base64Util.encodeToString(frameData.getData(), false))
                .append("',")
                .append(frameData.getSeq())
                .append(",")
                .append(frameData.getValid())
                .append(",")
                .append(frameData.getInsertTime().getTime())
                .append(",")
                .append(frameData.getTaskId())
                .append(")");
    }

    /**
     * 校验数据正确性。
     *
     * @param frameData 要校验的数据对象
     * @param now       当前时间戳
     * @return 数据是否有效
     */
    private static boolean validData(BFrameData frameData, long now) {
        Timestamp satelliteTime = frameData.getSatelliteTime();
        return ObjectUtil.isNotNull(satelliteTime)
                && satelliteTime.getTime() <= now
                && ObjectUtil.isNotNull(frameData.getSatelliteId())
                && ObjectUtil.isNotNull(frameData.getType());
    }

    /**
     * 重置SQLBuffer
     */
    private static void resetSqlBuffer() {
        sqlBuilder.setLength(0);
        sqlBuilder.append(TDengineConstant.INSERT_SQL_HEADER);
    }
}
