package com.ht.cloud.config;

import com.ht.cloud.constant.OaRedisGlobalConstant;
import com.ht.cloud.model.dto.meeting.stream.AudioStreamNotifyDTO;
import com.sf.core.config.redis.BaseRedisConfig;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.listener.PatternTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;
import org.springframework.data.redis.listener.adapter.MessageListenerAdapter;
import org.springframework.data.redis.serializer.Jackson2JsonRedisSerializer;


@Configuration
public class OaRedisConfig extends BaseRedisConfig {

    /**
     * 配置Redis消息监听容器， 监听：TOPIC_OFFICE_AUDIO_HANDLE_RESULT
     *
     * @param connectionFactory Redis连接工厂
     * @param audioFileListenerAdapter   消息监听器适配器
     * @param audioStreamListenerAdapter   消息监听器适配器
     * @return Redis消息监听容器
     */
    @Bean
    RedisMessageListenerContainer container(RedisConnectionFactory connectionFactory,
                                            MessageListenerAdapter audioFileListenerAdapter,
                                            MessageListenerAdapter audioStreamListenerAdapter,
                                            MessageListenerAdapter fileTransListenerAdapter
                                            ) {
        RedisMessageListenerContainer container = new RedisMessageListenerContainer();
        container.setConnectionFactory(connectionFactory);
        container.addMessageListener(audioFileListenerAdapter, new PatternTopic(OaRedisGlobalConstant.TOPIC_OFFICE_AUDIO_HANDLE_RESULT));
        container.addMessageListener(audioStreamListenerAdapter, new PatternTopic(OaRedisGlobalConstant.TOPIC_OFFICE_AUDIO_STREAM_NOTIFY));
        container.addMessageListener(fileTransListenerAdapter, new PatternTopic(OaRedisGlobalConstant.TOPIC_OFFICE_AUDIO_HANDLE_RESULT));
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
    public MessageListenerAdapter audioFileListenerAdapter(RedisAudioFileHandleMessageReceiver messageReceiver) {
         return new MessageListenerAdapter(messageReceiver, "receiveMessage");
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
    public MessageListenerAdapter audioStreamListenerAdapter(RedisAudioStreamNotifyMessageReceiver messageReceiver) {
        MessageListenerAdapter receiveMessage = new MessageListenerAdapter(messageReceiver, "receiveMessage");
        // 直接使用简单的Jackson序列化器，不添加类型信息
        Jackson2JsonRedisSerializer<AudioStreamNotifyDTO> serializer = new Jackson2JsonRedisSerializer<>(AudioStreamNotifyDTO.class);
        receiveMessage.setSerializer(serializer);
        return receiveMessage;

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
    public MessageListenerAdapter fileTransListenerAdapter(RedisFileTransMessageReceiver messageReceiver) {
        MessageListenerAdapter receiveMessage = new MessageListenerAdapter(messageReceiver, "receiveMessage");
        // 直接使用简单的Jackson序列化器，不添加类型信息
        Jackson2JsonRedisSerializer<AudioStreamNotifyDTO> serializer = new Jackson2JsonRedisSerializer<>(AudioStreamNotifyDTO.class);
        receiveMessage.setSerializer(serializer);
        return receiveMessage;

    }

}
