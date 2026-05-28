package com.ht.cloud.utils.statistics;

import lombok.NoArgsConstructor;

import java.util.List;
import java.util.concurrent.locks.ReentrantLock;

/**
 * @program: sat-manager-cloud
 * @description: 数据值统计工具类（最大、最小、平均值）
 * @author: JiachengLai
 * @create: 2023-07-02
 **/

@NoArgsConstructor
public class ValueStatistics {
    /**
     * 计数
     */
    private int count;
    /**
     * 总数
     */
    private double total;
    /**
     * 最小值，默认为null
     */
    private Double minimum = null;
    /**
     * 最大值，默认为null
     */
    private Double maximum = null;
    /**
     * 平均值，默认为null
     */
    private Double average = null;
    /**
     * 锁对象，用于线程同步
     */
    private final ReentrantLock lock = new ReentrantLock();

    /**
     * 更新统计信息
     *
     * @param data 待更新的数据
     */
    public void update(double data) {
        lock.lock();
        try {
//            count++;
//            total += data;
            if (minimum == null || data < minimum) {
                minimum = data;
            }
            if (maximum == null || data > maximum) {
                maximum = data;
            }
//            average = total / count;
        } finally {
            lock.unlock();
        }
    }

    /**
     * 更新统计信息
     *
     * @param dataList 待更新的数据列表
     */
    public void update(List<Double> dataList) {
        lock.lock();
        try {
            dataList.forEach(this::update);
        } finally {
            lock.unlock();
        }
    }

    /**
     * 获取计数值
     *
     * @return 计数值
     */
    public int getCount() {
        lock.lock();
        try {
            return count;
        } finally {
            lock.unlock();
        }
    }

    /**
     * 获取总数值
     *
     * @return 总数值
     */
    public double getTotal() {
        lock.lock();
        try {
            return total;
        } finally {
            lock.unlock();
        }
    }

    /**
     * 获取最小值
     *
     * @return 最小值
     */
    public Double getMinimum() {
        lock.lock();
        try {
            return minimum;
        } finally {
            lock.unlock();
        }
    }

    /**
     * 获取最大值
     *
     * @return 最大值
     */
    public Double getMaximum() {
        lock.lock();
        try {
            return maximum;
        } finally {
            lock.unlock();
        }
    }

    /**
     * 获取平均值
     *
     * @return 平均值
     */
    public Double getAverage() {
        lock.lock();
        try {
            return average;
        } finally {
            lock.unlock();
        }
    }
}
