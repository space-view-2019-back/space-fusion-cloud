package com.sf.schedule.job;

import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 示例任务调度 Handler
 * <p>
 * 使用方式：在 XXL-JOB Admin 中创建任务，配置 JobHandler = "方法上的 @XxlJob 注解值"
 * </p>
 *
 * @author space-fusion
 */
@Slf4j
@Component
public class SampleJobHandler {

    /**
     * 简单任务示例（无分片）
     * <p>
     * 使用方式：在 XXL-JOB Admin 中配置 JobHandler = "sampleJobHandler"
     * </p>
     */
    @XxlJob("sampleJobHandler")
    public void sampleJobHandler() {
        // 获取任务参数
        String param = XxlJobHelper.getJobParam();
        XxlJobHelper.log("执行简单任务，参数：{}", param);
        log.info("执行简单任务，参数：{}", param);

        try {
            // ========== 业务逻辑开始 ==========
            
            // TODO: 在这里编写你的业务逻辑
            
            // ========== 业务逻辑结束 ==========

            // 任务执行成功
            XxlJobHelper.handleSuccess("任务执行成功");
        } catch (Exception e) {
            log.error("任务执行失败", e);
            XxlJobHelper.log("任务执行失败：{}", e.getMessage());
            XxlJobHelper.handleFail("任务执行失败：" + e.getMessage());
        }
    }
}

