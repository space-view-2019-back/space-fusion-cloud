package com.ht.cloud.config;

import com.ht.cloud.netty.HexDataDecoder;
import com.ht.cloud.netty.NettyServerHandler;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.socket.SocketChannel;
import io.netty.handler.timeout.IdleStateHandler;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.TimeUnit;

/**
 * Netty配置类
 */
@Slf4j
@Configuration
@RequiredArgsConstructor
public class NettyConfig {
    
    /**
     * 创建Channel初始化器
     * 使用Spring Bean注入Handler，这样Handler就可以使用Spring的依赖注入
     */
    @Bean
    public ChannelInitializer<SocketChannel> channelInitializer(NettyServerHandler nettyServerHandler) {
        return new ChannelInitializer<SocketChannel>() {
            @Override
            protected void initChannel(SocketChannel ch) throws Exception {
                // 空闲状态处理器：读超时、写超时、读写超时（秒）
                ch.pipeline().addLast(new IdleStateHandler(180, 0, 0, TimeUnit.SECONDS));
                
                // HEX数据解码器
                ch.pipeline().addLast(new HexDataDecoder());
                
                // 业务处理器（Spring管理的Bean）
                ch.pipeline().addLast(nettyServerHandler);
            }
        };
    }
    
    /**
     * 创建NettyServerHandler Bean
     * 这样就可以在Handler中注入其他Spring组件
     */
    @Bean
    public NettyServerHandler nettyServerHandler() {
        return new NettyServerHandler();
    }
}

