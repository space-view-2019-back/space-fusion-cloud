package com.ht.cloud.netty.client;

import com.ht.cloud.constant.SatInfoGlobalConstant;
import com.ht.cloud.factory.netty.NettyHandlerFactory;
import com.ht.cloud.model.entity.BProviderTcp;
import com.ht.cloud.model.enums.ProviderTcpTypeEnum;
import com.ht.cloud.netty.decoder.MessageDecoder;
import com.ht.cloud.netty.handler.instruction.BaseInstructionHandler;
import com.ht.cloud.netty.handler.receive.DataTransmissionReceiveHandler;
import com.ht.cloud.netty.handler.receive.TelemetryReceiveHandler;
import com.ht.cloud.utils.ServiceUtil;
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
        pipeline.addLast(new IdleStateHandler(SatInfoGlobalConstant.PLAN_END_JUDGEMENT_TIME, 2, 0, TimeUnit.SECONDS));
        pipeline.addLast("encoder", new StringEncoder());
        pipeline.addLast("decoder", new MessageDecoder(client.getProviderTcp()));
        switch (client.getProviderTcp().getType()) {
            case RECEIVE_DATA_TRANS:
                BProviderTcp dataTransTcp = client.getProviderTcp();
                BProviderTcp receiveFrameTcp = ServiceUtil.instance.getProviderTcpService().getProviderTcp(dataTransTcp.getProviderId(), dataTransTcp.getTcpConfigs().getFirst().getSatelliteId(), ProviderTcpTypeEnum.RECEIVE_TELEMETRY);
                pipeline.addLast("handler", new DataTransmissionReceiveHandler(client, receiveFrameTcp));
                break;
            case SEND_INSTRUCTION:
                pipeline.addLast("handler", new BaseInstructionHandler(client));
                break;
            case RECEIVE_TELEMETRY:
                TelemetryReceiveHandler telReceiveHandler = new TelemetryReceiveHandler(client);
                NettyHandlerFactory.putClient(client.getProviderTcp(), ProviderTcpTypeEnum.RECEIVE_TELEMETRY, telReceiveHandler);
                pipeline.addLast("handler", telReceiveHandler);
                break;
        }
    }
}