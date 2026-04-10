package com.ht.cloud.utils.gps;

import com.ht.cloud.model.dto.gps.AdditionalInfo;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;

/**
 * 位置附加信息解析工具类
 * 
 * 用于解析JT/T 808位置信息汇报中的附加信息项
 * 附加信息是动态长度的，格式：ID(1字节) + 长度(1字节) + 内容(n字节)
 * 
 * @author GPS解析系统
 */
@Slf4j
public class AdditionalInfoParser {
    
    /**
     * 解析位置附加信息项列表
     * 
     * @param body 消息体
     * @param startOffset 附加信息起始偏移量（通常是28）
     * @return 附加信息列表
     */
    public static List<AdditionalInfo> parse(byte[] body, int startOffset) {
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
                
                // 根据ID解析具体内容
                parseContent(info);
                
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
     * 解析附加信息具体内容（JT/T 808 表20）
     */
    private static void parseContent(AdditionalInfo info) {
        int id = info.getId();
        byte[] content = info.getContent();
        
        try {
            switch (id) {
                case 0x01: // 里程，DWORD，1/10km
                    if (content.length == 4) {
                        long mileageRaw = readDWord(content, 0);
                        double mileage = mileageRaw / 10.0;
                        info.setDescription("里程: " + mileage + " km");
                        info.setParsedValue(mileage);
                    }
                    break;
                    
                case 0x02: // 油量，WORD，1/10L
                    if (content.length == 2) {
                        int fuelRaw = readWord(content, 0);
                        double fuel = fuelRaw / 10.0;
                        info.setDescription("油量: " + fuel + " L");
                        info.setParsedValue(fuel);
                    }
                    break;
                    
                case 0x30: // 网络信号强度
                    if (content.length == 1) {
                        int signal = content[0] & 0xFF;
                        info.setDescription("网络信号强度: " + signal);
                        info.setParsedValue(signal);
                    }
                    break;
                    
                case 0x31: // GNSS定位卫星数
                    if (content.length == 1) {
                        int satellites = content[0] & 0xFF;
                        info.setDescription("GNSS卫星数: " + satellites);
                        info.setParsedValue(satellites);
                    }
                    break;
                    
                case 0xEB: // BSJ扩展数据
                    info.setDescription("BSJ扩展数据（兼容2929扩展协议）");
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
     * 读取WORD（2字节，大端序）
     */
    private static int readWord(byte[] data, int offset) {
        return ((data[offset] & 0xFF) << 8) | (data[offset + 1] & 0xFF);
    }
    
    /**
     * 读取DWORD（4字节，大端序）
     */
    private static long readDWord(byte[] data, int offset) {
        return ((data[offset] & 0xFFL) << 24)
                | ((data[offset + 1] & 0xFFL) << 16)
                | ((data[offset + 2] & 0xFFL) << 8)
                | (data[offset + 3] & 0xFFL);
    }
}

