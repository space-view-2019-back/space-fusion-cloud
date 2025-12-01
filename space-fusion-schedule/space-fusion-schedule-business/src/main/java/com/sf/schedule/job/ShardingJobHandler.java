package com.sf.schedule.job;

import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 分片任务调度 Handler
 * <p>
 * 分片广播任务示例，适用于大数据量处理场景。
 * 路由策略选择：分片广播
 * </p>
 * <p>
 * 分片的优势：
 * <ul>
 *   <li>集群部署时，任务自动分配到不同节点并行执行</li>
 *   <li>单实例时也可以使用，分片参数为 (0, 1)，不影响业务逻辑</li>
 *   <li>方便后续扩展为集群模式，代码无需改动</li>
 * </ul>
 * </p>
 *
 * @author space-fusion
 */
@Slf4j
@Component
public class ShardingJobHandler {

    /**
     * 分片广播任务示例
     * <p>
     * 使用方式：在 XXL-JOB Admin 中配置 JobHandler = "shardingJobHandler"，路由策略选择 "分片广播"
     * </p>
     */
    @XxlJob("shardingJobHandler")
    public void shardingJobHandler() {
        // 获取分片参数
        int shardIndex = XxlJobHelper.getShardIndex();  // 当前分片序号（从0开始）
        int shardTotal = XxlJobHelper.getShardTotal();  // 总分片数

        XxlJobHelper.log("分片任务执行开始，当前分片序号：{}，总分片数：{}", shardIndex, shardTotal);
        log.info("分片任务执行开始，当前分片序号：{}，总分片数：{}", shardIndex, shardTotal);

        try {
            // ========== 业务逻辑开始 ==========
            
            // 方式一：根据分片参数从数据库查询数据
            // SQL 示例：SELECT id FROM table WHERE MOD(id, #{shardTotal}) = #{shardIndex}
            List<Long> dataIds = getDataIdsBySharding(shardIndex, shardTotal);
            
            int successCount = 0;
            int failCount = 0;
            
            for (Long dataId : dataIds) {
                try {
                    processData(dataId);
                    successCount++;
                } catch (Exception e) {
                    failCount++;
                    XxlJobHelper.log("处理数据[{}]失败：{}", dataId, e.getMessage());
                }
            }
            
            // 方式二：使用取模方式处理（适用于已知数据范围的场景）
            // for (int i = 0; i < totalCount; i++) {
            //     if (i % shardTotal == shardIndex) {
            //         processData(i);
            //     }
            // }
            
            // ========== 业务逻辑结束 ==========

            String resultMsg = String.format("分片任务执行完成，处理数据量：%d，成功：%d，失败：%d",
                    dataIds.size(), successCount, failCount);
            XxlJobHelper.log(resultMsg);
            
            if (failCount > 0) {
                XxlJobHelper.handleFail(resultMsg);
            } else {
                XxlJobHelper.handleSuccess(resultMsg);
            }
        } catch (Exception e) {
            log.error("分片任务执行失败", e);
            XxlJobHelper.log("分片任务执行失败：{}", e.getMessage());
            XxlJobHelper.handleFail("分片任务执行失败：" + e.getMessage());
        }
    }

    /**
     * 根据分片参数查询数据（推荐方式：数据库层面分片）
     * <p>
     * SQL 示例：SELECT id FROM table WHERE MOD(id, #{shardTotal}) = #{shardIndex}
     * </p>
     *
     * @param shardIndex 当前分片序号
     * @param shardTotal 总分片数
     * @return 属于当前分片的数据ID列表
     */
    private List<Long> getDataIdsBySharding(int shardIndex, int shardTotal) {
        // TODO: 从数据库查询属于当前分片的数据
        // return dataMapper.selectBySharding(shardIndex, shardTotal);
        return List.of();
    }

    /**
     * 处理单条数据
     *
     * @param dataId 数据ID
     */
    private void processData(Long dataId) {
        // TODO: 处理单条数据的业务逻辑
        log.info("处理数据ID：{}", dataId);
    }
}

