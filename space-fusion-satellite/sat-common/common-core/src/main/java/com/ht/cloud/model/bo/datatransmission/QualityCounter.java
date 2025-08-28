package com.ht.cloud.model.bo.datatransmission;

import java.util.concurrent.atomic.AtomicLong;

/**
 * @program: sat-manager-cloud-automatic-service
 * @description: 质量计数器
 * @author: JiachengLai
 * @create: 2022-08-14
 **/

public class QualityCounter {

    /**
     * 正确计数
     */
    private final AtomicLong rightCount;

    /**
     * 错误计数
     */
    private final AtomicLong errorCount;

    public QualityCounter() {
        this.rightCount = new AtomicLong(0);
        this.errorCount = new AtomicLong(0);
    }

    public Long countRight() {
        return this.rightCount.incrementAndGet();
    }

    public Long countError() {
        return this.errorCount.incrementAndGet();
    }

    public Long countRight(Long val) {
        return this.rightCount.addAndGet(val);
    }

    public Long countError(Long val) {
        return this.errorCount.addAndGet(val);
    }

    public Long getRightCount() {
        return rightCount.get();
    }

    public Long getErrorCount() {
        return errorCount.get();
    }

    public Long getTotalCount() {
        return rightCount.get() + errorCount.get();
    }
}
