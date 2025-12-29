package com.ht.cloud.netty;

import com.ht.cloud.netty.dto.AdditionalInfo;
import com.ht.cloud.netty.dto.Msg0200LocationInfo;
import io.netty.channel.ChannelHandler;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import io.netty.handler.timeout.IdleState;
import io.netty.handler.timeout.IdleStateEvent;
import lombok.extern.slf4j.Slf4j;

/**
 * Netty服务端处理器
 * 处理接收到的GPS数据
 * 标记为Sharable，允许在多个Channel中共享同一个实例
 */
@Slf4j
@ChannelHandler.Sharable
public class NettyServerHandler extends ChannelInboundHandlerAdapter {
    
    private final GpsDataParser gpsDataParser = new GpsDataParser();
    
    // 可以注入Spring管理的Bean进行业务处理
    // @Autowired
    // private GpsDataService gpsDataService;
    
    @Override
    public void channelActive(ChannelHandlerContext ctx) throws Exception {
        log.info("客户端连接成功: {}", ctx.channel().remoteAddress());
    }
    
    @Override
    public void channelInactive(ChannelHandlerContext ctx) throws Exception {
        log.info("客户端断开连接: {}", ctx.channel().remoteAddress());
    }
    
    @Override
    public void channelRead(ChannelHandlerContext ctx, Object msg) throws Exception {
        try {
            byte[] data = (byte[]) msg;
            
            // 解析数据
            GpsDataParser.GpsData gpsData = gpsDataParser.parse(data);
            
            if (gpsData != null) {
                // 打印基本信息
                printBasicInfo(gpsData);
                
                // 打印解析后的消息体（DTO对象）
                Object parsedBody = gpsData.getParsedMessageBody();
                if (parsedBody != null) {
                    printParsedMessageBody(parsedBody);
                }
            } else {
                log.error("数据解析失败！");
            }
            
            log.info("========================================\n");
            
        } catch (Exception e) {
            log.error("处理数据时发生异常", e);
        }
    }
    
    /**
     * 打印基本信息（消息头）
     */
    private void printBasicInfo(GpsDataParser.GpsData gpsData) {
        log.info("========================================");
        log.info("【消息基本信息】");
        log.info("  消息ID: 0x{}", String.format("%04X", gpsData.getMessageId()));
        log.info("  设备号: {}", gpsData.getPhoneNumber());
        log.info("  流水号: {}", gpsData.getSerialNumber());
        log.info("  消息体长度: {} 字节", gpsData.getBodyLength());
        
        if (gpsData.isSubPackage()) {
            log.info("  分包消息: {}/{}", gpsData.getPackageSequence(), gpsData.getTotalPackages());
        }
    }
    
    /**
     * 打印解析后的消息体（DTO对象）
     */
    private void printParsedMessageBody(Object parsedBody) {
        log.info("----------------------------------------");
        log.info("【消息体内容】");
        
        // 根据DTO类型打印详细信息
        if (parsedBody instanceof Msg0200LocationInfo) {
            printLocationInfo((Msg0200LocationInfo) parsedBody);
        } else {
            // 其他消息类型，使用toString
            log.info("{}", parsedBody);
        }
    }
    
    /**
     * 打印位置信息详情
     */
    private void printLocationInfo(Msg0200LocationInfo location) {
        // 位置信息
        String latDirection = location.isSouthLatitude() ? "南纬" : "北纬";
        String lonDirection = location.isWestLongitude() ? "西经" : "东经";
        log.info("  时间: {}", location.getTime());
        log.info("  位置: {}{}, {}{}", 
            latDirection, location.getLatitude(),
            lonDirection, location.getLongitude());
        log.info("  速度: {} km/h, 方向: {}°, 高程: {} m", 
            location.getSpeed(), location.getDirection(), location.getAltitude());
        
        // 状态
        log.info("  ACC: {}, 定位: {}, 油路: {}, 电路: {}", 
            location.isAccOn() ? "开" : "关",
            location.isPositioned() ? "是" : "否",
            location.isOilCutOff() ? "断开" : "正常",
            location.isPowerCutOff() ? "断开" : "正常");
        
        // 报警
        if (location.getAlarmFlag() > 0) {
            log.info("  报警标志: 0x{}", String.format("%08X", location.getAlarmFlag()));
            if (location.isEmergencyAlarm()) log.warn("    - 【紧急报警】");
            if (location.isOverspeedAlarm()) log.warn("    - 【超速报警】");
            if (location.isFatigueDriving()) log.warn("    - 【疲劳驾驶】");
            if (location.isDangerWarning()) log.warn("    - 【危险预警】");
            if (location.isGnssFault()) log.warn("    - 【GNSS模块故障】");
            if (location.isGnssAntennaDisconnect()) log.warn("    - 【GNSS天线未接】");
        }
        
        // 附加信息
        if (location.getAdditionalInfoList() != null && !location.getAdditionalInfoList().isEmpty()) {
            log.info("  附加信息:");
            for (AdditionalInfo info : location.getAdditionalInfoList()) {
                log.info("    [0x{}] {}", String.format("%02X", info.getId()), info.getDescription());
            }
        }
    }
    
    @Override
    public void userEventTriggered(ChannelHandlerContext ctx, Object evt) throws Exception {
        if (evt instanceof IdleStateEvent) {
            IdleStateEvent event = (IdleStateEvent) evt;
            if (event.state() == IdleState.READER_IDLE) {
                log.warn("客户端长时间未发送数据，关闭连接: {}", ctx.channel().remoteAddress());
                ctx.close();
            }
        } else {
            super.userEventTriggered(ctx, evt);
        }
    }
    
    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) throws Exception {
        log.error("通道异常: {}", ctx.channel().remoteAddress(), cause);
        ctx.close();
    }
}
