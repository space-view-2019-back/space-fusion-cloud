package com.ht.cloud.netty.encoder;

import com.ht.cloud.netty.dto.response.Msg8001CommonResponse;
import com.ht.cloud.netty.dto.response.Msg8100RegisterResponse;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

/**
 * MessageEncoder 测试类
 * 
 * 验证JT/T 808消息编码的正确性
 * 
 * @author GPS解析系统
 */
public class MessageEncoderTest {
    
    /**
     * 测试BCD码转换
     * 
     * 根据JT/T 808协议示例进行验证
     */
    @Test
    public void testBcdConversion() {
        System.out.println("========== BCD码转换测试 ==========\n");
        
        // 测试用例1：心跳包的设备号
        testBcd("085750216289", "08 57 50 21 62 89");
        
        // 测试用例2：注册包的设备号
        testBcd("018855485015", "01 88 55 48 50 15");
        
        // 测试用例3：位置上报的设备号
        testBcd("685750216289", "68 57 50 21 62 89");
        
        // 测试用例4：带前导零的短号码
        testBcd("123456", "00 00 00 12 34 56");
        
        // 测试用例5：11位号码（补前导零）
        testBcd("13912345678", "01 39 12 34 56 78");
    }
    
    /**
     * 测试鉴权码编码
     * 
     * 鉴权码是ASCII编码，不是BCD码
     */
    @Test
    public void testAuthCodeEncoding() {
        System.out.println("\n========== 鉴权码编码测试 ==========\n");
        
        // 根据协议示例：鉴权码 "1552955987470" → 31353532393535393837343730
        String authCode1 = "1552955987470";
        testAuthCode(authCode1, "31 35 35 32 39 35 35 39 38 37 34 37 30");
        
        // 测试用例2
        String authCode2 = "285111";
        testAuthCode(authCode2, "32 38 35 31 31 31");
    }
    
    /**
     * 测试完整消息编码（8001通用应答）
     * 
     * 验证消息头、消息体、校验码的正确性
     */
    @Test
    public void testEncode8001() {
        System.out.println("\n========== 8001通用应答编码测试 ==========\n");
        
        // 心跳应答示例
        // 预期: 7e 8001 0005 085750216289 XXXX 0001 0002 00 XX 7e
        //       其中XXXX是平台流水号，最后的XX是校验码
        String phoneNumber = "085750216289";
        Msg8001CommonResponse response = new Msg8001CommonResponse(0x0001, 0x0002, 0x00);
        
        byte[] encoded = MessageEncoder.encode8001CommonResponse(phoneNumber, response);
        
        System.out.println("设备号: " + phoneNumber);
        System.out.println("应答流水号: 0x0001");
        System.out.println("应答消息ID: 0x0002 (心跳)");
        System.out.println("结果: 0x00 (成功)\n");
        
        if (encoded != null) {
            System.out.print("编码结果: ");
            printHex(encoded);
            System.out.println("\n");
            
            // 解析验证
            System.out.println("解析验证:");
            System.out.printf("  起始标识: 0x%02X (预期: 0x7E)\n", encoded[0] & 0xFF);
            System.out.printf("  结束标识: 0x%02X (预期: 0x7E)\n", encoded[encoded.length - 1] & 0xFF);
        }
    }
    
    /**
     * 测试完整消息编码（8100注册应答）
     */
    @Test
    public void testEncode8100() {
        System.out.println("\n========== 8100注册应答编码测试 ==========\n");
        
        // 注册应答示例
        String phoneNumber = "018855485015";
        String authCode = "1552955987470";
        Msg8100RegisterResponse response = Msg8100RegisterResponse.success(0x0025, authCode);
        
        byte[] encoded = MessageEncoder.encode8100RegisterResponse(phoneNumber, response);
        
        System.out.println("设备号: " + phoneNumber);
        System.out.println("应答流水号: 0x0025");
        System.out.println("结果: 0x00 (成功)");
        System.out.println("鉴权码: " + authCode + "\n");
        
        if (encoded != null) {
            System.out.print("编码结果: ");
            printHex(encoded);
            System.out.println("\n");
            
            // 解析验证
            System.out.println("解析验证:");
            System.out.printf("  起始标识: 0x%02X (预期: 0x7E)\n", encoded[0] & 0xFF);
            System.out.printf("  结束标识: 0x%02X (预期: 0x7E)\n", encoded[encoded.length - 1] & 0xFF);
        }
    }
    
    // ========== 辅助方法 ==========
    
    /**
     * 测试BCD码转换
     */
    private void testBcd(String input, String expected) {
        try {
            // 使用反射调用私有方法
            java.lang.reflect.Method method = MessageEncoder.class.getDeclaredMethod("stringToBcd", String.class, int.class);
            method.setAccessible(true);
            byte[] bcd = (byte[]) method.invoke(null, input, 6);
            
            System.out.println("输入: " + input);
            System.out.print("BCD码: ");
            printHex(bcd);
            System.out.println("\n预期: " + expected);
            
            // 验证
            String actual = bytesToHexString(bcd);
            String exp = expected.replace(" ", "");
            boolean pass = actual.equalsIgnoreCase(exp);
            System.out.println("结果: " + (pass ? "✅ 通过" : "❌ 失败"));
            System.out.println();
            
        } catch (Exception e) {
            System.err.println("测试失败: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    /**
     * 测试鉴权码编码
     */
    private void testAuthCode(String authCode, String expected) {
        byte[] encoded = authCode.getBytes(StandardCharsets.UTF_8);
        
        System.out.println("鉴权码: " + authCode);
        System.out.print("ASCII码: ");
        printHex(encoded);
        System.out.println("\n预期: " + expected);
        
        // 验证
        String actual = bytesToHexString(encoded);
        String exp = expected.replace(" ", "");
        boolean pass = actual.equalsIgnoreCase(exp);
        System.out.println("结果: " + (pass ? "✅ 通过" : "❌ 失败"));
        System.out.println();
    }
    
    /**
     * 打印十六进制
     */
    private void printHex(byte[] data) {
        for (byte b : data) {
            System.out.printf("%02X ", b & 0xFF);
        }
    }
    
    /**
     * 字节数组转十六进制字符串
     */
    private String bytesToHexString(byte[] data) {
        StringBuilder sb = new StringBuilder();
        for (byte b : data) {
            sb.append(String.format("%02X", b & 0xFF));
        }
        return sb.toString();
    }
}

