package com.sf.core.utils;

import lombok.extern.slf4j.Slf4j;

/**
 * @program: sat-manager-cloud
 * @description: 系统工具类（用于获取cpu、内存、磁盘空间等信息）
 * @author: JiachengLai
 * @create: 2023-10-09
 **/
@Slf4j
public class SystemUtil {
    /**
     * 获取当前计算机的可用处理器核心数。
     *
     * @return 可用处理器核心数
     */
    public static int getAvailableProcessors() {
        int processors = Runtime.getRuntime().availableProcessors();
        if (processors == 0) {
            log.error("无法获取当前环境可用处理器核心数！启用16线程！");
            return 16;
        } else if (processors < 16) {
            log.error("无法获取当前环境可用处理器核心数{}小于16！默认使用16线程！", processors);
            return 16;
        }
        return processors;
    }
}
