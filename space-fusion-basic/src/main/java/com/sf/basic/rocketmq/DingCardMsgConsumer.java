package com.sf.basic.rocketmq;

import cn.hutool.core.util.ObjectUtil;
import com.ht.mq.utils.KryoUtils;
import com.sf.basic.service.IDSysDictService;
import com.sf.basic.utils.DingDingUtil;
import com.sf.basic.utils.ServiceUtil;
import com.sf.core.constant.SfRocketMQGlobalConstant;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.model.bo.ding.DingCardConfigBO;
import com.sf.core.model.bo.ding.DingCardNotifyBO;
import com.sf.core.model.enums.DingCardTypeEnum;
import com.sf.core.utils.JacksonUtil;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.client.consumer.DefaultMQPushConsumer;
import org.apache.rocketmq.client.consumer.listener.ConsumeOrderlyStatus;
import org.apache.rocketmq.client.consumer.listener.MessageListenerOrderly;
import org.apache.rocketmq.common.message.Message;
import org.apache.rocketmq.spring.autoconfigure.RocketMQProperties;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * @author AA
 * @date 2021/05/19
 */
@Slf4j
@Component
public class DingCardMsgConsumer {

    @Autowired
    private RocketMQProperties rocketMqProperties;

    @Autowired
    private IDSysDictService sysDictService;

    public void start() throws Exception {

        DefaultMQPushConsumer consumer = new DefaultMQPushConsumer(SfRocketMQGlobalConstant.CONSUMER_DING_CARD_MSG_GROUP);
        consumer.setNamesrvAddr(rocketMqProperties.getNameServer());
        // 消费者去broker拉取消息时，一次拉取多少条
        consumer.setPullBatchSize(1024);
        // 消费线程数最小大值
        consumer.setConsumeThreadMin(1);
        // 消费线程数最大值
        consumer.setConsumeThreadMax(2);
        // 单队列并行消费允许的最大跨度取值范围
        consumer.setConsumeConcurrentlyMaxSpan(5000);
        // 是拉消息本地队列缓存消息最大数
        consumer.setPullThresholdForQueue(2500);
        KryoUtils.registerClass(DingCardNotifyBO.class);
        consumer.subscribe(SfRocketMQGlobalConstant.TOPIC_DING_CARD_MSG, "*");
        consumer.setMessageListener((MessageListenerOrderly) (msgs, context) -> {
            for (Message msg : msgs) {

                DingCardNotifyBO dingCardNotifyBO = KryoUtils.deserialize(msg.getBody());
                try{
                    log.info("dingCardNotifyBO  ===>>> {}", dingCardNotifyBO);
                    Map<DingCardTypeEnum, DingCardConfigBO>  cardTypeEnumStringMap = JacksonUtil.jsonToMap( sysDictService.getValue("SYS_DING_CARD_TEMPLATE_CONFIG"),DingCardTypeEnum.class,DingCardConfigBO.class);
                    DingCardConfigBO cardConfigBO =  cardTypeEnumStringMap.get(dingCardNotifyBO.getCardType());
                    if(ObjectUtil.isNotNull(cardConfigBO)){
                        DingDingUtil.dingUtil.sendCardMessage(dingCardNotifyBO,cardConfigBO);

                    }else{
                        log.error("未配【{}】置卡片模板 ",dingCardNotifyBO.getCardType().getDesc());
                    }
                }catch (Exception e){
                    log.error("卡片发送异常！！！！", e);
                    //这里可能网络问题，导致发送失败，在丢回队列里面
                    ServiceUtil.instance.getRocketMQService().asyncSendOrderly(SfRocketMQGlobalConstant.TOPIC_DING_CARD_MSG, dingCardNotifyBO);

                }
            }
            return ConsumeOrderlyStatus.SUCCESS;
        });
        log.info("【钉钉卡片】消费启动");
        consumer.start();
    }

    @PostConstruct
    public void init() throws Exception {
        VirtualThreadExecutorSingleton.getInstance().execute(() -> {
            try {
                start();
            } catch (Exception e) {
                log.info(e.getMessage(), e);
            }
        });
    }

}
