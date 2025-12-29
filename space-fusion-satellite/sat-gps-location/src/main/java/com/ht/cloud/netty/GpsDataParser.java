package com.ht.cloud.netty;
import com.ht.cloud.netty.handler.MessageHandler;
import com.ht.cloud.netty.handler.MessageHandlerFactory;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;

/**
 * GPS数据解析器
 * 解析符合JT/T 794协议格式的数据
 * 
 * 协议格式：标识位(0x7E) + 消息头 + 消息体 + 校验码 + 标识位(0x7E)
 * 
 * 支持多种消息类型，通过消息处理器工厂动态分发
 */
@Slf4j
public class GpsDataParser {
    
    /**
     * 解析GPS数据
     * 
     * @param data 原始数据（包含0x7E标识位）
     * @return 解析后的GPS数据对象
     */
    public GpsData parse(byte[] data) {
        if (data == null || data.length < 13) {
            log.error("数据长度不足，无法解析，最小长度应为13字节");
            return null;
        }
        
        try {
            // 1. 验证起始和结束标志 0x7E
            if (data[0] != 0x7E || data[data.length - 1] != 0x7E) {
                log.error("数据格式错误：缺少0x7E标志位");
                return null;
            }
            
            // 2. 提取消息内容（去掉首尾的0x7E标识位）
            byte[] messageData = new byte[data.length - 2];
            System.arraycopy(data, 1, messageData, 0, data.length - 2);
            
            // 3. 转义还原处理（使用EscapeUtils工具类）
            // 0x7d 0x02 -> 0x7e
            // 0x7d 0x01 -> 0x7d
            byte[] unescapedData = EscapeUtils.unescape(messageData);
            
            // 4. 提取校验码（最后一个字节）
            if (unescapedData.length < 13) {
                log.error("转义还原后数据长度不足");
                return null;
            }
            
            byte receivedChecksum = unescapedData[unescapedData.length - 1];
            
            // 5. 计算校验码（使用EscapeUtils工具类进行XOR异或运算）
            byte calculatedChecksum = EscapeUtils.calculateChecksum(unescapedData, 0, unescapedData.length - 1);
            
            // 6. 验证校验码
            if (receivedChecksum != calculatedChecksum) {
                log.warn("校验码不匹配！接收: 0x{}, 计算: 0x{}", 
                    String.format("%02X", receivedChecksum & 0xFF),
                    String.format("%02X", calculatedChecksum & 0xFF));
            }
            
            // 7. 解析消息头和消息体
            return parseMessage(unescapedData, receivedChecksum);
            
        } catch (Exception e) {
            log.error("解析数据时发生异常", e);
            return null;
        }
    }
    
    /**
     * 解析消息（消息头 + 消息体）
     * 
     * @param data 转义还原后的数据（不含首尾0x7E，但包含校验码）
     * @param checksum 校验码
     * @return GPS数据对象
     */
    private GpsData parseMessage(byte[] data, byte checksum) {
        GpsData gpsData = new GpsData();
        gpsData.setChecksum(checksum);
        
        int offset = 0;
        
        // ========== 解析消息头 ==========
        
        // 1. 消息ID (WORD，2字节，大端序)
        // 起始字节：0
        int messageId = readWord(data, offset);
        gpsData.setMessageId(messageId);
        offset += 2;
        
        // 2. 消息体属性 (WORD，2字节，大端序)
        // 起始字节：2
        int bodyProperties = readWord(data, offset);
        gpsData.setBodyProperties(bodyProperties);
        offset += 2;
        
        // 解析消息体属性的各个字段
        // bit0-bit9: 消息体长度
        int bodyLength = bodyProperties & 0x03FF;
        gpsData.setBodyLength(bodyLength);
        
        // bit10-bit12: 数据加密方式 (0=不加密, 1=RSA加密)
        int encryptionType = (bodyProperties >> 10) & 0x07;
        gpsData.setEncryptionType(encryptionType);
        
        // bit13: 分包标识 (0=未分包, 1=分包)
        boolean isSubPackage = ((bodyProperties >> 13) & 0x01) == 1;
        gpsData.setSubPackage(isSubPackage);
        
        // bit14-bit15: 保留
        
        // 3. 终端手机号 (BCD[6]，6字节，12位BCD码)
        // 起始字节：4
        // 根据安装终端自身的手机号转换。手机号不足12位，则在前补充数字0，
        // 大陆手机号补充数字0，港澳台则根据其区号进行位数补充
        byte[] phoneBytes = new byte[6];
        System.arraycopy(data, offset, phoneBytes, 0, 6);
        String phoneNumber = bcdToString(phoneBytes);
        gpsData.setPhoneNumber(phoneNumber);
        offset += 6;
        
        // 4. 消息流水号 (WORD，2字节，大端序)
        // 起始字节：10
        // 按发送顺序从0开始循环累加
        int serialNumber = readWord(data, offset);
        gpsData.setSerialNumber(serialNumber);
        offset += 2;
        
        // 5. 消息包封装项（可选，仅当分包标识为1时存在）
        // 起始字节：12
        if (isSubPackage) {
            if (offset + 4 <= data.length - 1) {
                // 消息总包数 (WORD，2字节)
                int totalPackages = readWord(data, offset);
                gpsData.setTotalPackages(totalPackages);
                offset += 2;
                
                // 包序号 (WORD，2字节，从1开始)
                int packageSequence = readWord(data, offset);
                gpsData.setPackageSequence(packageSequence);
                offset += 2;
                
                log.debug("分包消息：包序号={}/{}", packageSequence, totalPackages);
            } else {
                log.warn("消息体属性标识分包，但数据长度不足以包含消息包封装项");
            }
        }
        
        // ========== 解析消息体 ==========
        
        // 消息体长度由消息体属性中的bit0-bit9确定
        int bodyStartOffset = offset;
        int bodyEndOffset = data.length - 1; // 最后一个字节是校验码
        int actualBodyLength = bodyEndOffset - bodyStartOffset;
        
        if (actualBodyLength > 0) {
            // 检查实际消息体长度是否与消息体属性中声明的长度一致
            if (actualBodyLength != bodyLength) {
                log.warn("消息体长度不匹配！属性声明={}, 实际={}", bodyLength, actualBodyLength);
            }
            
            byte[] body = new byte[actualBodyLength];
            System.arraycopy(data, bodyStartOffset, body, 0, actualBodyLength);
            gpsData.setBody(body);
            
            // ========== 根据消息ID调用专门的处理器 ==========
            // 检查是否有对应的消息处理器
            MessageHandler handler = MessageHandlerFactory.getHandler(messageId);
            if (handler != null) {
                log.debug("找到消息处理器: 0x{} -> {}", 
                    String.format("%04X", messageId), 
                    handler.getClass().getSimpleName());
                
                // 调用处理器解析消息体
                Object parsedBody = handler.parseMessageBody(body, gpsData);
                gpsData.setParsedMessageBody(parsedBody);
                
                log.debug("消息体解析完成: 0x{}", String.format("%04X", messageId));
            } else {
                log.debug("消息ID 0x{} 暂无专门的处理器，保留原始消息体", 
                    String.format("%04X", messageId));
            }
        } else {
            log.debug("消息体长度为0，这是一个没有消息体的消息");
        }
        
        return gpsData;
    }
    
    /**
     * 读取WORD类型数据（2字节，大端序）
     * 先传递高八位，再传递低八位
     * 
     * @param data 数据数组
     * @param offset 偏移量
     * @return WORD值
     */
    private int readWord(byte[] data, int offset) {
        return ((data[offset] & 0xFF) << 8) | (data[offset + 1] & 0xFF);
    }
    
    /**
     * 读取DWORD类型数据（4字节，大端序）
     * 先传递高24位，然后传递高16位，在传递高八位，最后传递低八位
     * 
     * 注意：此方法为协议预留，当需要解析DWORD类型字段时使用
     * 
     * @param data 数据数组
     * @param offset 偏移量
     * @return DWORD值
     */
    @SuppressWarnings("unused")
    private long readDWord(byte[] data, int offset) {
        return ((data[offset] & 0xFFL) << 24) 
             | ((data[offset + 1] & 0xFFL) << 16) 
             | ((data[offset + 2] & 0xFFL) << 8) 
             | (data[offset + 3] & 0xFFL);
    }
    
    /**
     * BCD码转字符串
     * 8421码，每个字节的高4位和低4位分别表示一个十进制数字
     * 
     * @param bcd BCD码字节数组
     * @return 转换后的字符串
     */
    private String bcdToString(byte[] bcd) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bcd) {
            int high = (b >> 4) & 0x0F; // 高4位
            int low = b & 0x0F;          // 低4位
            sb.append(high);
            sb.append(low);
        }
        return sb.toString();
    }
    
    /**
     * GPS数据实体类
     * 包含完整的消息头和消息体信息
     */
    @Data
    public static class GpsData {
        // ========== 消息头字段 ==========
        
        /**
         * 消息ID (WORD)
         * 标识消息的类型
         */
        private int messageId;
        
        /**
         * 消息体属性 (WORD)
         * bit0-bit9: 消息体长度
         * bit10-bit12: 数据加密方式
         * bit13: 分包标识
         * bit14-bit15: 保留
         */
        private int bodyProperties;
        
        /**
         * 消息体长度
         * 从消息体属性中提取（bit0-bit9）
         */
        private int bodyLength;
        
        /**
         * 数据加密方式
         * 从消息体属性中提取（bit10-bit12）
         * 0: 不加密
         * 1: RSA加密
         */
        private int encryptionType;
        
        /**
         * 分包标识
         * 从消息体属性中提取（bit13）
         * false: 未分包
         * true: 消息体为长消息，进行分包发送处理
         */
        private boolean isSubPackage;
        
        /**
         * 终端手机号 (BCD[6])
         * 根据安装终端自身的手机号转换
         * 手机号不足12位，则在前补充数字0
         */
        private String phoneNumber;
        
        /**
         * 消息流水号 (WORD)
         * 按发送顺序从0开始循环累加
         */
        private int serialNumber;
        
        // ========== 消息包封装项（仅当分包时存在）==========
        
        /**
         * 消息总包数 (WORD)
         * 该消息分包后的总包数
         */
        private Integer totalPackages;
        
        /**
         * 包序号 (WORD)
         * 从1开始
         */
        private Integer packageSequence;
        
        // ========== 消息体 ==========
        
        /**
         * 消息体
         * 具体的业务数据内容（原始字节数组）
         */
        private byte[] body;
        
        /**
         * 解析后的消息体对象
         * 如果有对应的消息处理器，这里会存储解析后的结构化数据
         * 例如：
         * - 0x0200 -> LocationInfoHandler.LocationInfo
         * - 0x0100 -> TerminalRegisterInfo (未来实现)
         * 如果没有对应的处理器，此字段为null
         */
        private Object parsedMessageBody;
        
        // ========== 校验码 ==========
        
        /**
         * 校验码 (BYTE)
         * 从消息头开始，同后一字节异或，直到校验码前一个字节
         */
        private byte checksum;
    }
}
