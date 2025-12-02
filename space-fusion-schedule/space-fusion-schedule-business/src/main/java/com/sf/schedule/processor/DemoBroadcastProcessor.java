package com.sf.schedule.processor;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import tech.powerjob.worker.core.processor.ProcessResult;
import tech.powerjob.worker.core.processor.TaskContext;
import tech.powerjob.worker.core.processor.TaskResult;
import tech.powerjob.worker.core.processor.sdk.BroadcastProcessor;
import tech.powerjob.worker.log.OmsLogger;

import java.util.List;

/**
 * PowerJob 广播处理器示例
 * <p>
 * BroadcastProcessor 用于在所有 Worker 节点上同时执行任务，
 * 适用于需要在集群所有机器上执行的场景，如：
 * - 清理本地日志文件
 * - 刷新本地缓存
 * - 同步配置文件
 * </p>
 * <p>
 * 在 PowerJob Server 控制台创建任务时：
 * - 执行类型选择：广播执行
 * - 处理器配置填写类的全限定名：com.sf.schedule.processor.DemoBroadcastProcessor
 * </p>
 *
 * @author system
 */
@Slf4j
@Component
public class DemoBroadcastProcessor implements BroadcastProcessor {

    /**
     * 在所有节点广播执行前调用（仅在主节点执行一次）
     *
     * @param context 任务上下文
     * @return 处理结果，返回 false 将终止整个任务
     */
    @Override
    public ProcessResult preProcess(TaskContext context) {
        OmsLogger omsLogger = context.getOmsLogger();
        omsLogger.info("[预处理] 广播任务开始，准备在所有节点执行...");
        log.info("[DemoBroadcastProcessor] 广播任务预处理，jobId={}", context.getJobId());
        
        // 可以在这里进行一些预处理操作，如参数验证等
        return new ProcessResult(true, "预处理完成");
    }

    /**
     * 在所有节点上执行的主要业务逻辑
     *
     * @param context 任务上下文
     * @return 处理结果
     */
    @Override
    public ProcessResult process(TaskContext context) throws Exception {
        OmsLogger omsLogger = context.getOmsLogger();
        String jobParams = context.getJobParams();
        // 使用实例ID和任务ID作为标识
        String taskIdentifier = "job-" + context.getJobId() + "-instance-" + context.getInstanceId();
        
        omsLogger.info("[{}] 正在执行广播任务, 参数: {}", taskIdentifier, jobParams);
        log.info("[DemoBroadcastProcessor] 节点 {} 正在执行广播任务", taskIdentifier);
        
        try {
            // TODO: 在这里编写需要在每个节点上执行的业务逻辑
            // 示例：清理本地日志
            cleanLocalLogs(omsLogger, taskIdentifier, jobParams);
            
            omsLogger.info("[{}] 广播任务执行完成", taskIdentifier);
            return new ProcessResult(true, taskIdentifier + " 执行成功");
            
        } catch (Exception e) {
            omsLogger.error("[{}] 广播任务执行失败: {}", taskIdentifier, e.getMessage());
            log.error("[DemoBroadcastProcessor] 节点 {} 执行失败", taskIdentifier, e);
            return new ProcessResult(false, taskIdentifier + " 执行失败: " + e.getMessage());
        }
    }

    /**
     * 在所有节点广播执行后调用（仅在主节点执行一次）
     *
     * @param context     任务上下文
     * @param taskResults 所有节点的执行结果
     * @return 最终处理结果
     */
    @Override
    public ProcessResult postProcess(TaskContext context, List<TaskResult> taskResults) {
        OmsLogger omsLogger = context.getOmsLogger();
        
        // 统计执行结果
        long successCount = taskResults.stream()
                .filter(TaskResult::isSuccess)
                .count();
        long failCount = taskResults.size() - successCount;
        
        omsLogger.info("[后处理] 广播任务完成，成功: {}, 失败: {}", successCount, failCount);
        log.info("[DemoBroadcastProcessor] 广播任务后处理完成，成功: {}, 失败: {}", successCount, failCount);
        
        // 根据执行结果返回最终状态
        if (failCount == 0) {
            return new ProcessResult(true, "所有节点执行成功");
        } else if (successCount == 0) {
            return new ProcessResult(false, "所有节点执行失败");
        } else {
            return new ProcessResult(true, String.format("部分成功: %d/%d", successCount, taskResults.size()));
        }
    }
    
    /**
     * 清理本地日志（示例）
     *
     * @param omsLogger      在线日志
     * @param taskIdentifier 任务标识
     * @param jobParams      任务参数
     */
    private void cleanLocalLogs(OmsLogger omsLogger, String taskIdentifier, String jobParams) {
        // TODO: 实现具体的清理逻辑，可以根据 jobParams 决定清理策略
        omsLogger.info("[{}] 模拟清理本地日志, 参数: {}", taskIdentifier, jobParams);
    }
}

