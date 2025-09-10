package com.sf.process.config;

import com.sf.process.listener.ProcessExecutionListener;
import com.sf.process.listener.ProcessTaskListener;
import lombok.RequiredArgsConstructor;
import org.flowable.engine.ProcessEngine;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Flowable 监听器配置
 * 注册任务监听器和执行监听器
 * 
 * 注意：由于 Flowable 监听器需要在 BPMN 文件中配置，
 * 这里提供的是配置说明和工具类
 * 
 * @author system
 * @since 2025-01-01
 */
@Configuration
@RequiredArgsConstructor
public class FlowableListenerConfig {

    private final ProcessTaskListener processTaskListener;
    private final ProcessExecutionListener processExecutionListener;

    /**
     * 配置流程引擎监听器
     * 在流程引擎启动后注册监听器
     */
    @Bean
    public ProcessEngineListenerRegistrar processEngineListenerRegistrar(ProcessEngine processEngine) {
        return new ProcessEngineListenerRegistrar(processEngine, processTaskListener, processExecutionListener);
    }

    /**
     * 流程引擎监听器注册器
     */
    public static class ProcessEngineListenerRegistrar {
        private final ProcessEngine processEngine;
        private final ProcessTaskListener processTaskListener;
        private final ProcessExecutionListener processExecutionListener;

        public ProcessEngineListenerRegistrar(ProcessEngine processEngine, 
                                            ProcessTaskListener processTaskListener, 
                                            ProcessExecutionListener processExecutionListener) {
            this.processEngine = processEngine;
            this.processTaskListener = processTaskListener;
            this.processExecutionListener = processExecutionListener;
        }

        /**
         * 注册监听器
         * 这个方法可以在应用启动时调用
         */
        public void registerListeners() {
            // 注意：Flowable 的监听器通常是在流程定义中配置的
            // 这里提供的是全局监听器的注册方式
            // 实际使用中，监听器应该在 BPMN 文件中配置，例如：
            // 
            // <userTask id="approvalTask" name="审批任务">
            //   <extensionElements>
            //     <flowable:taskListener event="create" class="com.sf.process.listener.ProcessTaskListener"/>
            //     <flowable:taskListener event="complete" class="com.sf.process.listener.ProcessTaskListener"/>
            //   </extensionElements>
            // </userTask>
            // 
            // <process id="approvalProcess">
            //   <extensionElements>
            //     <flowable:executionListener event="start" class="com.sf.process.listener.ProcessExecutionListener"/>
            //     <flowable:executionListener event="end" class="com.sf.process.listener.ProcessExecutionListener"/>
            //   </extensionElements>
            // </process>
        }
    }
}
