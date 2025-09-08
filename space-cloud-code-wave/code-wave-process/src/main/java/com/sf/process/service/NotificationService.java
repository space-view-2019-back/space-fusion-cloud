package com.sf.process.service;

import lombok.extern.slf4j.Slf4j;
import org.flowable.engine.delegate.DelegateExecution;
import org.flowable.engine.delegate.JavaDelegate;
import org.springframework.stereotype.Service;

/**
 * 抄送通知服务
 *
 * @author system
 * @since 2025-01-15
 */
@Slf4j
@Service
public class NotificationService implements JavaDelegate {

    @Override
    public void execute(DelegateExecution execution) {
        log.info("执行抄送通知，流程实例ID: {}", execution.getProcessInstanceId());
        
        // 这里可以实现具体的通知逻辑
        // 例如：发送钉钉消息、邮件通知等
        
        log.info("抄送通知执行完成");
    }
} 