package com.sf.schedule.processor;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import tech.powerjob.worker.core.processor.ProcessResult;
import tech.powerjob.worker.core.processor.TaskContext;
import tech.powerjob.worker.core.processor.sdk.BasicProcessor;
import tech.powerjob.worker.log.OmsLogger;

/**
 * PowerJob 基础处理器示例
 * <p>
 * BasicProcessor 是最简单的处理器类型，适用于单机执行的任务。
 * 在 PowerJob Server 控制台创建任务时，处理器配置填写类的全限定名：
 * com.sf.schedule.processor.DemoBasicProcessor
 * </p>
 *
 * @author system
 */
@Slf4j
@Component
public class DemoBasicProcessor implements BasicProcessor {

    /**
     * 任务处理方法
     *
     * @param context 任务上下文，包含任务相关信息
     * @return 处理结果
     */
    @Override
    public ProcessResult process(TaskContext context) throws Exception {
        // 获取 PowerJob 在线日志（可在控制台实时查看）
        OmsLogger omsLogger = context.getOmsLogger();
        
        // 获取任务参数（在控制台任务配置中设置的 JobParams）
        String jobParams = context.getJobParams();
        
        // 获取实例参数（每次执行时可动态传入的参数）
        String instanceParams = context.getInstanceParams();
        
        // 获取任务ID
        Long jobId = context.getJobId();
        
        // 获取任务实例ID
        Long instanceId = context.getInstanceId();
        
        omsLogger.info("======== PowerJob BasicProcessor 任务开始执行 ========");
        omsLogger.info("任务ID: {}, 实例ID: {}", jobId, instanceId);
        omsLogger.info("任务参数: {}", jobParams);
        omsLogger.info("实例参数: {}", instanceParams);
        
        log.info("[DemoBasicProcessor] 任务开始执行, jobId={}, instanceId={}", jobId, instanceId);
        log.info("定时调用1111111111");
        try {
            // TODO: 在这里编写实际的业务逻辑
            // 示例：模拟业务处理
            processBusinessLogic(jobParams, omsLogger);
            
            omsLogger.info("======== PowerJob BasicProcessor 任务执行完成 ========");
            log.info("[DemoBasicProcessor] 任务执行完成, jobId={}, instanceId={}", jobId, instanceId);
            
            // 返回成功结果
            return new ProcessResult(true, "任务执行成功");
            
        } catch (Exception e) {
            omsLogger.error("任务执行失败: {}", e.getMessage());
            log.error("[DemoBasicProcessor] 任务执行失败, jobId={}, instanceId={}", jobId, instanceId, e);
            
            // 返回失败结果
            return new ProcessResult(false, "任务执行失败: " + e.getMessage());
        }
    }
    
    /**
     * 业务逻辑处理（示例）
     *
     * @param jobParams 任务参数
     * @param omsLogger 在线日志
     */
    private void processBusinessLogic(String jobParams, OmsLogger omsLogger) {
        // TODO: 实现具体的业务逻辑
        omsLogger.info("正在处理业务逻辑...");
        
        // 示例：根据参数执行不同操作
        if (jobParams != null && !jobParams.isEmpty()) {
            omsLogger.info("使用参数 [{}] 处理业务", jobParams);
        }
        
        omsLogger.info("业务逻辑处理完成");
    }
}

