// 这是一个示例代码文件，展示如何使用JT/T 808注解式解析器
// 此文件仅供参考，不会被编译

package com.ht.cloud.service;

import com.ht.cloud.netty.GpsDataParser;
import com.ht.cloud.netty.dto.Msg0100TerminalRegister;
import com.ht.cloud.netty.dto.Msg0102TerminalAuth;
import com.ht.cloud.netty.dto.Msg0200LocationInfo;
import com.ht.cloud.netty.parser.ByteFieldParser;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * JT/T 808 消息处理服务示例
 * 演示如何使用注解式解析器处理各种消息类型
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class JT808MessageProcessor {
    
    // 注入需要的Service
    // private final GpsDataService gpsDataService;
    // private final DeviceService deviceService;
    // private final AlarmService alarmService;
    // private final CacheService cacheService;
    
    /**
     * 处理接收到的JT/T 808消息
     */
    public void processMessage(GpsDataParser.GpsData gpsData) {
        int messageId = gpsData.getMessageId();
        byte[] body = gpsData.getBody();
        String phoneNumber = gpsData.getPhoneNumber();
        
        switch (messageId) {
            case 0x0100: // 终端注册
                handleTerminalRegister(phoneNumber, body);
                break;
                
            case 0x0102: // 终端鉴权
                handleTerminalAuth(phoneNumber, body);
                break;
                
            case 0x0200: // 位置信息汇报
                handleLocationReport(phoneNumber, body);
                break;
                
            default:
                log.warn("未处理的消息类型: 0x{}", String.format("%04X", messageId));
        }
    }
    
    /**
     * 示例1：处理终端注册
     */
    private void handleTerminalRegister(String phoneNumber, byte[] body) {
        // 一行代码解析！
        Msg0100TerminalRegister register = ByteFieldParser.parse(body, Msg0100TerminalRegister.class);
        
        if (register == null) {
            log.error("终端注册消息解析失败");
            return;
        }
        
        // 直接使用解析好的数据
        log.info("终端注册: 制造商={}, 型号={}, 车牌={}", 
                register.getManufacturerId(),
                register.getTerminalModel(),
                register.getVehicleId());
        
        // 保存到数据库
        // deviceService.saveDevice(register);
    }
    
    /**
     * 示例2：处理终端鉴权
     */
    private void handleTerminalAuth(String phoneNumber, byte[] body) {
        // 一行代码解析！
        Msg0102TerminalAuth auth = ByteFieldParser.parse(body, Msg0102TerminalAuth.class);
        
        if (auth == null) {
            log.error("终端鉴权消息解析失败");
            return;
        }
        
        log.info("终端鉴权: 鉴权码={}", auth.getAuthCode());
        
        // 验证鉴权码
        // deviceService.validateAuthCode(phoneNumber, auth.getAuthCode());
    }
    
    /**
     * 示例3：处理位置信息汇报（重点！）
     */
    private void handleLocationReport(String phoneNumber, byte[] body) {
        // 一行代码解析！所有字段（包括位字段）自动解析
        Msg0200LocationInfo location = ByteFieldParser.parse(body, Msg0200LocationInfo.class);
        
        if (location == null) {
            log.error("位置信息解析失败");
            return;
        }
        
        // 直接使用解析好的数据
        log.info("位置: {}, {}, 速度: {}km/h", 
                location.getLatitude(), 
                location.getLongitude(),
                location.getSpeed());
        
        // 示例：检查报警（自动解析的位字段）
        if (location.isEmergencyAlarm()) {
            log.error("【紧急报警】位置: {}, {}", 
                    location.getLatitude(), location.getLongitude());
            // alarmService.sendEmergencyAlarm(phoneNumber, location);
        }
        
        if (location.isOverspeedAlarm()) {
            log.warn("【超速报警】速度: {} km/h", location.getSpeed());
            // alarmService.sendOverspeedAlarm(phoneNumber, location);
        }
        
        if (location.isFatigueDriving()) {
            log.warn("【疲劳驾驶】");
            // alarmService.sendFatigueAlarm(phoneNumber, location);
        }
        
        // 示例：检查状态（自动解析的位字段）
        if (!location.isPositioned()) {
            log.warn("GPS未定位");
        }
        
        if (location.isOilCutOff()) {
            log.warn("油路已断开");
        }
        
        // 保存到数据库
        // gpsDataService.saveLocationData(phoneNumber, location);
        
        // 更新Redis缓存
        // cacheService.updateLatestLocation(phoneNumber, location);
        
        // 推送给前端
        // websocketService.pushLocation(phoneNumber, location);
    }
}

// ==================== 使用对比 ====================

/*
 * 传统方式 vs 注解方式
 * 
 * 【传统方式】- 100+ 行代码
 * 
 * LocationInfo locationInfo = new LocationInfo();
 * int offset = 0;
 * 
 * // 1. 报警标志
 * long alarmFlag = readDWord(body, offset);
 * locationInfo.setAlarmFlag(alarmFlag);
 * offset += 4;
 * 
 * // 2. 状态
 * long status = readDWord(body, offset);
 * locationInfo.setStatus(status);
 * offset += 4;
 * 
 * // 3. 纬度
 * long latitudeRaw = readDWord(body, offset);
 * double latitude = latitudeRaw / 1000000.0;
 * locationInfo.setLatitude(latitude);
 * offset += 4;
 * 
 * // ... 继续20多个字段
 * 
 * // 还要手动解析位字段
 * locationInfo.setAccOn((status & 0x01) == 1);
 * locationInfo.setPositioned((status & 0x02) != 0);
 * locationInfo.setSouthLatitude((status & 0x04) != 0);
 * // ... 继续10多个位字段
 * 
 * 
 * 【注解方式】- 1 行代码
 * 
 * Msg0200LocationInfo locationInfo = ByteFieldParser.parse(body, Msg0200LocationInfo.class);
 * 
 * // 所有字段（包括位字段）自动解析完成！
 * // 直接使用：
 * location.getLatitude()
 * location.getSpeed()
 * location.isAccOn()
 * location.isEmergencyAlarm()
 * 
 */

// ==================== 定义新的消息类型 ====================

/*
 * 只需三步：
 * 
 * 1. 定义DTO（使用注解）
 * 
 * @Data
 * public class Msg0801MultimediaUpload {
 *     @ByteField(offset = 0, type = DataType.DWORD)
 *     private long mediaId;
 *     
 *     @ByteField(offset = 4, type = DataType.BYTE)
 *     private int mediaType;
 *     
 *     @ByteField(offset = 5, type = DataType.BYTE)
 *     private int mediaFormat;
 * }
 * 
 * 2. 解析
 * 
 * Msg0801MultimediaUpload upload = ByteFieldParser.parse(body, Msg0801MultimediaUpload.class);
 * 
 * 3. 使用
 * 
 * log.info("多媒体ID: {}, 类型: {}", upload.getMediaId(), upload.getMediaType());
 * 
 */

