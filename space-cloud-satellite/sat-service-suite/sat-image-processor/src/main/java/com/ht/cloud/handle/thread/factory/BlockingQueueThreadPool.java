package com.ht.cloud.handle.thread.factory;

import java.util.concurrent.*;


public class BlockingQueueThreadPool {

    private BlockingQueueThreadPool() {

    }

    // 主要是使用了 嵌套类可以访问外部类的静态属性和静态方法 的特性
    private static class Holder {

        private static ThreadPoolExecutor instance = new ThreadPoolExecutor(5, 5,
                0L, TimeUnit.MILLISECONDS,
                new LinkedBlockingQueue<Runnable>());

        private static ExecutorService block1 = Executors.newSingleThreadExecutor();

        private static ThreadPoolExecutor block10 = new ThreadPoolExecutor(10, 10,
                0L, TimeUnit.MILLISECONDS,
                new LinkedBlockingQueue<Runnable>());
    }

    public static ExecutorService getInstance() {
        return Holder.instance;
    }

    public static ExecutorService getBlock1() {
        return Holder.block1;
    }

    public static ExecutorService getBlock10() {
        return Holder.block10;
    }
}
