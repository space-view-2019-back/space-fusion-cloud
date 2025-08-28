package com.ht.cloud.service;

public interface RocketMQService {

    void asyncSend(String destination, Object message);

}
