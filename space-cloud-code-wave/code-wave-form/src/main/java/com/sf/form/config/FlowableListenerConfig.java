package com.sf.form.config;

import com.sf.form.listener.GlobalFlowableEventListener;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.flowable.common.engine.api.delegate.event.FlowableEventDispatcher;
import org.flowable.engine.ProcessEngine;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Flowable 全局监听器配置
 * 注册全局事件监听器，监听所有 Flowable 引擎事件
 * 
 * @author system
 * @since 2025-01-01
 */
@Slf4j
@Configuration
@RequiredArgsConstructor
public class FlowableListenerConfig {

    private final GlobalFlowableEventListener globalFlowableEventListener;

    /**
     * 配置全局监听器
     * 在应用启动时注册全局事件监听器
     */
    @Bean
    public CommandLineRunner configureGlobalListeners(ProcessEngine processEngine) {
        return new CommandLineRunner() {
            @Override
            public void run(String... args) throws Exception {
                log.info("开始配置 Flowable 全局监听器...");
                
                // 注册全局事件监听器
                FlowableEventDispatcher eventDispatcher = processEngine.getProcessEngineConfiguration().getEventDispatcher();
                eventDispatcher.addEventListener(globalFlowableEventListener);
                
                log.info("Flowable 全局监听器配置完成");
            }
        };
    }

}
