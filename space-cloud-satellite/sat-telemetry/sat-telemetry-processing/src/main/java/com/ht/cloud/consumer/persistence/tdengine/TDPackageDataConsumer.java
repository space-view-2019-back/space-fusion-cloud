package com.ht.cloud.consumer.persistence.tdengine;

import cn.hutool.core.date.TimeInterval;
import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.constant.SatRocketMQGlobalConstant;
import com.ht.cloud.constant.TDengineConstant;
import com.ht.cloud.model.entity.BFrameData;
import com.ht.cloud.model.entity.BPackageData;
import com.ht.cloud.service.ITDBPackageDataService;
import com.ht.cloud.utils.ByteUtil;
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
 * @description: TDengine入库遥测包消费类
 * @author: JiachengLai
 * @create: 2023-10-27
 **/
@Slf4j
@Order()
@Component
@ConditionalOnProperty(name = "consumer.persistence.enabled", havingValue = "true", matchIfMissing = true)
public class TDPackageDataConsumer implements CommandLineRunner {

    @Autowired
    private RocketMQProperties rocketMQProperties;

    @Autowired
    private ITDBPackageDataService packageDataService;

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
//            buildConsumer(SatRocketMQGlobalConstant.TOPIC_TDENGINE_PACKAGE_DATA_SAVE_MSG, SatRocketMQGlobalConstant.CONSUMER_TDENGINE_PACKAGE_DATA_SAVE_MSG_GROUP);
//            log.info("数据库类型[TDengine]，数据类型[b_package_data]入库线程[启动]...");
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
        KryoUtils.registerClass(BPackageData.class);
        DefaultMQPushConsumer consumer = new DefaultMQPushConsumer(group);
        consumer.setNamesrvAddr(this.rocketMQProperties.getNameServer());
        consumer.setPullBatchSize(1024); // consumer去broker中拉取的消费条数，[1,1024]
        consumer.setConsumeMessageBatchMaxSize(1024); // 批量消费消息最大条数，[1,1024]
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
                    BPackageData pkgData =  KryoUtils.deserialize(messageExt.getBody());
                    if (pkgData == null) {
                        continue;
                    }

                    // 数据错误，直接剔除
                    if (!validData(pkgData, now)) {
                        log.warn("存在错误数据{}", JacksonUtil.toJsonString(pkgData));
                        continue;
                    }

                    /* 数据正确，进行拼接 */
                    concatSQL(pkgData);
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
            this.packageDataService.saveBatch(sqlBuilder.toString());
        } finally {
            // 打印入库速度
            double saveCostMS = DateUtil.nano2ms(saveTimer.interval());
            int saveNum = saveNumCounter.get();
            log.info("数据库类型[TDengine]，数据类型[b_package_data]，入库条数[{}]，耗时[{}ms]，速度[{}条/秒]...",
                    saveNum, saveCostMS, saveNum * 1000.0 / saveCostMS);
        }
    }

    /**
     * 数据拼接到sqlBuff。
     *
     * @param pkgData 数据包对象
     */
    private void concatSQL(BPackageData pkgData) {
        sqlBuilder.append("b_package_data_")
                .append(pkgData.getPackageId())
                .append("_")
                .append(pkgData.getType())
                .append(" VALUES ")
                .append("(")
                .append(pkgData.getSatelliteTime().getTime())
                .append(",")
                .append(pkgData.getInsertTime().getTime())
                .append(",")
                .append("'\\x")
                .append(ByteUtil.toHex(pkgData.getData()))
                .append("')");
    }

    /**
     * 校验数据正确性。
     *
     * @param packageData 要校验的数据对象
     * @param now         当前时间戳
     * @return 数据是否有效
     */
    private boolean validData(BPackageData packageData, long now) {
        Timestamp satelliteTime = packageData.getSatelliteTime();
        return ObjectUtil.isNotNull(satelliteTime)
                && satelliteTime.getTime() <= now
                && ObjectUtil.isNotNull(packageData.getPackageId())
                && ObjectUtil.isNotNull(packageData.getType());
    }

    /**
     * 重置SQLBuffer
     */
    private void resetSqlBuffer() {
        sqlBuilder.setLength(0);
        sqlBuilder.append(TDengineConstant.INSERT_SQL_HEADER);
    }
}
