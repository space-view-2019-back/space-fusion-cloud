package com.ht.mq.service;


import org.springframework.messaging.Message;

import java.util.List;


public interface IRocketMQService {
    void syncSendOrderly(String destination, Object data);

    void syncBatchSendOrderly(String destination, List<Object> dataList);

    void asyncSend(String destination, Object dara);

    void asyncSendOrderly(String destination, Object data);
}
