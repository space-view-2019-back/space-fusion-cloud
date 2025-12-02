package com.sf.schedule.job;

import com.sf.schedule.service.IBScheduleMessageTaskService;
import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 消息调度任务 Handler
 * <p>
 * 最佳实践：
 * <ul>
 *   <li>使用 XxlJobHelper.log() 记录任务执行日志（可在 Admin 控制台查看）</li>
 *   <li>使用 try-catch 包裹业务逻辑，确保异常被正确处理</li>
 *   <li>使用 handleSuccess/handleFail 明确返回任务执行结果</li>
 * </ul>
 * </p>
 *
 * @author space-fusion
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ScheduleMessageJobHandler {

    private final IBScheduleMessageTaskService scheduleMessageTaskService;

    /**
     * 消息调度任务
     * <p>
     * 使用方式：在 XXL-JOB Admin 中配置 JobHandler = "scheduleMessageJobHandler"
     * </p>
     */
    @XxlJob("scheduleMessageJobHandler")
    public void scheduleMessageJobHandler() {
        // 任务日志（可在 XXL-JOB Admin 控制台查看）
        XxlJobHelper.log(">>>>>>>>>>> 消息调度任务开始执行");

        // 获取任务参数（可选）
        String param = XxlJobHelper.getJobParam();
        XxlJobHelper.log("任务参数：{}", param);

        long startTime = System.currentTimeMillis();
        int successCount = 0;
        int failCount = 0;

        log.info("开始执行哈哈哈哈哈哈哈哈");

        try {
            // ========== 业务逻辑开始 ==========

            // 1. 查询待处理的数据
            // List<BScheduleMessageTask> taskList = scheduleMessageTaskService.listPendingTasks();

            // 2. 遍历处理
            // for (BScheduleMessageTask task : taskList) {
            //     try {
            //         // 处理单条任务
            //         processTask(task);
            //         successCount++;
            //     } catch (Exception e) {
            //         failCount++;
            //         XxlJobHelper.log("处理任务[{}]失败：{}", task.getId(), e.getMessage());
            //     }
            // }

            // ========== 业务逻辑结束 ==========

            long costTime = System.currentTimeMillis() - startTime;
            String resultMsg = String.format("任务执行完成，耗时：%dms，成功：%d，失败：%d",
                    costTime, successCount, failCount);
            XxlJobHelper.log(resultMsg);
            log.info(resultMsg);

            if (failCount > 0) {
                XxlJobHelper.handleFail(resultMsg);
            } else {
                XxlJobHelper.handleSuccess(resultMsg);
            }

        } catch (Exception e) {
            log.error("消息调度任务执行异常", e);
            XxlJobHelper.log("任务执行异常：{}", e.getMessage());
            XxlJobHelper.handleFail("任务执行异常：" + e.getMessage());
        }
    }
}

