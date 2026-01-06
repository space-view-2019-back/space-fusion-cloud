package com.sf.schedule.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Configuration;
import tech.powerjob.worker.PowerJobSpringWorker;

/**
 * PowerJob 配置类
 * <p>
 * PowerJob 5.1.2 版本已支持 JDK 21 + Spring Boot 3
 * 使用 powerjob-worker-spring-boot-starter 会自动配置 PowerJobSpringWorker
 * </p>
 * 
 * @author system
 * @see PowerJobSpringWorker
 */
@Slf4j
@Configuration
public class PowerJobConfig {

    /**
     * PowerJob Worker 自动配置说明：
     * 
     * 1. 通过 powerjob-worker-spring-boot-starter 自动完成 Worker 的创建和启动
     * 2. 配置项在 application.yml 中通过 powerjob.worker.* 前缀设置
     * 3. 如需自定义配置，可以注入 PowerJobWorkerConfig 进行修改
     * 
     * 主要配置说明：
     * - app-name: 应用名称，需要在 PowerJob Server 控制台中注册
     * - server-address: PowerJob Server 地址
     * - protocol: 通信协议，推荐使用 HTTP
     * - store-strategy: 存储策略，DISK（磁盘）或 MEMORY（内存）
     */
}

