package com.ht.cloud.netty;

import com.ht.cloud.config.NettyProperties;
import io.netty.bootstrap.ServerBootstrap;
import io.netty.channel.ChannelFuture;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.ChannelOption;
import io.netty.channel.EventLoopGroup;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.SocketChannel;
import io.netty.channel.socket.nio.NioServerSocketChannel;
import io.netty.handler.logging.LogLevel;
import io.netty.handler.logging.LoggingHandler;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import javax.annotation.PreDestroy;

/**
 * Netty服务端
 * 用于接收GPS设备发送的HEX数据
 * 与SpringBoot集成，实现自动启动和优雅关闭
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class NettyServer implements CommandLineRunner {
    
    private final NettyProperties nettyProperties;
    private final ChannelInitializer<SocketChannel> channelInitializer;
    
    private EventLoopGroup bossGroup;
    private EventLoopGroup workerGroup;
    private ChannelFuture channelFuture;
    
    /**
     * SpringBoot启动后自动执行
     */
    @Override
    public void run(String... args) throws Exception {
        if (!nettyProperties.getEnabled()) {
            log.info("Netty服务器已禁用，跳过启动");
            return;
        }
        
        // 在新线程中启动Netty服务器，避免阻塞SpringBoot主线程
        new Thread(() -> {
            try {
                start();
            } catch (Exception e) {
                log.error("Netty服务器启动异常", e);
            }
        }, "netty-server-thread").start();
    }
    
    /**
     * 启动Netty服务器
     */
    private void start() throws InterruptedException {
        // Boss线程组，负责接收客户端连接
        bossGroup = new NioEventLoopGroup(nettyProperties.getBossThreads());
        // Worker线程组，负责处理网络I/O
        workerGroup = new NioEventLoopGroup(nettyProperties.getWorkerThreads());
        
        try {
            ServerBootstrap bootstrap = new ServerBootstrap();
            bootstrap.group(bossGroup, workerGroup)
                    .channel(NioServerSocketChannel.class)
                    .option(ChannelOption.SO_BACKLOG, nettyProperties.getSoBacklog())
                    .handler(new LoggingHandler(LogLevel.INFO))
                    .childHandler(channelInitializer)
                    .childOption(ChannelOption.SO_KEEPALIVE, nettyProperties.getSoKeepAlive());
            
            log.info("Netty服务端正在启动，监听端口: {}", nettyProperties.getPort());
            log.info("Boss线程数: {}, Worker线程数: {}", 
                    nettyProperties.getBossThreads(), 
                    nettyProperties.getWorkerThreads());
            
            // 绑定端口并同步等待
            channelFuture = bootstrap.bind(nettyProperties.getPort()).sync();
            
            log.info("Netty服务端启动成功！等待GPS设备连接...");
            
            // 等待服务器socket关闭
            channelFuture.channel().closeFuture().sync();
            
        } catch (Exception e) {
            log.error("Netty服务端启动失败", e);
            throw e;
        } finally {
            // 优雅关闭
            shutdown();
        }
    }
    
    /**
     * 优雅关闭Netty服务器
     * SpringBoot关闭时自动调用
     */
    @PreDestroy
    public void shutdown() {
        log.info("正在关闭Netty服务器...");
        
        try {
            if (channelFuture != null) {
                channelFuture.channel().close().sync();
            }
        } catch (InterruptedException e) {
            log.error("关闭Channel时发生异常", e);
            Thread.currentThread().interrupt();
        }
        
        if (workerGroup != null) {
            workerGroup.shutdownGracefully();
        }
        if (bossGroup != null) {
            bossGroup.shutdownGracefully();
        }
        
        log.info("Netty服务器已关闭");
    }
}

