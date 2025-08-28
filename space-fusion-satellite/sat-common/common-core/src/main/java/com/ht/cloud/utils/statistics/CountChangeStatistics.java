package com.ht.cloud.utils.statistics;

import lombok.extern.slf4j.Slf4j;

import java.util.concurrent.locks.ReentrantLock;

/**
 * @program: sat-manager-cloud
 * @description: 模加值变化统计类
 * @author: JiachengLai
 * @create: 2023-07-02
 **/

@Slf4j
public class CountChangeStatistics {
    /**
     * 上一次的计数值
     */
    private Long previousValue = null;
    /**
     * 累计变化量
     */
    private long total;
    /**
     * 模值（计数范围）
     */
    private final long modulus;
    /**
     * 用于线程同步的锁对象
     */
    private final ReentrantLock lock = new ReentrantLock();

    public CountChangeStatistics(int modulus) {
        this.modulus = modulus;
    }

    /**
     * 更新计数并计算累计变化量
     *
     * @param newValue 新的计数值
     */
    public void update(long newValue) {
        lock.lock(); // 获取锁
        if (previousValue == null) {
            previousValue = newValue;
            log.info("{null}->{}，首值已被记录！", newValue);
            return;
        }
        try {
            long diff = (newValue - previousValue + modulus) % modulus;

            if (diff > 0) {
                total += diff;
            } else if (diff < 0) {
                total += modulus - previousValue - 1;
            }
//            log.info("{}->{}，差值为:{},累计总变化量:{}", this.previousValue, newValue, diff, total);
            previousValue = newValue;
        } finally {
            lock.unlock(); // 释放锁
        }
    }

    /**
     * 获取累计变化量
     *
     * @return 累计变化量
     */
    public long getTotal() {
        lock.lock(); // 获取锁
        try {
            return total;
        } finally {
            lock.unlock(); // 释放锁
        }
    }

    /**
     * 获取模值（计数范围）
     *
     * @return 模值
     */
    public long getModulus() {
        return modulus;
    }

    public static void main(String[] args) {
        CountChangeStatistics statistics = new CountChangeStatistics(16);
        statistics.update(0);
        statistics.update(1);
        statistics.update(3);
        statistics.update(10);
        statistics.update(15);
        statistics.update(0);
        statistics.update(1);
        System.out.println(statistics.getTotal());
    }
}
