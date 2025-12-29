package com.ht.cloud.netty;

import com.ht.cloud.netty.handler.LocationInfoHandler;
import io.netty.channel.ChannelHandler;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import io.netty.handler.timeout.IdleState;
import io.netty.handler.timeout.IdleStateEvent;
import lombok.extern.slf4j.Slf4j;

import java.io.UnsupportedEncodingException;

/**
 * Netty服务端处理器
 * 处理接收到的GPS数据
 * 标记为Sharable，允许在多个Channel中共享同一个实例
 */
@Slf4j
@ChannelHandler.Sharable
public class NettyServerHandler extends ChannelInboundHandlerAdapter {
    
    private final GpsDataParser gpsDataParser = new GpsDataParser();
    
    // 这里可以注入Spring管理的Bean
    // 例如：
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
            
            // 打印分隔线和基本信息
            log.info("========================================");
            log.info("接收到数据，来源: {}", ctx.channel().remoteAddress());
            log.info("原始HEX数据: {}", bytesToHexString(data));
            log.info("数据长度: {} 字节", data.length);
            log.info("----------------------------------------");
            
            // 解析数据
            GpsDataParser.GpsData gpsData = gpsDataParser.parse(data);
            
            if (gpsData != null) {
                // ========== 打印消息头信息 ==========
                log.info("【消息头解析结果】");
                
                // 消息ID
                log.info("  消息ID: 0x{} ({})", 
                    String.format("%04X", gpsData.getMessageId()),
                    gpsData.getMessageId());
                
                // 消息体属性
                log.info("  消息体属性: 0x{} (二进制: {})", 
                    String.format("%04X", gpsData.getBodyProperties()),
                    String.format("%16s", Integer.toBinaryString(gpsData.getBodyProperties())).replace(' ', '0'));
                
                // 消息体长度（从消息体属性bit0-9提取）
                log.info("    - 消息体长度: {} 字节 (bit0-9)", gpsData.getBodyLength());
                
                // 数据加密方式（从消息体属性bit10-12提取）
                String encryptionDesc = getEncryptionTypeDescription(gpsData.getEncryptionType());
                log.info("    - 数据加密方式: {} - {} (bit10-12)", 
                    gpsData.getEncryptionType(), encryptionDesc);
                
                // 分包标识（从消息体属性bit13提取）
                log.info("    - 分包标识: {} (bit13)", 
                    gpsData.isSubPackage() ? "是(长消息分包)" : "否(完整消息)");
                
                // 终端手机号（BCD码）
                log.info("  终端手机号: {} (BCD[6])", gpsData.getPhoneNumber());
                
                // 消息流水号
                log.info("  消息流水号: {} (0x{})", 
                    gpsData.getSerialNumber(),
                    String.format("%04X", gpsData.getSerialNumber()));
                
                // 如果是分包消息，打印消息包封装项
                if (gpsData.isSubPackage() && gpsData.getTotalPackages() != null) {
                    log.info("----------------------------------------");
                    log.info("【消息包封装项】");
                    log.info("  消息总包数: {}", gpsData.getTotalPackages());
                    log.info("  当前包序号: {} (从1开始)", gpsData.getPackageSequence());
                }
                
                // ========== 打印消息体信息 ==========
                if (gpsData.getBody() != null && gpsData.getBody().length > 0) {
                    log.info("----------------------------------------");
                    log.info("【消息体内容】");
                    log.info("  消息体长度: {} 字节", gpsData.getBody().length);
                    log.info("  消息体HEX: {}", bytesToHexString(gpsData.getBody()));
                    
                    // 如果有解析后的消息体对象，进行专门显示
                    if (gpsData.getParsedMessageBody() != null) {
                        printParsedMessageBody(gpsData);
                    } else {
                        // 没有专门的处理器，尝试以字符串方式显示
                        // 尝试以GBK编码解析消息体为字符串
                        try {
                            String bodyStrGbk = new String(gpsData.getBody(), "GBK");
                            log.info("  消息体字符串(GBK): {}", bodyStrGbk);
                        } catch (UnsupportedEncodingException e) {
                            log.debug("消息体无法以GBK编码解析为字符串");
                        }
                        
                        // 同时尝试UTF-8编码
                        try {
                            String bodyStrUtf8 = new String(gpsData.getBody(), "UTF-8");
                            if (!bodyStrUtf8.isEmpty()) {
                                log.info("  消息体字符串(UTF-8): {}", bodyStrUtf8);
                            }
                        } catch (Exception e) {
                            log.debug("消息体无法以UTF-8编码解析为字符串");
                        }
                    }
                } else {
                    log.info("----------------------------------------");
                    log.info("【消息体内容】");
                    log.info("  消息体为空（无消息体的消息）");
                }
                
                // ========== 打印校验码 ==========
                log.info("----------------------------------------");
                log.info("【校验码】");
                log.info("  校验码: 0x{}", String.format("%02X", gpsData.getChecksum() & 0xFF));
                
            } else {
                log.error("数据解析失败！");
            }
            
            log.info("========================================\n");
            
        } catch (Exception e) {
            log.error("处理数据时发生异常", e);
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
    
    /**
     * 打印解析后的消息体（根据消息类型）
     * 
     * @param gpsData GPS数据对象
     */
    private void printParsedMessageBody(GpsDataParser.GpsData gpsData) {
        Object parsedBody = gpsData.getParsedMessageBody();
        int messageId = gpsData.getMessageId();
        
        // 根据消息ID分别处理
        switch (messageId) {
            case 0x0200:
                // 位置信息汇报 - 支持新旧两种格式
                if (parsedBody instanceof com.ht.cloud.netty.dto.Msg0200LocationInfo) {
                    printLocationInfoNew((com.ht.cloud.netty.dto.Msg0200LocationInfo) parsedBody);
                } else if (parsedBody instanceof LocationInfoHandler.LocationInfo) {
                    printLocationInfo((LocationInfoHandler.LocationInfo) parsedBody);
                }
                break;
                
            // 后续可以添加其他消息类型的处理
            // case 0x0100:
            //     if (parsedBody instanceof Msg0100TerminalRegister) {
            //         printTerminalRegisterInfo((Msg0100TerminalRegister) parsedBody);
            //     }
            //     break;
                
            default:
                log.info("  消息类型 0x{} 的详细解析尚未实现", 
                    String.format("%04X", messageId));
                break;
        }
    }
    
    /**
     * 打印位置信息汇报详情（新版本，使用Msg0200LocationInfo）
     */
    private void printLocationInfoNew(com.ht.cloud.netty.dto.Msg0200LocationInfo locationInfo) {
        log.info("  ===== 位置基本信息 =====");
        
        // 报警标志
        log.info("  报警标志: 0x{}", String.format("%08X", locationInfo.getAlarmFlag()));
        if (locationInfo.isEmergencyAlarm()) log.info("    - 紧急报警");
        if (locationInfo.isOverspeedAlarm()) log.info("    - 超速报警");
        if (locationInfo.isFatigueDriving()) log.info("    - 疲劳驾驶");
        if (locationInfo.isDangerWarning()) log.info("    - 危险预警");
        if (locationInfo.isGnssFault()) log.info("    - GNSS模块故障");
        
        // 状态
        log.info("  状态: 0x{}", String.format("%08X", locationInfo.getStatus()));
        log.info("    - ACC: {}", locationInfo.isAccOn() ? "开" : "关");
        log.info("    - 定位: {}", locationInfo.isPositioned() ? "已定位" : "未定位");
        log.info("    - 油路: {}", locationInfo.isOilCutOff() ? "断开" : "正常");
        log.info("    - 电路: {}", locationInfo.isPowerCutOff() ? "断开" : "正常");
        
        // 位置信息
        String latDirection = locationInfo.isSouthLatitude() ? "南纬" : "北纬";
        String lonDirection = locationInfo.isWestLongitude() ? "西经" : "东经";
        log.info("  位置: {}{}, {}{}", 
            latDirection, locationInfo.getLatitude(),
            lonDirection, locationInfo.getLongitude());
        
        log.info("  高程: {} 米", locationInfo.getAltitude());
        log.info("  速度: {} km/h", locationInfo.getSpeed());
        log.info("  方向: {}°", locationInfo.getDirection());
        log.info("  时间: {}", locationInfo.getTime());
        
        // 附加信息
        if (locationInfo.getAdditionalInfoList() != null && 
            !locationInfo.getAdditionalInfoList().isEmpty()) {
            log.info("  ===== 位置附加信息 =====");
            for (LocationInfoHandler.AdditionalInfo info : locationInfo.getAdditionalInfoList()) {
                log.info("  [0x{}] {}", 
                    String.format("%02X", info.getId()), 
                    info.getDescription());
                if (info.getParsedValue() != null) {
                    log.info("      值: {}", info.getParsedValue());
                }
            }
        }
    }
    
    /**
     * 打印位置信息汇报详情（0x0200）
     */
    private void printLocationInfo(LocationInfoHandler.LocationInfo locationInfo) {
        log.info("  ===== 位置基本信息 =====");
        
        // 报警标志
        log.info("  报警标志: 0x{}", String.format("%08X", locationInfo.getAlarmFlag()));
        
        // 状态
        log.info("  状态: 0x{}", String.format("%08X", locationInfo.getStatus()));
        log.info("    - ACC: {}", locationInfo.isAccOn() ? "开" : "关");
        log.info("    - 定位: {}", locationInfo.isPositioned() ? "已定位" : "未定位");
        log.info("    - 油路: {}", locationInfo.isOilCutOff() ? "断开" : "正常");
        
        // 位置信息
        String latDirection = locationInfo.isSouthLatitude() ? "南纬" : "北纬";
        String lonDirection = locationInfo.isWestLongitude() ? "西经" : "东经";
        log.info("  位置: {}{}, {}{}", 
            latDirection, locationInfo.getLatitude(),
            lonDirection, locationInfo.getLongitude());
        
        log.info("  高程: {} 米", locationInfo.getAltitude());
        log.info("  速度: {} km/h", locationInfo.getSpeed());
        log.info("  方向: {}°", locationInfo.getDirection());
        log.info("  时间: {}", locationInfo.getTime());
        
        // 附加信息
        if (locationInfo.getAdditionalInfoList() != null && 
            !locationInfo.getAdditionalInfoList().isEmpty()) {
            log.info("  ===== 位置附加信息 =====");
            for (LocationInfoHandler.AdditionalInfo info : locationInfo.getAdditionalInfoList()) {
                log.info("  [0x{}] {}", 
                    String.format("%02X", info.getId()), 
                    info.getDescription());
                if (info.getParsedValue() != null) {
                    log.info("      值: {}", info.getParsedValue());
                }
            }
        }
    }
    
    /**
     * 获取加密类型描述
     * 
     * @param type 加密类型代码
     * @return 加密类型描述
     */
    private String getEncryptionTypeDescription(int type) {
        switch (type) {
            case 0:
                return "不加密";
            case 1:
                return "RSA加密";
            default:
                return "未知加密方式";
        }
    }
    
    /**
     * 字节数组转HEX字符串
     * 格式：每个字节转为2位16进制，用空格分隔
     * 
     * @param bytes 字节数组
     * @return HEX字符串
     */
    private String bytesToHexString(byte[] bytes) {
        if (bytes == null || bytes.length == 0) {
            return "";
        }
        
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < bytes.length; i++) {
            String hex = String.format("%02X", bytes[i] & 0xFF);
            sb.append(hex);
            if (i < bytes.length - 1) {
                sb.append(" ");
            }
        }
        return sb.toString();
    }
}
