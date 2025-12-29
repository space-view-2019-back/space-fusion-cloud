package com.ht.cloud.netty.handler;

import com.ht.cloud.netty.GpsDataParser;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;

/**
 * 位置信息汇报处理器 [0x0200]
 * 
 * 消息体由位置基本信息和位置附加信息项列表组成
 * 
 * 参考协议：2.1 位置信息汇报【0200】
 */
@Slf4j
public class LocationInfoHandler implements MessageHandler {
    
    @Override
    public int getMessageId() {
        return 0x0200;
    }
    
    @Override
    public Object parseMessageBody(byte[] body, GpsDataParser.GpsData gpsData) {
        if (body == null || body.length < 28) {
            log.error("位置信息汇报消息体长度不足，最少需要28字节（位置基本信息），实际: {}", 
                body != null ? body.length : 0);
            return null;
        }
        
        try {
            LocationInfo locationInfo = new LocationInfo();
            int offset = 0;
            
            // ========== 解析位置基本信息（表16）==========
            
            // 1. 报警标志 (DWORD, 4字节, 偏移0)
            // 报警标志位定义见表18
            long alarmFlag = readDWord(body, offset);
            locationInfo.setAlarmFlag(alarmFlag);
            offset += 4;
            
            // 2. 状态 (DWORD, 4字节, 偏移4)
            // 状态位定义见表17
            long status = readDWord(body, offset);
            locationInfo.setStatus(status);
            offset += 4;
            
            // 解析状态位
            parseStatus(status, locationInfo);
            
            // 3. 纬度 (DWORD, 4字节, 偏移8)
            // 以度为单位的纬度值乘以10的6次方，精确到百万分之一度
            long latitudeRaw = readDWord(body, offset);
            double latitude = latitudeRaw / 1000000.0;
            locationInfo.setLatitude(latitude);
            offset += 4;
            
            // 4. 经度 (DWORD, 4字节, 偏移12)
            // 以度为单位的经度值乘以10的6次方，精确到百万分之一度
            long longitudeRaw = readDWord(body, offset);
            double longitude = longitudeRaw / 1000000.0;
            locationInfo.setLongitude(longitude);
            offset += 4;
            
            // 5. 高程 (WORD, 2字节, 偏移16)
            // 海拔高度，单位为米(m)
            int altitude = readWord(body, offset);
            locationInfo.setAltitude(altitude);
            offset += 2;
            
            // 6. 速度 (WORD, 2字节, 偏移18)
            // 1/10km/h
            int speedRaw = readWord(body, offset);
            double speed = speedRaw / 10.0;
            locationInfo.setSpeed(speed);
            offset += 2;
            
            // 7. 方向 (WORD, 2字节, 偏移20)
            // 0-359，正北为0，顺时针
            int direction = readWord(body, offset);
            locationInfo.setDirection(direction);
            offset += 2;
            
            // 8. 时间 (BCD[6], 6字节, 偏移21)
            // YY-MM-DD-hh-mm-ss (GMT+8，本标准中之后涉及及的时间均采用此时区)
            byte[] timeBytes = new byte[6];
            System.arraycopy(body, offset, timeBytes, 0, 6);
            String time = bcdToTimeString(timeBytes);
            locationInfo.setTime(time);
            offset += 6;
            
            // ========== 解析位置附加信息项列表（表19）==========
            // 位置附加信息项列表由各位置附加信息项组合，也可没有
            
            if (offset < body.length) {
                List<AdditionalInfo> additionalInfoList = parseAdditionalInfo(body, offset);
                locationInfo.setAdditionalInfoList(additionalInfoList);
            }
            
            return locationInfo;
            
        } catch (Exception e) {
            log.error("解析位置信息汇报消息体时发生异常", e);
            return null;
        }
    }
    
    /**
     * 解析状态位（表17）
     */
    private void parseStatus(long status, LocationInfo locationInfo) {
        // bit0: ACC状态 (0=关, 1=开)
        locationInfo.setAccOn((status & 0x01) == 1);
        
        // bit1: 定位状态 (0=未定位, 1=定位)
        locationInfo.setPositioned((status & 0x02) != 0);
        
        // bit2: 纬度 (0=北纬, 1=南纬)
        locationInfo.setSouthLatitude((status & 0x04) != 0);
        
        // bit3: 经度 (0=东经, 1=西经)
        locationInfo.setWestLongitude((status & 0x08) != 0);
        
        // bit10: 车辆油路 (0=正常, 1=断开)
        locationInfo.setOilCutOff((status >> 10 & 0x01) == 1);
        
        // bit4-9: 保留
        // bit11-31: 保留
    }
    
    /**
     * 解析位置附加信息项列表（表19、表20）
     */
    private List<AdditionalInfo> parseAdditionalInfo(byte[] body, int startOffset) {
        List<AdditionalInfo> list = new ArrayList<>();
        int offset = startOffset;
        
        while (offset < body.length) {
            try {
                // 附加信息ID (BYTE, 1字节)
                int id = body[offset] & 0xFF;
                offset += 1;
                
                // 附加信息长度 (BYTE, 1字节)
                if (offset >= body.length) {
                    log.warn("附加信息格式错误：缺少长度字段");
                    break;
                }
                int length = body[offset] & 0xFF;
                offset += 1;
                
                // 附加信息内容
                if (offset + length > body.length) {
                    log.warn("附加信息格式错误：内容长度超出范围, ID=0x{}, 声明长度={}, 剩余字节={}", 
                        String.format("%02X", id), length, body.length - offset);
                    break;
                }
                
                byte[] content = new byte[length];
                System.arraycopy(body, offset, content, 0, length);
                offset += length;
                
                // 创建附加信息对象
                AdditionalInfo info = new AdditionalInfo();
                info.setId(id);
                info.setLength(length);
                info.setContent(content);
                
                // 根据ID解析具体内容（表20）
                parseAdditionalInfoContent(info);
                
                list.add(info);
                
            } catch (Exception e) {
                log.error("解析附加信息项时发生异常，偏移: {}", offset, e);
                break;
            }
        }
        
        log.debug("解析到 {} 个位置附加信息项", list.size());
        return list;
    }
    
    /**
     * 解析附加信息具体内容（表20）
     */
    private void parseAdditionalInfoContent(AdditionalInfo info) {
        int id = info.getId();
        byte[] content = info.getContent();
        
        try {
            switch (id) {
                case 0x01: // 里程，DWORD，1/10km，对应车上里程表读数
                    if (content.length == 4) {
                        long mileageRaw = readDWord(content, 0);
                        double mileage = mileageRaw / 10.0;
                        info.setDescription("里程: " + mileage + " km");
                        info.setParsedValue(mileage);
                    }
                    break;
                    
                case 0x30: // 网络信号强度
                    if (content.length == 1) {
                        int signal = content[0] & 0xFF;
                        info.setDescription("网络信号强度: " + signal);
                        info.setParsedValue(signal);
                    }
                    break;
                    
                case 0x31: // GNSS定位卫星数（使用卫星数）
                    if (content.length == 1) {
                        int satellites = content[0] & 0xFF;
                        info.setDescription("GNSS卫星数: " + satellites);
                        info.setParsedValue(satellites);
                    }
                    break;
                    
                case 0xEB: // BSJ扩展数据格式
                    info.setDescription("BSJ扩展数据（兼容2929扩展协议）");
                    // 具体解析见BSJ扩展协议自定义
                    break;
                    
                default:
                    info.setDescription("附加信息ID: 0x" + String.format("%02X", id));
                    break;
            }
        } catch (Exception e) {
            log.debug("解析附加信息ID=0x{}时发生异常", String.format("%02X", id), e);
        }
    }
    
    /**
     * 读取WORD类型数据（2字节，大端序）
     */
    private int readWord(byte[] data, int offset) {
        return ((data[offset] & 0xFF) << 8) | (data[offset + 1] & 0xFF);
    }
    
    /**
     * 读取DWORD类型数据（4字节，大端序）
     */
    private long readDWord(byte[] data, int offset) {
        return ((data[offset] & 0xFFL) << 24)
                | ((data[offset + 1] & 0xFFL) << 16)
                | ((data[offset + 2] & 0xFFL) << 8)
                | (data[offset + 3] & 0xFFL);
    }
    
    /**
     * BCD码转时间字符串
     * YY-MM-DD-hh-mm-ss
     */
    private String bcdToTimeString(byte[] bcd) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < bcd.length; i++) {
            int high = (bcd[i] >> 4) & 0x0F;
            int low = bcd[i] & 0x0F;
            
            sb.append(high).append(low);
            
            if (i == 0 || i == 1 || i == 2) {
                sb.append("-");
            } else if (i == 3 || i == 4) {
                sb.append(":");
            }
        }
        return "20" + sb.toString(); // 补充世纪位
    }
    
    /**
     * 位置信息数据对象
     */
    @Data
    public static class LocationInfo {
        // ========== 位置基本信息 ==========
        
        /**
         * 报警标志 (DWORD)
         * 报警标志位定义见表18
         */
        private long alarmFlag;
        
        /**
         * 状态 (DWORD)
         * 状态位定义见表17
         */
        private long status;
        
        // ========== 状态位解析（表17）==========
        
        /**
         * ACC状态 (bit0)
         * false: ACC关, true: ACC开
         */
        private boolean accOn;
        
        /**
         * 定位状态 (bit1)
         * false: 未定位, true: 定位
         */
        private boolean positioned;
        
        /**
         * 纬度半球 (bit2)
         * false: 北纬, true: 南纬
         */
        private boolean southLatitude;
        
        /**
         * 经度半球 (bit3)
         * false: 东经, true: 西经
         */
        private boolean westLongitude;
        
        /**
         * 车辆油路状态 (bit10)
         * false: 正常, true: 断开
         */
        private boolean oilCutOff;
        
        // ========== 位置数据 ==========
        
        /**
         * 纬度 (DWORD)
         * 以度为单位的纬度值，精确到百万分之一度
         */
        private double latitude;
        
        /**
         * 经度 (DWORD)
         * 以度为单位的经度值，精确到百万分之一度
         */
        private double longitude;
        
        /**
         * 高程 (WORD)
         * 海拔高度，单位为米(m)
         */
        private int altitude;
        
        /**
         * 速度 (WORD)
         * 单位: km/h
         */
        private double speed;
        
        /**
         * 方向 (WORD)
         * 0-359，正北为0，顺时针
         */
        private int direction;
        
        /**
         * 时间 (BCD[6])
         * 格式: YY-MM-DD-hh:mm:ss (GMT+8)
         */
        private String time;
        
        // ========== 位置附加信息项列表 ==========
        
        /**
         * 位置附加信息项列表
         * 由各位置附加信息项组合，也可没有
         */
        private List<AdditionalInfo> additionalInfoList;
    }
    
    /**
     * 位置附加信息项（表19、表20）
     */
    @Data
    public static class AdditionalInfo {
        /**
         * 附加信息ID (BYTE)
         * 1~255
         */
        private int id;
        
        /**
         * 附加信息长度 (BYTE)
         */
        private int length;
        
        /**
         * 附加信息内容
         * 附加信息定义见表20
         */
        private byte[] content;
        
        /**
         * 描述信息（解析后的说明）
         */
        private String description;
        
        /**
         * 解析后的值（如果适用）
         */
        private Object parsedValue;
    }
}

