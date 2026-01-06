package com.sf.schedule.processor;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import tech.powerjob.worker.core.processor.ProcessResult;
import tech.powerjob.worker.core.processor.TaskContext;
import tech.powerjob.worker.core.processor.TaskResult;
import tech.powerjob.worker.core.processor.sdk.MapReduceProcessor;
import tech.powerjob.worker.log.OmsLogger;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * PowerJob MapReduce 处理器示例
 * <p>
 * MapReduceProcessor 用于分布式计算场景，可以将大任务拆分成多个子任务，
 * 分发到多个 Worker 节点并行执行，最后汇总结果。
 * 适用于：
 * - 大批量数据处理
 * - 分布式计算
 * - 并行任务执行
 * </p>
 * <p>
 * 在 PowerJob Server 控制台创建任务时：
 * - 执行类型选择：MapReduce
 * - 处理器配置填写类的全限定名：com.sf.schedule.processor.DemoMapReduceProcessor
 * </p>
 *
 * @author system
 */
@Slf4j
@Component
public class DemoMapReduceProcessor implements MapReduceProcessor {

    /**
     * 子任务数据对象
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SubTask implements Serializable {
        private Long id;
        private String data;
        private Integer batchIndex;
    }

    @Override
    public ProcessResult process(TaskContext context) throws Exception {
        OmsLogger omsLogger = context.getOmsLogger();
        
        // 判断是否为根任务（Root Task）
        if (isRootTask()) {
            // 根任务：负责拆分子任务
            return processRootTask(context, omsLogger);
        } else {
            // 子任务：执行具体的业务逻辑
            return processSubTask(context, omsLogger);
        }
    }

    /**
     * 处理根任务（拆分子任务）
     */
    private ProcessResult processRootTask(TaskContext context, OmsLogger omsLogger) {
        omsLogger.info("======== MapReduce 根任务开始 ========");
        log.info("[DemoMapReduceProcessor] 根任务开始, jobId={}", context.getJobId());
        
        try {
            // 获取任务参数
            String jobParams = context.getJobParams();
            omsLogger.info("任务参数: {}", jobParams);
            
            // TODO: 根据业务需求获取需要处理的数据
            // 示例：模拟获取需要处理的数据列表
            List<SubTask> allTasks = generateSubTasks(jobParams);
            
            // 设置批次大小
            int batchSize = 100;
            List<List<SubTask>> batches = partition(allTasks, batchSize);
            
            omsLogger.info("共 {} 条数据，拆分为 {} 个批次", allTasks.size(), batches.size());
            
            // 将子任务分发出去
            map(batches, "BATCH_PROCESS");
            
            omsLogger.info("子任务分发完成，等待执行结果...");
            return new ProcessResult(true, "子任务分发成功");
            
        } catch (Exception e) {
            omsLogger.error("根任务执行失败: {}", e.getMessage());
            log.error("[DemoMapReduceProcessor] 根任务执行失败", e);
            return new ProcessResult(false, "根任务执行失败: " + e.getMessage());
        }
    }

    /**
     * 处理子任务
     */
    private ProcessResult processSubTask(TaskContext context, OmsLogger omsLogger) {
        String taskName = context.getTaskName();
        omsLogger.info("[{}] 子任务开始执行", taskName);
        
        try {
            // 获取子任务数据
            Object subTask = context.getSubTask();
            if (subTask == null) {
                return new ProcessResult(false, "子任务数据为空");
            }
            
            // 反序列化子任务数据
            @SuppressWarnings("unchecked")
            List<SubTask> tasks = (List<SubTask>) subTask;
            
            omsLogger.info("[{}] 本批次共 {} 条数据需要处理", taskName, tasks.size());
            
            int successCount = 0;
            int failCount = 0;
            
            // 处理每条数据
            for (SubTask task : tasks) {
                try {
                    // TODO: 实现具体的业务处理逻辑
                    processOneTask(task, omsLogger);
                    successCount++;
                } catch (Exception e) {
                    failCount++;
                    omsLogger.warn("处理数据 {} 失败: {}", task.getId(), e.getMessage());
                }
            }
            
            String resultMsg = String.format("处理完成: 成功=%d, 失败=%d", successCount, failCount);
            omsLogger.info("[{}] {}", taskName, resultMsg);
            
            return new ProcessResult(true, resultMsg);
            
        } catch (Exception e) {
            omsLogger.error("[{}] 子任务执行失败: {}", taskName, e.getMessage());
            log.error("[DemoMapReduceProcessor] 子任务执行失败", e);
            return new ProcessResult(false, "子任务执行失败: " + e.getMessage());
        }
    }

    /**
     * Reduce 阶段：汇总所有子任务的执行结果
     */
    @Override
    public ProcessResult reduce(TaskContext context, List<TaskResult> taskResults) {
        OmsLogger omsLogger = context.getOmsLogger();
        omsLogger.info("======== MapReduce Reduce 阶段 ========");
        
        // 统计执行结果
        long successCount = taskResults.stream()
                .filter(TaskResult::isSuccess)
                .count();
        long failCount = taskResults.size() - successCount;
        
        omsLogger.info("所有子任务执行完成，成功: {}, 失败: {}", successCount, failCount);
        log.info("[DemoMapReduceProcessor] Reduce 完成，成功: {}, 失败: {}", successCount, failCount);
        
        // 返回最终结果
        if (failCount == 0) {
            return new ProcessResult(true, "MapReduce 任务全部执行成功");
        } else {
            return new ProcessResult(true, String.format("MapReduce 任务完成，成功: %d, 失败: %d", successCount, failCount));
        }
    }
    
    /**
     * 生成子任务数据（示例）
     */
    private List<SubTask> generateSubTasks(String jobParams) {
        // TODO: 根据实际业务逻辑获取需要处理的数据
        List<SubTask> tasks = new ArrayList<>();
        
        // 示例：生成 1000 条模拟数据
        int totalCount = 1000;
        for (int i = 0; i < totalCount; i++) {
            tasks.add(new SubTask((long) i, "数据_" + i, i / 100));
        }
        
        return tasks;
    }
    
    /**
     * 处理单条数据（示例）
     */
    private void processOneTask(SubTask task, OmsLogger omsLogger) {
        // TODO: 实现具体的业务处理逻辑
        // 示例：模拟处理耗时
        omsLogger.debug("处理数据: id={}, data={}", task.getId(), task.getData());
    }
    
    /**
     * 将列表分割成多个批次
     */
    private <T> List<List<T>> partition(List<T> list, int batchSize) {
        List<List<T>> batches = new ArrayList<>();
        for (int i = 0; i < list.size(); i += batchSize) {
            batches.add(new ArrayList<>(list.subList(i, Math.min(i + batchSize, list.size()))));
        }
        return batches;
    }
}

