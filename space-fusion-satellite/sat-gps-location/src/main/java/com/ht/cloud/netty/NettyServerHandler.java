package com.ht.cloud.netty;

import com.ht.cloud.netty.dto.*;
import com.ht.cloud.netty.dto.response.Msg8001CommonResponse;
import com.ht.cloud.netty.dto.response.Msg8100RegisterResponse;
import com.ht.cloud.netty.sender.MessageSender;
import com.ht.cloud.service.AuthCodeService;
import com.ht.cloud.service.DeviceConnectionService;
import io.netty.channel.ChannelHandler;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import io.netty.handler.timeout.IdleState;
import io.netty.handler.timeout.IdleStateEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * Netty服务端处理器
 * 
 * 实现完整的JT/T 808设备接入流程：
 * 1. 0x0100 终端注册 → 生成鉴权码，应答0x8100
 * 2. 0x0102 终端鉴权 → 验证鉴权码，应答0x8001
 * 3. 0x0002 心跳 → 更新在线状态，应答0x8001
 * 4. 0x0200 位置信息 → 处理业务，应答0x8001
 * 
 * 标记为Sharable，允许在多个Channel中共享同一个实例
 * 
 * @author GPS解析系统
 */
@Slf4j
@ChannelHandler.Sharable
public class NettyServerHandler extends ChannelInboundHandlerAdapter {
    
    private final GpsDataParser gpsDataParser = new GpsDataParser();
    
    @Autowired
    private AuthCodeService authCodeService;
    
    @Autowired
    private DeviceConnectionService deviceConnectionService;
    
    @Override
    public void channelActive(ChannelHandlerContext ctx) throws Exception {
        log.info("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
        log.info("✅ 设备连接成功: {}", ctx.channel().remoteAddress());
        log.info("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
    }
    
    @Override
    public void channelInactive(ChannelHandlerContext ctx) throws Exception {
        log.info("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
        log.info("⚠️  设备断开连接: {}", ctx.channel().remoteAddress());
        
        // 清理设备状态（不清除鉴权码）
        deviceConnectionService.onDisconnect(ctx.channel());
        
        log.info("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
    }
    
    @Override
    public void channelRead(ChannelHandlerContext ctx, Object msg) throws Exception {
        try {
            byte[] data = (byte[]) msg;
            
            // 解析消息
            GpsDataParser.GpsData gpsData = gpsDataParser.parse(data);
            
            if (gpsData == null) {
                log.error("❌ 消息解析失败！");
                return;
            }
            
            // 打印基本信息
            printMessageHeader(gpsData);
            
            // 根据消息ID处理不同的业务
            handleMessage(ctx, gpsData);
            
        } catch (Exception e) {
            log.error("❌ 处理消息时发生异常", e);
        }
    }
    
    /**
     * 根据消息ID处理不同的业务
     */
    private void handleMessage(ChannelHandlerContext ctx, GpsDataParser.GpsData gpsData) {
        int messageId = gpsData.getMessageId();
        String phoneNumber = gpsData.getPhoneNumber();
        int serialNumber = gpsData.getSerialNumber();
        Object parsedBody = gpsData.getParsedMessageBody();
        
        switch (messageId) {
            case 0x0100: // 终端注册
                handle0100Register(ctx, phoneNumber, serialNumber, parsedBody);
                break;
                
            case 0x0102: // 终端鉴权
                handle0102Auth(ctx, phoneNumber, serialNumber, parsedBody);
                break;
                
            case 0x0002: // 终端心跳
                handle0002Heartbeat(ctx, phoneNumber, serialNumber);
                break;
                
            case 0x0200: // 位置信息汇报
                handle0200Location(ctx, phoneNumber, serialNumber, parsedBody);
                break;
                
            default:
                log.warn("⚠️  未处理的消息类型: 0x{}", String.format("%04X", messageId));
                // 返回不支持应答
                sendCommonResponse(ctx, phoneNumber, serialNumber, messageId, 3);
                break;
        }
    }
    
    /**
     * 处理0x0100终端注册
     */
    private void handle0100Register(ChannelHandlerContext ctx, String phoneNumber, 
                                      int serialNumber, Object parsedBody) {
        log.info("╔═══════════════════════════════════════╗");
        log.info("║  📝 终端注册                           ║");
        log.info("╚═══════════════════════════════════════╝");
        
        if (parsedBody instanceof Msg0100TerminalRegister) {
            Msg0100TerminalRegister register = (Msg0100TerminalRegister) parsedBody;
            log.info("  设备号: {}", phoneNumber);
            log.info("  省域ID: {}", register.getProvinceId());
            log.info("  市县域ID: {}", register.getCityId());
            log.info("  制造商ID: {}", register.getManufacturerId());
            log.info("  终端型号: {}", register.getTerminalModel());
            log.info("  终端ID: {}", register.getTerminalId());
            log.info("  车牌颜色: {}", register.getPlateColor());
            log.info("  车辆标识: {}", register.getVehicleId());
        }
        
        // 生成鉴权码
        String authCode = authCodeService.generateAuthCode(phoneNumber);
        
        // 发送注册成功应答
        Msg8100RegisterResponse response = Msg8100RegisterResponse.success(serialNumber, authCode);
        boolean sent = MessageSender.send8100RegisterResponse(ctx.channel(), phoneNumber, response);
        
        if (sent) {
            log.info("✅ 注册成功！鉴权码已下发: {}", authCode);
        } else {
            log.error("❌ 发送注册应答失败");
        }
        
        log.info("════════════════════════════════════════\n");
    }
    
    /**
     * 处理0x0102终端鉴权
     */
    private void handle0102Auth(ChannelHandlerContext ctx, String phoneNumber, 
                                 int serialNumber, Object parsedBody) {
        log.info("╔═══════════════════════════════════════╗");
        log.info("║  🔐 终端鉴权                           ║");
        log.info("╚═══════════════════════════════════════╝");
        
        if (parsedBody instanceof Msg0102TerminalAuth) {
            Msg0102TerminalAuth auth = (Msg0102TerminalAuth) parsedBody;
            log.info("  设备号: {}", phoneNumber);
            log.info("  鉴权码: {}", auth.getAuthCode());
            
            // 验证鉴权码
            boolean valid = authCodeService.validateAuthCode(phoneNumber, auth.getAuthCode());
            
            if (valid) {
                // 鉴权成功
                log.info("✅ 鉴权成功！设备已上线");
                
                // 绑定设备和Channel
                deviceConnectionService.bindDevice(phoneNumber, ctx.channel());
                
                // 发送成功应答
                sendCommonResponse(ctx, phoneNumber, serialNumber, 0x0102, 0);
                
            } else {
                // 鉴权失败
                log.error("❌ 鉴权失败！鉴权码无效");
                
                // 发送失败应答
                sendCommonResponse(ctx, phoneNumber, serialNumber, 0x0102, 1);
                
                // 关闭连接
                ctx.close();
            }
        } else {
            log.error("❌ 鉴权消息解析失败");
            sendCommonResponse(ctx, phoneNumber, serialNumber, 0x0102, 2);
        }
        
        log.info("════════════════════════════════════════\n");
    }
    
    /**
     * 处理0x0002终端心跳
     */
    private void handle0002Heartbeat(ChannelHandlerContext ctx, String phoneNumber, int serialNumber) {
        log.info("╔═══════════════════════════════════════╗");
        log.info("║  💓 终端心跳                           ║");
        log.info("╚═══════════════════════════════════════╝");
        
        // 检查设备是否已鉴权
        if (!deviceConnectionService.isAuthenticated(phoneNumber)) {
            log.warn("⚠️  设备未鉴权，拒绝心跳: {}", phoneNumber);
            sendCommonResponse(ctx, phoneNumber, serialNumber, 0x0002, 1);
            return;
        }
        
        log.info("  设备号: {}", phoneNumber);
        
        // 更新在线状态
        deviceConnectionService.updateOnlineStatus(phoneNumber);
        
        log.info("✅ 心跳处理成功，在线状态已更新");
        
        // 发送成功应答
        sendCommonResponse(ctx, phoneNumber, serialNumber, 0x0002, 0);
        
        log.info("════════════════════════════════════════\n");
    }
    
    /**
     * 处理0x0200位置信息汇报
     */
    private void handle0200Location(ChannelHandlerContext ctx, String phoneNumber, 
                                     int serialNumber, Object parsedBody) {
        log.info("╔═══════════════════════════════════════╗");
        log.info("║  📍 位置信息汇报                       ║");
        log.info("╚═══════════════════════════════════════╝");
        
        // 检查设备是否已鉴权
        if (!deviceConnectionService.isAuthenticated(phoneNumber)) {
            log.warn("⚠️  设备未鉴权，拒绝位置上报: {}", phoneNumber);
            sendCommonResponse(ctx, phoneNumber, serialNumber, 0x0200, 1);
            return;
        }
        
        if (parsedBody instanceof Msg0200LocationInfo) {
            Msg0200LocationInfo location = (Msg0200LocationInfo) parsedBody;
            
            // 打印位置详情
            printLocationDetails(location);
            
            // TODO: 这里可以调用业务服务处理位置数据
            // gpsDataService.saveLocation(phoneNumber, location);
            
            log.info("✅ 位置信息处理成功");
            
            // 发送成功应答
            sendCommonResponse(ctx, phoneNumber, serialNumber, 0x0200, 0);
            
        } else {
            log.error("❌ 位置消息解析失败");
            sendCommonResponse(ctx, phoneNumber, serialNumber, 0x0200, 2);
        }
        
        log.info("════════════════════════════════════════\n");
    }
    
    /**
     * 发送0x8001通用应答
     */
    private void sendCommonResponse(ChannelHandlerContext ctx, String phoneNumber, 
                                     int serialNumber, int messageId, int result) {
        Msg8001CommonResponse response = new Msg8001CommonResponse(serialNumber, messageId, result);
        MessageSender.send8001CommonResponse(ctx.channel(), phoneNumber, response);
    }
    
    /**
     * 打印消息头信息
     */
    private void printMessageHeader(GpsDataParser.GpsData gpsData) {
        log.info("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
        log.info("📨 收到消息");
        log.info("  消息ID: 0x{}", String.format("%04X", gpsData.getMessageId()));
        log.info("  设备号: {}", gpsData.getPhoneNumber());
        log.info("  流水号: {}", gpsData.getSerialNumber());
        log.info("  消息体长度: {} 字节", gpsData.getBodyLength());
        
        if (gpsData.isSubPackage()) {
            log.info("  分包消息: {}/{}", gpsData.getPackageSequence(), gpsData.getTotalPackages());
        }
        
        log.info("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
    }
    
    /**
     * 打印位置信息详情
     */
    private void printLocationDetails(Msg0200LocationInfo location) {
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
            if (location.isEmergencyAlarm()) log.warn("    ⚠️  【紧急报警】");
            if (location.isOverspeedAlarm()) log.warn("    ⚠️  【超速报警】");
            if (location.isFatigueDriving()) log.warn("    ⚠️  【疲劳驾驶】");
            if (location.isDangerWarning()) log.warn("    ⚠️  【危险预警】");
            if (location.isGnssFault()) log.warn("    ⚠️  【GNSS模块故障】");
            if (location.isGnssAntennaDisconnect()) log.warn("    ⚠️  【GNSS天线未接】");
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
                log.warn("⚠️  设备长时间未发送数据（心跳超时），关闭连接: {}", ctx.channel().remoteAddress());
                ctx.close();
            }
        } else {
            super.userEventTriggered(ctx, evt);
        }
    }
    
    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) throws Exception {
        log.error("❌ 通道异常: {}", ctx.channel().remoteAddress(), cause);
        ctx.close();
    }
}
