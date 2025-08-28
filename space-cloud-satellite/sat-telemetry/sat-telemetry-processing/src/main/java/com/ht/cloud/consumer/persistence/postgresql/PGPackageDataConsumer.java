package com.ht.cloud.consumer.persistence.postgresql;

import cn.hutool.core.date.TimeInterval;
import com.ht.cloud.constant.SatRocketMQGlobalConstant;
import com.ht.cloud.model.entity.BPackageData;
import com.ht.cloud.service.IBPackageDataService;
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

import java.util.ArrayList;
import java.util.List;

/**
 * @program: sat-manager-cloud
 * @description: PostgreSQL入库遥测包消费类
 * @author: JiachengLai
 * @create: 2023-10-27
 **/
@Slf4j
@Order()
@Component
@ConditionalOnProperty(name = "consumer.persistence.enabled", havingValue = "true", matchIfMissing = true)
public class PGPackageDataConsumer implements CommandLineRunner {

    @Autowired
    private RocketMQProperties rocketMQProperties;

    @Autowired
    private IBPackageDataService packageDataService;

    /**
     * 计算一次入库操作的耗时（ms）
     */
    private static final TimeInterval saveTimer = DateUtil.timer(true);

    @Override
    public void run(String... args) throws Exception {
        try {
//            buildConsumer(SatRocketMQGlobalConstant.TOPIC_POSTGRESQL_PACKAGE_DATA_SAVE_MSG, SatRocketMQGlobalConstant.CONSUMER_POSTGRESQL_PACKAGE_DATA_SAVE_MSG_GROUP);
            log.info("数据库类型[PostgreSQL]，数据类型[b_package_data]入库线程[启动]...");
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
            List<BPackageData> batchSaveList = new ArrayList<>();

            for (MessageExt messageExt : list) {
                try {
                    BPackageData packageData =  KryoUtils.deserialize(messageExt.getBody());
                    if (packageData == null) {
                        continue;
                    }
                    batchSaveList.add(packageData);
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }

            try {
                triggerSave(batchSaveList);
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
    private void triggerSave(List<BPackageData> batchSaveList) throws Exception {
        saveTimer.restart();
        try {
            // 执行插入操作
            this.packageDataService.saveBatch(batchSaveList);
        } finally {
            // 打印入库速度
            double saveCostMS = DateUtil.nano2ms(saveTimer.interval());
            int saveNum = batchSaveList.size();
            log.info("数据库类型[PostgreSQL]，数据类型[b_package_data]，入库条数[{}]，耗时[{}ms]，速度[{}条/秒]...",
                    saveNum, saveCostMS, saveNum * 1000.0 / saveCostMS);
        }
    }
}
