package com.ht.cloud.netty.client;

import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.constant.SatRedisGlobalConstant;
import com.ht.cloud.constant.SatRocketMQGlobalConstant;
import com.ht.cloud.constant.SatSystemGlobalConstant;
import com.ht.cloud.factory.netty.NettyClientFactory;
import com.ht.cloud.factory.netty.NettyServerFactory;
import com.ht.cloud.factory.provider.SatProvider;
import com.ht.cloud.model.bo.DingTalkMessage;
import com.ht.cloud.model.bo.InstructionData;
import com.ht.cloud.model.bo.InstructionTcpSendMessage;
import com.ht.cloud.model.bo.TelemetryInfo;
import com.ht.cloud.model.entity.*;
import com.ht.cloud.model.enums.DingTalkLogEnum;
import com.ht.cloud.model.enums.InstructionTypeEnum;
import com.ht.cloud.utils.ServiceUtil;
import com.sf.core.utils.AESUtil;
import com.sf.core.utils.HexUtil;
import com.sf.core.utils.StrUtil;
import com.sf.core.utils.ThreadUtil;
import io.netty.bootstrap.Bootstrap;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.*;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.nio.NioSocketChannel;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDateTime;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

/**
 * @program: SatManager
 * @description:
 * @author: JiachengLai
 * @create: 2020-01-14
 **/
@Slf4j
@Getter
public class NettyClient {

    private Channel channel;
    private Bootstrap bootstrap;
    private ChannelHandler handler;
    private EventLoopGroup workerGroup;
    private String clientDesc;

    /**
     * 构造这个是为了生成【链路监视】等信息
     */
    private SatProvider providerFactory = null;

    private BProvider provider;

    private BProviderTcp providerTcp;

    private boolean isConnectInterrupted = false;
    private int connectFailTimes = 0;
    private int connectDelayTimes = 1;
    /*  分钟*秒数 */
    private int connectFailMaxTimes = 5 * 60 * 10;

    // 链路保持信息日志
    private TelemetryInfo tcpReceive;

    public NettyClient(BProviderTcp providerTcp) {
        this.provider = ServiceUtil.instance.getProviderMap().get(providerTcp.getProviderId());
        providerTcp.setProvider(provider);
        this.providerTcp = providerTcp;
        String satelliteSet = StrUtil.join(",", providerTcp.getTcpConfigs().stream().map(RTcpConfig::getSatelliteCode).toList());
        this.clientDesc = provider.getName().concat("==>>").concat(satelliteSet).concat("#").concat(providerTcp.getType().getDesc());
        tcpReceive = new TelemetryInfo(provider.getName());
        providerFactory = new SatProvider(providerTcp, Boolean.FALSE);
        log.info("创建Client>>>>>>> {}", this.clientDesc);
    }

    public void connect() {
        setHandler(new NettyClientInitialize(this));
        this.workerGroup = new NioEventLoopGroup();
        try {
            bootstrap = new Bootstrap();
            bootstrap.option(ChannelOption.SO_KEEPALIVE, true).group(workerGroup).channel(NioSocketChannel.class).handler(handler);
            this.doConnect();
        } catch (Exception e) {
            log.error(clientDesc + "msg", e);
        }
    }

    public void close() {
        log.info("#{} {} 服务关闭", providerTcp.getId(), clientDesc);
        try {
            channel.close();
            channel.closeFuture();
            channel.eventLoop().shutdownGracefully();
            workerGroup.shutdownGracefully();
            if (!providerTcp.isServer() && !channel.isActive()) {
                NettyClientFactory.removeClient(providerTcp);
                // 清理掉正确的连接状态
                ServiceUtil.instance.getRedisService().del(String.format(SatRedisGlobalConstant.HASH_SMC_INFORMATION_TCP_LINK_STATUS, providerTcp.getId()));
                ServiceUtil.instance.getTcpProviderMap().remove(providerTcp.getTcpDesc());
            }
        } catch (Exception e) {
            log.info(clientDesc + " 服务关闭 异常", e);
        }
    }


    /**
     * 先断线后重连
     */
    public void reconnect() {
        if (!providerTcp.isServer()) {
            /* 断线后自动会去调用 channelInactive 方法断线重连 */
            this.channel.disconnect();
        }
    }


    /**
     * 发送数据
     */
    public void sendData(String msg) {
        if (StrUtil.isBlank(msg)) {
            return;
        }
        ByteBuf buf = Unpooled.buffer();// netty需要用ByteBuf传输
        buf.writeBytes(HexUtil.hexToBytes(msg));
        channel.writeAndFlush(buf);
    }

    /**
     * 服务器连接与断线重连
     */
    public void doConnect() {
        if (channel != null && channel.isActive()) {
            return;
        }
        ChannelFuture channelFuture = bootstrap.connect(providerTcp.getHost(), providerTcp.getPort());
        channelFuture.addListener((ChannelFutureListener) futureListener -> {
            if (channelFuture.isSuccess()) {
                this.channel = futureListener.channel();
                log.debug("{} 脚本链接==>>>", clientDesc);
                this.onConnectSuccess();
            } else {
                log.debug("{}【服务器】连接失败，100毫秒后自动重连", clientDesc);
                this.onConnectFail();
                futureListener.channel().eventLoop().schedule(() -> this.doConnect(), connectDelayTimes, TimeUnit.SECONDS);
            }
        });
    }

    protected void onConnectSuccess() {
        /* 若为一定时间未收到消息程序自动与服务器断开重连则不提示消息 */
        String checkKey = String.format(SatRedisGlobalConstant.STRING_SMC_INFORMATION_SERVER_LOG, this.clientDesc);
        Object checkVal = ServiceUtil.instance.getRedisService().get(checkKey);
        if (null == checkVal || !Boolean.valueOf(checkVal.toString())) {
            String info = this.providerTcp.getId() + clientDesc + ",成功与服务器连接 " + this.providerTcp.getHost() + " : " + this.providerTcp.getPort();
            log.info(info);
        }
        ServiceUtil.instance.getRedisService().set(checkKey, false);
        // 连接失败后，再次重新连接成功，需要记录日志
        if (ObjectUtil.isNotNull(tcpReceive.getStartTime())) {
            tcpReceive.setEndTime(LocalDateTime.now());
            // 推送至日志MQ,清除信息
//            SServiceLog log = ServiceLogUtil.getLogInfo(ServiceLogTypeEnum.INFORMATION_TCP_LINK_RETENTION, tcpReceive,
//                    null, getProvider().getId());
//            ServiceUtil.instance.getRocketMQService().asyncSendOrderly(RocketMQGlobalConstant.TOPIC_SERVICE_LOG_MSG, log);
            tcpReceive.setEndTime(null);
            tcpReceive.setStartTime(null);
        }
        if (!providerTcp.isServer()) {
            ServiceUtil.instance.getRedisService().set(String.format(SatRedisGlobalConstant.HASH_SMC_INFORMATION_TCP_LINK_STATUS, providerTcp.getId()), "1");
            NettyClientFactory.putClient(providerTcp, this);
        }
        //
        this.isConnectInterrupted = false;
    }

    protected void onConnectFail() {
        connectFailTimes++;
        // 首次连接失败 或者连接次数超过最大次数，仍未连接成功，报警写日志
        if (!isConnectInterrupted || connectFailTimes > connectFailMaxTimes) {

            DingTalkMessage msg = new DingTalkMessage(SatSystemGlobalConstant.SYS_SATELLITE_ID, clientDesc, "温馨提示：" + clientDesc + "与服务器连接失败，服务器异常! ",
                    DingTalkLogEnum.SERVICE_DISCONNECT);
            ServiceUtil.instance.getRocketMQService().asyncSendOrderly(SatRocketMQGlobalConstant.TOPIC_DING_TALK_MSG.concat(String.valueOf(msg.getSatelliteId())), msg);
            connectFailTimes = 0;
            tcpReceive.setStartTime(LocalDateTime.now());
            log.info("##{} {} {}:{} 尝试连接次数{}", this.providerTcp.getId(), clientDesc, this.providerTcp.getHost(), this.providerTcp.getPort(), connectFailTimes);
            ServiceUtil.instance.getRedisService().del(String.format(SatRedisGlobalConstant.HASH_SMC_INFORMATION_TCP_LINK_STATUS, providerTcp.getId()));
        }
        this.isConnectInterrupted = true;
    }

    public void setHandler(ChannelHandler handler) {
        this.handler = handler;
    }


    public String getAckKey(Long satelliteId) {
        return String.format(SatRedisGlobalConstant.STRING_SMC_INFORMATION_PROVIDER_ACK, this.providerTcp.getProviderId(), satelliteId);
    }

    public void stationAck(Boolean success, Long satelliteId) {
        String ackKey = getAckKey(satelliteId);
        log.info("{} ==> {}", ackKey, success);
        ServiceUtil.instance.getRedisService().set(ackKey, success.toString());
    }

    public boolean sendInstructions(InstructionTcpSendMessage data, BSatellite satellite) {
        log.info("{} 接收到需要发送指令:\r\n 卫星ID: {} 指令描述:{} 发送内容：{}",clientDesc, data.getSatelliteId(), data.getDescription(), data.getRawContent());
        if (StrUtil.isBlank(data.getRawContent())) {
            log.error("发送指令为空");
            return false;
        }

        AtomicReference<BSatellite> userSatellite = new AtomicReference<>();
        // 二次确认 卫星是否放行
        getProviderTcp().getSatelliteMap().forEach((code, satInfo) -> {
            if (satInfo.getId().equals(satellite.getId())) {
                userSatellite.set(satInfo);
            }
        });

        if (ObjectUtil.isNull(userSatellite.get())) {
            log.info("{}@指令屏蔽", satellite.getCnName());
            return false;
        }

        ServiceUtil.instance.getRedisService().del(getAckKey(satellite.getId()));
        Object ackObj = null;
        try {
            // 指令发送
            /*格式包装*/
            InstructionData sendDataInfo = this.getProviderFactory().generateInstructionData(data.getRawContent(),data.getStation(), userSatellite.get());
            String sendData = sendDataInfo.getSendData().toUpperCase();
            log.info("{} 指令发送至地面站内容{}",provider.getName(), sendData);
            if (this.getProviderTcp().isServer()) {
                NettyServerFactory.getServer(this.getProviderTcp().getId()).writeMsg(sendData);
            } else {
                this.sendData(sendData);
                if (getProviderFactory().getIsSourceData()) {
                    log.info("供应商直连，直接默认发送成功 >>>>>");
                    stationAck(true, satellite.getId());
                }
            }
            /*更新发送到测控中心的内容(直接指令加密入库)*/
            RTelemetryPlanInstruction instruction = ServiceUtil.instance.getTelemetryPlanInstructionService().getById(data.getDataId());
            String saveSendData = sendData, saveSendStation = data.getRawContent();
            if (InstructionTypeEnum.DIRECT_INSTRUCTION.equals(instruction.getInstructionType())) {
                saveSendData = AESUtil.encrypt(sendData);
                saveSendStation = AESUtil.encrypt(data.getRawContent());
            }
            ServiceUtil.instance.getTelemetryPlanInstructionService().lambdaUpdate()
                    .set(RTelemetryPlanInstruction::getTelemetryPlanId, data.getTelemetryPlanId())
                    .set(RTelemetryPlanInstruction::getContentSend, saveSendData)
                    .set(RTelemetryPlanInstruction::getContentBlock, saveSendStation)
                    .set(RTelemetryPlanInstruction::getStationMark, data.getStation().getBitMark())
                    .set(RTelemetryPlanInstruction::getStationName, data.getStation().getName())
                    .eq(RTelemetryPlanInstruction::getId, data.getDataId())
                    .update();
            /*3秒内没有拿到应答值，直接认为失败*/
            for (int index = 0; index < 60; index++) {
                ackObj = ServiceUtil.instance.getRedisService().get(getAckKey(satellite.getId()));
                if (null != ackObj) {
                    break;
                }
                ThreadUtil.safeSleep(50);
            }
        } catch (Exception e) {
            log.error("指令发送失败！");
            log.error(e.getMessage(), e);
        }
        boolean isSuccess = false;
        if (null != ackObj) {
            isSuccess = Boolean.valueOf(ackObj.toString());
        } else {
            log.error("未接收到地面站正确响应。。");
        }
        log.info("指令校验结果====》》》》》！{}", isSuccess);
        return isSuccess;
    }

}
