package com.sf.core.utils;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/**
 * @program: sat_manager
 * @description: 线程工具类
 * @author: JiachengLai
 * @create: 2020-09-04
 **/

public class ThreadUtil extends cn.hutool.core.thread.ThreadUtil {
    public static void safeAwait(CountDownLatch latch) {
        try {
            latch.await();
        } catch (InterruptedException e) {
            e.printStackTrace();
        }
    }

    public static void safeAwait(CountDownLatch latch, long timeout, TimeUnit unit) {
        try {
            latch.await(timeout, unit);
        } catch (InterruptedException e) {
            e.printStackTrace();
        }
    }
}