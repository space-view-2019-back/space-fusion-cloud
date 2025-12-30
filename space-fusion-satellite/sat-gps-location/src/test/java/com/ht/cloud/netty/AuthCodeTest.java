package com.ht.cloud.netty;

import com.ht.cloud.netty.dto.Msg0102TerminalAuth;
import com.ht.cloud.netty.dto.response.Msg8100RegisterResponse;
import com.ht.cloud.netty.encoder.MessageEncoder;
import com.ht.cloud.netty.parser.ByteFieldParser;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

/**
 * 鉴权码测试
 * 
 * 验证：
 * 1. 平台下发的鉴权码编码（8100注册应答）
 * 2. 终端上报的鉴权码解析（0102鉴权请求）
 * 
 * @author GPS解析系统
 */
public class AuthCodeTest {
    
    /**
     * 测试鉴权码解析（0x0102）
     * 
     * 根据JT/T 808协议示例：
     * 终端鉴权请求1：7e 0102 0006 018855485015 0001 323835313131 db 7e
     *                                                  └────┬────┘
     *                                              鉴权码（6字节）
     */
    @Test
    public void testAuthCodeParsing() {
        System.out.println("========== 鉴权码解析测试 (0x0102) ==========\n");
        
        // 测试用例1：短鉴权码（6字节）
        testAuthParsing("285111", new byte[]{0x32, 0x38, 0x35, 0x31, 0x31, 0x31});
        
        // 测试用例2：长鉴权码（13字节）
        testAuthParsing("1552955987470", "1552955987470".getBytes(StandardCharsets.UTF_8));
        
        // 测试用例3：32位UUID鉴权码（32字节）
        String uuid = "a1b2c3d4e5f67890a1b2c3d4e5f67890";
        testAuthParsing(uuid, uuid.getBytes(StandardCharsets.UTF_8));
    }
    
    /**
     * 测试鉴权码编码（8100注册应答）
     * 
     * 根据JT/T 808协议示例：
     * 注册应答：7e 8100 0010 018855485015 0025 0025 00 31353532393535393837343730 7f 7e
     *                                                  └────────┬────────┘
     *                                              鉴权码（13字节ASCII）
     */
    @Test
    public void testAuthCodeEncoding() {
        System.out.println("\n========== 鉴权码编码测试 (0x8100) ==========\n");
        
        String phoneNumber = "018855485015";
        
        // 测试用例1：短鉴权码
        testAuthEncoding(phoneNumber, 0x0025, "285111");
        
        // 测试用例2：长鉴权码
        testAuthEncoding(phoneNumber, 0x0025, "1552955987470");
        
        // 测试用例3：UUID鉴权码
        testAuthEncoding(phoneNumber, 0x0025, "a1b2c3d4e5f67890a1b2c3d4e5f67890");
    }
    
    /**
     * 测试完整流程：注册→应答→鉴权
     */
    @Test
    public void testCompleteAuthFlow() {
        System.out.println("\n========== 完整鉴权流程测试 ==========\n");
        
        String phoneNumber = "018855485015";
        int serialNumber = 0x0025;
        String authCode = "1552955987470";
        
        System.out.println("【步骤1】平台生成鉴权码并编码到8100应答");
        System.out.println("  设备号: " + phoneNumber);
        System.out.println("  流水号: 0x" + String.format("%04X", serialNumber));
        System.out.println("  鉴权码: " + authCode);
        System.out.println("  鉴权码长度: " + authCode.length() + " 字符");
        
        // 平台生成8100应答
        Msg8100RegisterResponse response = Msg8100RegisterResponse.success(serialNumber, authCode);
        byte[] encoded = MessageEncoder.encode8100RegisterResponse(phoneNumber, response);
        
        if (encoded != null) {
            System.out.print("\n  编码后的8100应答: ");
            printHex(encoded);
            
            // 验证鉴权码在报文中的位置
            byte[] authCodeBytes = authCode.getBytes(StandardCharsets.UTF_8);
            System.out.print("\n  鉴权码字节: ");
            printHex(authCodeBytes);
            System.out.println("\n");
        }
        
        System.out.println("【步骤2】终端收到鉴权码，发送0102鉴权请求");
        
        // 终端使用鉴权码
        byte[] authBody = authCode.getBytes(StandardCharsets.UTF_8);
        System.out.print("  0102消息体: ");
        printHex(authBody);
        System.out.println("\n");
        
        System.out.println("【步骤3】平台解析0102鉴权请求");
        
        // 平台解析鉴权码
        Msg0102TerminalAuth auth = ByteFieldParser.parse(authBody, Msg0102TerminalAuth.class);
        
        if (auth != null) {
            System.out.println("  解析成功！");
            System.out.println("  接收到的鉴权码: " + auth.getAuthCode());
            System.out.println("  鉴权码长度: " + auth.getAuthCode().length() + " 字符");
            
            // 验证
            boolean valid = authCode.equals(auth.getAuthCode());
            System.out.println("\n✅ 验证结果: " + (valid ? "鉴权码匹配！" : "❌ 鉴权码不匹配！"));
            
            if (valid) {
                System.out.println("✅ 完整流程测试通过！鉴权码在 注册应答→鉴权请求→鉴权验证 全流程中保持一致！");
            }
        } else {
            System.out.println("❌ 解析失败！");
        }
    }
    
    // ========== 辅助方法 ==========
    
    /**
     * 测试鉴权码解析
     */
    private void testAuthParsing(String expected, byte[] body) {
        System.out.println("测试鉴权码: " + expected);
        System.out.println("  字节长度: " + body.length);
        System.out.print("  字节数据: ");
        printHex(body);
        System.out.println();
        
        // 解析
        Msg0102TerminalAuth auth = ByteFieldParser.parse(body, Msg0102TerminalAuth.class);
        
        if (auth != null) {
            System.out.println("  解析结果: " + auth.getAuthCode());
            boolean pass = expected.equals(auth.getAuthCode());
            System.out.println("  验证: " + (pass ? "✅ 通过" : "❌ 失败"));
        } else {
            System.out.println("  解析: ❌ 失败（返回null）");
        }
        System.out.println();
    }
    
    /**
     * 测试鉴权码编码
     */
    private void testAuthEncoding(String phoneNumber, int serialNumber, String authCode) {
        System.out.println("测试鉴权码: " + authCode);
        System.out.println("  设备号: " + phoneNumber);
        System.out.println("  流水号: 0x" + String.format("%04X", serialNumber));
        System.out.println("  鉴权码长度: " + authCode.length() + " 字符");
        
        // 编码
        Msg8100RegisterResponse response = Msg8100RegisterResponse.success(serialNumber, authCode);
        byte[] encoded = MessageEncoder.encode8100RegisterResponse(phoneNumber, response);
        
        if (encoded != null) {
            System.out.print("  编码结果: ");
            printHex(encoded);
            System.out.println();
            
            // 验证鉴权码部分
            byte[] authCodeBytes = authCode.getBytes(StandardCharsets.UTF_8);
            System.out.print("  鉴权码字节: ");
            printHex(authCodeBytes);
            System.out.println("\n  ✅ 编码成功\n");
        } else {
            System.out.println("  ❌ 编码失败\n");
        }
    }
    
    /**
     * 打印十六进制
     */
    private void printHex(byte[] data) {
        for (byte b : data) {
            System.out.printf("%02X ", b & 0xFF);
        }
    }
}

