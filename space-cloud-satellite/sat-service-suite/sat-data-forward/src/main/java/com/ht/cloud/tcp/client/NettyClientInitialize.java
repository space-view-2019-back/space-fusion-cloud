package com.ht.cloud.tcp.client;


import com.ht.cloud.tcp.client.receive.MessageDecoder;
import com.ht.cloud.tcp.client.receive.TelemetryReceiveHandler;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.ChannelPipeline;
import io.netty.channel.socket.SocketChannel;
import io.netty.handler.codec.string.StringEncoder;
import io.netty.handler.timeout.IdleStateHandler;

import java.util.concurrent.TimeUnit;

public class NettyClientInitialize extends ChannelInitializer<SocketChannel> {

    private NettyClient client;

    public NettyClientInitialize(NettyClient client) {
        this.client = client;
    }

    @Override
    protected void initChannel(SocketChannel socketChannel) {

        ChannelPipeline pipeline = socketChannel.pipeline();
        pipeline.addLast(new IdleStateHandler(10, 2, 0, TimeUnit.SECONDS));
        pipeline.addLast("encoder", new StringEncoder());
        pipeline.addLast("decoder", new MessageDecoder(client.getReceiveTcpConfig()));
        pipeline.addLast("handler", new TelemetryReceiveHandler(client));
    }

}