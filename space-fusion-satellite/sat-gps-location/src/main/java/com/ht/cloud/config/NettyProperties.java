package com.ht.cloud.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Netty服务器配置属性
 */
@Data
@Component
@ConfigurationProperties(prefix = "netty.server")
public class NettyProperties {
    
    /**
     * Netty服务器端口
     */
    private Integer port = 8888;
    
    /**
     * Boss线程数
     */
    private Integer bossThreads = 1;
    
    /**
     * Worker线程数（默认为CPU核心数*2）
     */
    private Integer workerThreads = Runtime.getRuntime().availableProcessors() * 2;
    
    /**
     * SO_BACKLOG参数
     */
    private Integer soBacklog = 128;
    
    /**
     * SO_KEEPALIVE参数
     */
    private Boolean soKeepAlive = true;
    
    /**
     * 是否启用Netty服务器
     */
    private Boolean enabled = true;
}

