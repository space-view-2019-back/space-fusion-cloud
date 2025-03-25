package com.ht.cloud.config;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.PropertyAccessor;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.jsontype.BasicPolymorphicTypeValidator;
import com.fasterxml.jackson.databind.jsontype.PolymorphicTypeValidator;
import com.sf.core.constant.SfCoreRedisGlobalConstant;
import com.sf.core.model.bo.api.ServiceApi;
import com.sf.core.config.redis.BaseRedisConfig;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.listener.PatternTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;
import org.springframework.data.redis.listener.adapter.MessageListenerAdapter;
import org.springframework.data.redis.serializer.Jackson2JsonRedisSerializer;

/**
 * @program: sat-manager-cloud
 * @description: Redis相关配置
 * @author: JiachengLai
 * @create: 2021-04-16
 **/
@Configuration
public class RedisConfig extends BaseRedisConfig {

    /**
     * 配置Redis消息监听容器， 监听：TOPIC_SYS_PERMISSION_API_MESSAGE_SEND
     *
     * @param connectionFactory Redis连接工厂
     * @param listenerAdapter   消息监听器适配器
     * @return Redis消息监听容器
     */
    @Bean
    RedisMessageListenerContainer container(RedisConnectionFactory connectionFactory,
                                            MessageListenerAdapter listenerAdapter) {
        RedisMessageListenerContainer container = new RedisMessageListenerContainer();
        container.setConnectionFactory(connectionFactory);
        container.addMessageListener(listenerAdapter, new PatternTopic(SfCoreRedisGlobalConstant.TOPIC_SF_CORE_PERMISSION_API_SYNC));
        return container;
    }

    /**
     * 配置消息监听器适配器
     * 这个地方是给messageListenerAdapter 传入一个消息接受的处理器，利用反射的方法调用“receiveMessage”
     * 用于数据推送，运管和查询软件的controller 须保持一致，可以减少逻辑操作
     *
     * @param messageReceiver 消息接收器
     * @return 消息监听器适配器
     */
    @Bean
    public MessageListenerAdapter listenerAdapter(RedisQualityMessageReceiver messageReceiver) {
        MessageListenerAdapter receiveMessage = new MessageListenerAdapter(messageReceiver, "receiveMessage");
        ObjectMapper objectMapper = new ObjectMapper();
        objectMapper.setVisibility(PropertyAccessor.ALL, JsonAutoDetect.Visibility.ANY);
        PolymorphicTypeValidator ptv = BasicPolymorphicTypeValidator.builder()
                .allowIfBaseType(Object.class)
                .build();
        objectMapper.activateDefaultTyping(ptv, ObjectMapper.DefaultTyping.NON_FINAL);
        Jackson2JsonRedisSerializer<ServiceApi> serializer = new Jackson2JsonRedisSerializer<>(objectMapper, ServiceApi.class);
        receiveMessage.setSerializer(serializer);
        return receiveMessage;

    }

}
