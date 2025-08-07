package com.sf.basic.rocketmq;

import cn.hutool.core.util.ObjectUtil;
import com.ht.mq.utils.KryoUtils;
import com.sf.basic.model.entity.BDingCardConfig;
import com.sf.basic.service.IBDingCardConfigService;
import com.sf.basic.utils.DingDingUtil;
import com.sf.basic.utils.ServiceUtil;
import com.sf.core.constant.SfRocketMQGlobalConstant;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.model.bo.ding.CustomCardDataDTO;
import com.sf.core.model.bo.ding.DingCardNotifyBO;
import com.sf.core.model.enums.DingCardRedirectEnum;
import com.sf.core.model.enums.DingCardTypeEnum;
import com.sf.core.model.enums.SystemCodeEnum;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.StrUtil;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.client.consumer.DefaultMQPushConsumer;
import org.apache.rocketmq.client.consumer.listener.ConsumeOrderlyStatus;
import org.apache.rocketmq.client.consumer.listener.MessageListenerOrderly;
import org.apache.rocketmq.common.message.Message;
import org.apache.rocketmq.spring.autoconfigure.RocketMQProperties;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;


@Slf4j
@Component
public class DingCardMsgConsumer {

    @Autowired
    private RocketMQProperties rocketMqProperties;

    @Autowired
    private IBDingCardConfigService dingCardConfigService;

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
        consumer.subscribe(SfRocketMQGlobalConstant.TOPIC_DING_CARD_MSG, "*");

        consumer.setMessageListener((MessageListenerOrderly) (msgs, context) -> {
            for (Message msg : msgs) {
                try{
                    //必须注册所有使用的类
                    KryoUtils.registerClass(DingCardNotifyBO.class,CustomCardDataDTO.class, SystemCodeEnum.class,Map.class,List.class, DingCardRedirectEnum.class);
                    DingCardNotifyBO dingCardNotifyBO = KryoUtils.deserialize(msg.getBody());
                    log.info("dingCardNotifyBO  ===>>> {}", dingCardNotifyBO);
                    BDingCardConfig dingCardConfig = null;
                    if(dingCardNotifyBO.getCardType().equals(DingCardTypeEnum.CUSTOM_ID_CARD)){
                        dingCardConfig = dingCardConfigService.getById(dingCardNotifyBO.getCardId());
                    }else {
                        dingCardConfig = dingCardConfigService.lambdaQuery().eq(BDingCardConfig::getCardType,dingCardNotifyBO.getCardType()).one();
                    }
                    if(ObjectUtil.isNull(dingCardConfig)){
                        log.error("未配【{}】置卡片模板 ",dingCardNotifyBO.getCardType().getDesc());
                        continue;
                    }
                    //配置映射
                    if(dingCardNotifyBO.getCardType().equals(DingCardTypeEnum.STATUS_NOTIFY_CARD)){
                        Map<String, Object> cardJsonParamsMap= new HashMap<>();
                        List<CustomCardDataDTO> customCardDataDTOS = JacksonUtil.jsonToList(dingCardConfig.getCardContentCfg(), CustomCardDataDTO.class);
                        Map<String, CustomCardDataDTO> customCardDataMaps = customCardDataDTOS.stream().collect(Collectors.toMap(CustomCardDataDTO::getValue, Function.identity()));
                        customCardDataDTOS.forEach(item->item.setValue(StrUtil.EMPTY));

                        dingCardNotifyBO.getCardInfoMap().forEach((cardKey,cardValue)->{
                            try {
                                customCardDataMaps.get(cardKey).setValue(cardValue);
                            }catch (Exception e){
                                log.error("配置异常 {} ",cardKey);
                            }
                        });
                        cardJsonParamsMap.put("dataList", customCardDataDTOS);
                        dingCardNotifyBO.setCardJsonParamsMap(cardJsonParamsMap);
                    }

                    DingDingUtil.dingUtil.sendCardMessage(dingCardNotifyBO,dingCardConfig);
                }catch (Exception e){
                    log.error("卡片发送异常！！！！", e);
                    //这里可能网络问题，导致发送失败，在丢回队列里面
//                    ServiceUtil.instance.getRocketMQService().asyncSendOrderly(SfRocketMQGlobalConstant.TOPIC_DING_CARD_MSG, dingCardNotifyBO);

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
