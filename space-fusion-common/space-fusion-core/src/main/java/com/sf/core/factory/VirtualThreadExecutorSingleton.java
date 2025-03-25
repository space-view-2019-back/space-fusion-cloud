package com.sf.core.factory;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * @program: sat-manager-cloud
 * @description: 虚拟线程池单例类
 * @author: JiachengLai
 * @create: 2024-08-30
 **/
public class VirtualThreadExecutorSingleton {
    private VirtualThreadExecutorSingleton() {
    }

    private static class Holder {
        private static final ExecutorService INSTANCE = Executors.newVirtualThreadPerTaskExecutor();
        // private static final ExecutorService INSTANCE = Executors.newCachedThreadPool();
    }

    public static ExecutorService getInstance() {
        return Holder.INSTANCE;
    }

    public static void shutdown() {
        Holder.INSTANCE.shutdown();
    }
}
