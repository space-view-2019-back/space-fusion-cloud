package com.sf.suite.config;

import com.sf.core.config.redis.BaseRedisConfig;
import com.sf.suite.constant.SfSuiteRedisGlobalConstant;
import com.sf.suite.model.dto.FileHandleEventDTO;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.listener.PatternTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;
import org.springframework.data.redis.listener.adapter.MessageListenerAdapter;
import org.springframework.data.redis.serializer.Jackson2JsonRedisSerializer;

@Configuration
public class FileMonitorRedisConfig extends BaseRedisConfig {

    /**
     * 配置Redis消息监听容器， 监听：TOPIC_OFFICE_AUDIO_HANDLE_RESULT
     *
     * @param connectionFactory Redis连接工厂
     * @param audioFileListenerAdapter   消息监听器适配器
     * @return Redis消息监听容器
     */
    @Bean
    RedisMessageListenerContainer container(RedisConnectionFactory connectionFactory,
                                            MessageListenerAdapter audioFileListenerAdapter
                                            ) {
        RedisMessageListenerContainer container = new RedisMessageListenerContainer();
        container.setConnectionFactory(connectionFactory);
        container.addMessageListener(audioFileListenerAdapter, new PatternTopic(SfSuiteRedisGlobalConstant.TOPIC_SF_SUITE_FILE_MONITOR_HANDLE));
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
    public MessageListenerAdapter libreOfficeHandleListenerAdapter(FileMonitorHandleMessageReceiver messageReceiver) {
        MessageListenerAdapter receiveMessage = new MessageListenerAdapter(messageReceiver, "receiveMessage");
        // 直接使用简单的Jackson序列化器，不添加类型信息
        Jackson2JsonRedisSerializer<FileHandleEventDTO> serializer = new Jackson2JsonRedisSerializer<>(FileHandleEventDTO.class);
        receiveMessage.setSerializer(serializer);
        return receiveMessage;
    }




}
