package com.ht.cloud.netty.parser;

import com.ht.cloud.netty.dto.Msg0200LocationInfo;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * ByteFieldParser 测试类
 * 演示注解式解析器的使用
 */
@Slf4j
class ByteFieldParserTest {
    
    /**
     * 测试位置信息解析（0x0200）
     */
    @Test
    void testParseLocationInfo() {
        // 构造测试数据（28字节的位置基本信息）
        byte[] testData = buildTestLocationData();
        
        // 使用注解解析器解析
        Msg0200LocationInfo locationInfo = ByteFieldParser.parse(testData, Msg0200LocationInfo.class);
        
        // 验证解析结果
        assertNotNull(locationInfo);
        
        // 验证基本字段
        assertEquals(0x00000001, locationInfo.getAlarmFlag()); // 紧急报警
        assertEquals(0x00000003, locationInfo.getStatus());    // ACC开 + 已定位
        assertEquals(39.908722, locationInfo.getLatitude(), 0.000001);  // 北京纬度
        assertEquals(116.397470, locationInfo.getLongitude(), 0.000001); // 北京经度
        assertEquals(50, locationInfo.getAltitude());
        assertEquals(60.5, locationInfo.getSpeed(), 0.1);
        assertEquals(180, locationInfo.getDirection());
        assertEquals("2024-01-15-14:30:45", locationInfo.getTime());
        
        // 验证状态位
        assertTrue(locationInfo.isAccOn());
        assertTrue(locationInfo.isPositioned());
        assertFalse(locationInfo.isSouthLatitude());
        assertFalse(locationInfo.isWestLongitude());
        
        // 验证报警位
        assertTrue(locationInfo.isEmergencyAlarm());
        assertFalse(locationInfo.isOverspeedAlarm());
        
        log.info("位置信息解析测试通过！");
        log.info("位置: {}, {}", locationInfo.getLatitude(), locationInfo.getLongitude());
        log.info("速度: {}km/h, 方向: {}°", locationInfo.getSpeed(), locationInfo.getDirection());
        log.info("时间: {}", locationInfo.getTime());
    }
    
    /**
     * 测试报警标志位提取
     */
    @Test
    void testAlarmFlags() {
        byte[] testData = buildTestLocationData();
        testData[0] = (byte) 0x00;
        testData[1] = (byte) 0x00;
        testData[2] = (byte) 0x00;
        testData[3] = (byte) 0x07; // 紧急报警 + 超速 + 疲劳驾驶
        
        Msg0200LocationInfo locationInfo = ByteFieldParser.parse(testData, Msg0200LocationInfo.class);
        
        assertNotNull(locationInfo);
        assertTrue(locationInfo.isEmergencyAlarm());
        assertTrue(locationInfo.isOverspeedAlarm());
        assertTrue(locationInfo.isFatigueDriving());
        assertFalse(locationInfo.isDangerWarning());
        
        log.info("报警标志位测试通过！");
    }
    
    /**
     * 测试状态位提取
     */
    @Test
    void testStatusFlags() {
        byte[] testData = buildTestLocationData();
        // 设置状态: ACC开(bit0) + 已定位(bit1) + 南纬(bit2) + 西经(bit3)
        testData[4] = (byte) 0x00;
        testData[5] = (byte) 0x00;
        testData[6] = (byte) 0x00;
        testData[7] = (byte) 0x0F; // 二进制: 0000 1111
        
        Msg0200LocationInfo locationInfo = ByteFieldParser.parse(testData, Msg0200LocationInfo.class);
        
        assertNotNull(locationInfo);
        assertTrue(locationInfo.isAccOn());
        assertTrue(locationInfo.isPositioned());
        assertTrue(locationInfo.isSouthLatitude());
        assertTrue(locationInfo.isWestLongitude());
        
        log.info("状态位测试通过！");
    }
    
    /**
     * 测试缩放因子
     */
    @Test
    void testScaleFactor() {
        byte[] testData = buildTestLocationData();
        
        Msg0200LocationInfo locationInfo = ByteFieldParser.parse(testData, Msg0200LocationInfo.class);
        
        assertNotNull(locationInfo);
        
        // 速度原始值: 605 (0x025D)，缩放因子: 10，结果: 60.5 km/h
        assertEquals(60.5, locationInfo.getSpeed(), 0.1);
        
        // 经纬度原始值需要÷1000000
        assertTrue(locationInfo.getLatitude() > 0 && locationInfo.getLatitude() < 90);
        assertTrue(locationInfo.getLongitude() > 0 && locationInfo.getLongitude() < 180);
        
        log.info("缩放因子测试通过！");
    }
    
    /**
     * 测试BCD时间解析
     */
    @Test
    void testBcdTimeParser() {
        byte[] testData = buildTestLocationData();
        
        Msg0200LocationInfo locationInfo = ByteFieldParser.parse(testData, Msg0200LocationInfo.class);
        
        assertNotNull(locationInfo);
        assertNotNull(locationInfo.getTime());
        assertTrue(locationInfo.getTime().startsWith("20")); // 世纪位
        assertTrue(locationInfo.getTime().contains("-"));
        assertTrue(locationInfo.getTime().contains(":"));
        
        log.info("BCD时间解析测试通过！时间: {}", locationInfo.getTime());
    }
    
    /**
     * 测试数据长度不足的情况
     */
    @Test
    void testInsufficientData() {
        byte[] shortData = new byte[10]; // 只有10字节，不足28字节
        
        Msg0200LocationInfo locationInfo = ByteFieldParser.parse(shortData, Msg0200LocationInfo.class);
        
        // 应该返回null或部分字段为null（这取决于required标记）
        // 由于数据长度不足，部分字段可能无法解析
        assertNotNull(locationInfo); // 对象会创建，但部分字段可能为null
        log.info("数据长度不足测试通过！解析结果: {}", locationInfo != null ? "对象已创建" : "解析失败");
    }
    
    /**
     * 构造测试用的位置信息数据（28字节）
     * 模拟真实的JT/T 808位置信息
     */
    private byte[] buildTestLocationData() {
        byte[] data = new byte[28];
        int offset = 0;
        
        // 1. 报警标志 (DWORD, 4字节) - 0x00000001 (紧急报警)
        data[offset++] = 0x00;
        data[offset++] = 0x00;
        data[offset++] = 0x00;
        data[offset++] = 0x01;
        
        // 2. 状态 (DWORD, 4字节) - 0x00000003 (ACC开 + 已定位)
        data[offset++] = 0x00;
        data[offset++] = 0x00;
        data[offset++] = 0x00;
        data[offset++] = 0x03;
        
        // 3. 纬度 (DWORD, 4字节) - 39.908722° = 39908722
        // 0x0260F0B2 = 39908722
        data[offset++] = 0x02;
        data[offset++] = 0x60;
        data[offset++] = (byte) 0xF0;
        data[offset++] = (byte) 0xB2;
        
        // 4. 经度 (DWORD, 4字节) - 116.397470° = 116397470
        // 0x06F0412E = 116397470
        data[offset++] = 0x06;
        data[offset++] = (byte) 0xF0;
        data[offset++] = 0x41;
        data[offset++] = 0x2E;
        
        // 5. 高程 (WORD, 2字节) - 50米
        data[offset++] = 0x00;
        data[offset++] = 0x32;
        
        // 6. 速度 (WORD, 2字节) - 60.5 km/h = 605 (0.1km/h单位)
        // 0x025D = 605
        data[offset++] = 0x02;
        data[offset++] = 0x5D;
        
        // 7. 方向 (WORD, 2字节) - 180度
        data[offset++] = 0x00;
        data[offset++] = (byte) 0xB4;
        
        // 8. 时间 (BCD[6], 6字节) - 24-01-15-14-30-45
        data[offset++] = 0x24; // 年: 2024
        data[offset++] = 0x01; // 月: 01
        data[offset++] = 0x15; // 日: 15
        data[offset++] = 0x14; // 时: 14
        data[offset++] = 0x30; // 分: 30
        data[offset++] = 0x45; // 秒: 45
        
        return data;
    }
}

