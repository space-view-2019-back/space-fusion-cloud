package com.sf.mq.service;


import org.springframework.messaging.Message;

import java.util.List;


public interface IRocketMQService {
    void syncSendOrderly(String destination, Object data);

    void syncBatchSendOrderly(String destination, List<?> dataList);

    void asyncSendOrderly(String destination, Object data);
}
