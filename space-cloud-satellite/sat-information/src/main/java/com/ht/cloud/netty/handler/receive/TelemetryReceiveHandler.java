package com.ht.cloud.netty.handler.receive;

import com.ht.cloud.model.entity.BProviderTcp;
import com.ht.cloud.model.vo.NettyMessage;
import com.ht.cloud.netty.client.NettyClient;
import com.ht.cloud.netty.handler.BaseHandler;
import com.ht.cloud.netty.server.NettyServer;
import io.netty.channel.ChannelHandlerContext;
import io.netty.util.ReferenceCountUtil;
import lombok.extern.slf4j.Slf4j;

/**
 * @program: SatManager
 * @description: 京师一号遥测接收解析客户端
 * @author: JiachengLai
 * @create: 2020-01-14
 **/
@Slf4j
public class TelemetryReceiveHandler extends BaseHandler {

    public TelemetryReceiveHandler(NettyClient client) {
        super(client);
    }

    public TelemetryReceiveHandler(BProviderTcp providerTcp) {
        super(providerTcp);
    }

    @Override
    public void channelRead0(ChannelHandlerContext ctx, NettyMessage msg) {
        switch (msg.getTypeEnum()) {
            case HEARTBEAT:
            case SMALL_COMPARE:
            case DATA_TRANS:
            case ACK:
                return;
            default:
                break;
        }
        handlerReceiveData(msg);
        /* 释放资源 */
        ReferenceCountUtil.release(msg);
    }

}