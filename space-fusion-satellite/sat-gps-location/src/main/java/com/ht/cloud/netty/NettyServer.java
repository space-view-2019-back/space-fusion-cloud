package com.ht.cloud.netty;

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
import lombok.extern.slf4j.Slf4j;

/**
 * Netty服务端
 * 用于接收GPS设备发送的HEX数据
 */
@Slf4j
public class NettyServer {
    
    private final int port;
    
    public NettyServer(int port) {
        this.port = port;
    }
    
    public void start() {
        // Boss线程组，负责接收客户端连接
        EventLoopGroup bossGroup = new NioEventLoopGroup(1);
        // Worker线程组，负责处理网络I/O
        EventLoopGroup workerGroup = new NioEventLoopGroup();
        
        try {
            ServerBootstrap bootstrap = new ServerBootstrap();
            bootstrap.group(bossGroup, workerGroup)
                    .channel(NioServerSocketChannel.class)
                    .option(ChannelOption.SO_BACKLOG, 128)
                    .handler(new LoggingHandler(LogLevel.INFO))
                    .childHandler(new ChannelInitializer<SocketChannel>() {
                        @Override
                        protected void initChannel(SocketChannel ch) throws Exception {
                            // 添加自定义解码器和处理器
                            ch.pipeline().addLast(new HexDataDecoder());
                            ch.pipeline().addLast(new NettyServerHandler());
                        }
                    })
                    .childOption(ChannelOption.SO_KEEPALIVE, true);
            
            log.info("Netty服务端启动，监听端口: {}", port);
            
            // 绑定端口并同步等待
            ChannelFuture future = bootstrap.bind(port).sync();
            
            log.info("Netty服务端启动成功，等待客户端连接...");
            
            // 等待服务器socket关闭
            future.channel().closeFuture().sync();
            
        } catch (Exception e) {
            log.error("Netty服务端启动失败", e);
        } finally {
            // 优雅关闭
            workerGroup.shutdownGracefully();
            bossGroup.shutdownGracefully();
            log.info("Netty服务端已关闭");
        }
    }
    
    public static void main(String[] args) {
        int port = 8080;
        if (args.length > 0) {
            try {
                port = Integer.parseInt(args[0]);
            } catch (NumberFormatException e) {
                log.error("端口参数错误，使用默认端口: 8888");
            }
        }
        
        new NettyServer(port).start();
    }
}

