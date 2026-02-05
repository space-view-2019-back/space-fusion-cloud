package com.ht.cloud.netty.handler.instruction;

import com.ht.cloud.constant.SatRedisGlobalConstant;
import com.ht.cloud.factory.netty.NettyClientFactory;
import com.ht.cloud.model.entity.BProviderTcp;
import com.ht.cloud.model.enums.InformationTypeEnum;
import com.ht.cloud.model.enums.ProviderTcpTypeEnum;
import com.ht.cloud.model.vo.NettyMessage;
import com.ht.cloud.netty.client.NettyClient;
import com.ht.cloud.netty.handler.BaseHandler;
import com.ht.cloud.netty.server.NettyServer;
import com.ht.cloud.utils.ServiceUtil;
import io.netty.channel.ChannelHandlerContext;
import io.netty.util.ReferenceCountUtil;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class BaseInstructionHandler extends BaseHandler {

    private NettyServer server;

    public BaseInstructionHandler(NettyClient client) {
        super(client);
    }

    public BaseInstructionHandler(BProviderTcp providerTcp, NettyServer server) {
        super(providerTcp);
        this.server = server;
        NettyClientFactory.putClient(providerTcp, new NettyClient(providerTcp));
    }

    @Override
    protected void channelRead0(ChannelHandlerContext ctx, NettyMessage msg) {
        /*只处理指令应答*/
        if (InformationTypeEnum.ACK.equals(msg.getTypeEnum())) {
            client.stationAck(msg.isSuccessAck(), msg.getSatellite().getId());
        }
        /* 防内存泄露 手动释放 */
        ReferenceCountUtil.release(msg);
    }

    @Override
    protected void onReaderIdle(ChannelHandlerContext ctx) {
        // TCP直连，指令发送无响应，无心跳，不需要断线重连
        if (!getClient().getProviderFactory().getIsSourceData()) {
            ++this.timeCount;
            /* 一定时间内没收到消息 直接断线重连 */
            if (this.timeCount == 3 && !client.getProviderTcp().isServer()) {
                log.info("{}  断线重连", this.handlerDesc);
                // 从redis 里获取对于的值
                String checkKey = String.format(SatRedisGlobalConstant.STRING_SMC_INFORMATION_SERVER_LOG, this.handlerDesc);
                ServiceUtil.instance.getRedisService().set(checkKey, true);
                this.client.reconnect();
                this.timeCount = 0;
            }
        }
    }

    @Override
    protected void onAllIdle(ChannelHandlerContext ctx) {

    }

    @Override
    public void channelActive(ChannelHandlerContext ctx) throws Exception {
        if (client.getProviderTcp().isServer()
                && ProviderTcpTypeEnum.SEND_INSTRUCTION.equals(client.getProviderTcp().getType())) {
            String clientName = ctx.channel().remoteAddress().toString();
            log.info("{} 连接{} 指令发送", clientName, client.getProvider().getEnName());
            server.setChannel(clientName, ctx.channel());
            super.channelActive(ctx);
        }
    }
}