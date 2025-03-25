package com.sf.core.utils;

import cn.hutool.core.date.TimeInterval;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import lombok.extern.slf4j.Slf4j;

import java.time.Duration;

/**
 * @program: sat-manager-cloud
 * @description: 计时器工具类，支持多线程环境下标签的唯一区分
 * @author: JiachengLai
 * @create: 2023-07-30
 **/
@Slf4j
public class TimerUtil {
    /**
     * 定义一个缓存对象，用于存储计时器对象。
     * 使用 Caffeine 构建缓存，设置过期时间为10分钟。
     */
    public static Cache<String, TimeInterval> timerCache = Caffeine.newBuilder().expireAfterWrite(Duration.ofMinutes(10)).build();

    /**
     * 生成带线程信息的标签。
     * 使用 Thread.threadId() 来确保在虚拟线程环境中也能获得唯一的标识符。
     *
     * @param label 原始标签
     * @return 带线程信息的新标签
     */
    private static String generateThreadSpecificLabel(String label) {
        // 对于虚拟线程，Thread.getId() 总是返回相同ID，因此使用 Thread.currentThread().threadId() 作为标签的后缀
        return label + "-" + Thread.currentThread().threadId();
    }

    /**
     * 开始计时器，用于记录代码执行时间。在多线程环境下，每个线程的计时是独立的。
     *
     * @param label 标签，用于标识计时器
     */
    public static void begin(String label) {
        String threadSpecificLabel = generateThreadSpecificLabel(label);
        TimeInterval timer = DateUtil.timer(true);
        timer.start(threadSpecificLabel);
        timerCache.put(threadSpecificLabel, timer);
    }

    /**
     * 结束计时器，并打印耗时信息。在多线程环境下，每个线程的计时是独立的。
     *
     * @param label         标签，用于找到对应的计时器
     * @param humanReadable 是否以更易读的方式显示时间
     */
    public static void finish(String label, boolean humanReadable) {
        String threadSpecificLabel = generateThreadSpecificLabel(label);
        TimeInterval timer = timerCache.getIfPresent(threadSpecificLabel);
        if (timer == null) {
            return;
        }
        timerCache.invalidate(threadSpecificLabel);
        Double durationMs = DateUtil.nano2ms(timer.interval(threadSpecificLabel));
        String timeOutput = humanReadable ? formatTime(durationMs) : String.format("%.2f毫秒", durationMs);
        log.info("[{}]耗时：{}", label, timeOutput);
    }

    /**
     * 结束计时器，并打印耗时信息，默认显示毫秒值。
     *
     * @param label 标签，用于找到对应的计时器
     */
    public static void finish(String label) {
        finish(label, false);
    }

    /**
     * 根据标签自动开始或结束计时。如果是第一次调用，开始计时；如果是第二次调用，结束计时并输出耗时。在多线程环境下，保证每个线程的计时是独立的。
     *
     * @param label         标签，用于标识计时器
     * @param humanReadable 是否以更易读的方式显示时间
     */
    public static void timer(String label, boolean humanReadable) {
        String threadSpecificLabel = generateThreadSpecificLabel(label);
        TimeInterval timer = timerCache.getIfPresent(threadSpecificLabel);
        if (timer == null) {
            begin(label);
        } else {
            finish(label, humanReadable);
        }
    }

    /**
     * 根据标签自动开始或结束计时。默认显示毫秒值。
     *
     * @param label 标签，用于标识计时器
     */
    public static void timer(String label) {
        timer(label, false);
    }

    /**
     * 将毫秒值转换为易读的时间格式。
     *
     * @param durationMs 持续时间，单位为毫秒
     * @return 格式化后的时间字符串
     */
    private static String formatTime(Double durationMs) {
        if (durationMs < 1000) {
            return String.format("%.2f毫秒", durationMs);
        }
        long seconds = (long) (durationMs / 1000);
        long milliseconds = (long) (durationMs % 1000);
        if (seconds < 60) {
            return seconds + "秒" + milliseconds + "毫秒";
        }
        long minutes = seconds / 60;
        seconds = seconds % 60;
        return minutes + "分" + seconds + "秒" + milliseconds + "毫秒";
    }
}
