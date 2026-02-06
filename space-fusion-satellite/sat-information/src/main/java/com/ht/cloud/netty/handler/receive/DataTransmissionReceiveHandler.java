package com.ht.cloud.netty.handler.receive;

import cn.hutool.core.collection.CollectionUtil;
import com.ht.cloud.factory.netty.NettyHandlerFactory;
import com.ht.cloud.model.bo.DataTransmissionMessageBO;
import com.ht.cloud.model.entity.BProviderTcp;
import com.ht.cloud.model.enums.InformationTypeEnum;
import com.ht.cloud.model.enums.ProviderTcpTypeEnum;
import com.ht.cloud.model.vo.NettyMessage;
import com.ht.cloud.netty.client.NettyClient;
import com.ht.cloud.netty.handler.BaseHandler;
import com.sf.core.utils.RegexUtil;
import io.netty.channel.ChannelHandlerContext;
import io.netty.util.ReferenceCountUtil;
import lombok.extern.slf4j.Slf4j;

import java.util.List;

/**
 * @program: SatManager
 * @description: 京师一号遥测接收解析客户端
 * @author: JiachengLai
 * @create: 2020-01-14
 **/
@Slf4j
public class DataTransmissionReceiveHandler extends BaseHandler {

    private TelemetryReceiveHandler telemetryReceiveHandler;

    public DataTransmissionReceiveHandler(NettyClient client) {
        super(client);
        try{
            this.telemetryReceiveHandler = NettyHandlerFactory.getClient(client.getProviderTcp().getProviderId(), client.getProviderTcp().getLastSatellite().getId(), ProviderTcpTypeEnum.RECEIVE_TELEMETRY);
        } catch (Exception e) {
           log.error("{}#卫星未配置【遥测接收】",client.getProviderTcp().getId());
        }
    }

    @Override
    protected void channelRead0(ChannelHandlerContext ctx, NettyMessage msg) {
        if (InformationTypeEnum.DATA_TRANS.equals(msg.getTypeEnum())
                && CollectionUtil.isNotEmpty(msg.getTransDatas())) {
            handleDataTrans(ctx, msg);
        }
        /* 释放资源 */
        ReferenceCountUtil.release(msg);
    }

    private void handleDataTrans(ChannelHandlerContext ctx, NettyMessage msg) {
        handlerReceiveData(msg);
        /* 随路遥测推送 */
        List<DataTransmissionMessageBO> transDataList = msg.getTransDatas();
        if (CollectionUtil.isNotEmpty(transDataList)) {
            String frameRegex = msg.getSatellite().getRegularFrameParseConfig().getFrameRegex();
            transDataList.stream()
                .forEach(item -> {
                    RegexUtil.getAll(frameRegex,item.getFrame()).forEach(telemetryItem->{
                        log.info("【{}】@ 随路遥测 {} ", msg.getSatellite().getCnName(), telemetryItem);
                        telemetryReceiveHandler.channelRead0(ctx, new NettyMessage(InformationTypeEnum.TELEMETRY, msg.getSendSrc(), telemetryItem, msg.getSatellite()));
                    });
                });
        }
    }

}