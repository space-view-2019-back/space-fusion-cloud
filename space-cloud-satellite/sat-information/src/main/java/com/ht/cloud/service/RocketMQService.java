package com.ht.cloud.service;

public interface RocketMQService {

    /**
     * 异步推送消息到MQ消息队列
     *
     * @param destination 渠道
     * @param message     消息对象
     */
    void asyncSend(String destination, Object message);

    /**
     * @param destination 渠道
     * @param message     消息对象
     */
    void asyncSendOrderly(String destination, Object message);

    /**
     * 异步有序推送消息到MQ消息队列
     *
     * @param destination 渠道
     * @param message     消息对象
     */
    void syncSendOrderly(String destination, Object message);
}
