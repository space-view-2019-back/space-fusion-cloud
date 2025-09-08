package com.sf.process.utils;

import cn.hutool.core.util.IdUtil;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 雪花ID测试
 *
 * @author system
 * @since 2025-01-15
 */
@Slf4j
@SpringBootTest
@ActiveProfiles("test")
public class SnowflakeIdTest {

    /**
     * 测试雪花ID字符串生成
     */
    @Test
    public void testSnowflakeStringId() {
        // 生成多个雪花ID字符串
        Set<String> idSet = new HashSet<>();
        
        for (int i = 0; i < 1000; i++) {
            String id = IdUtil.getSnowflakeNextIdStr();
            assertNotNull(id);
            assertFalse(id.isEmpty());
            assertTrue(id.matches("\\d+"), "雪花ID应该只包含数字字符");
            
            // 确保唯一性
            assertFalse(idSet.contains(id), "雪花ID应该是唯一的");
            idSet.add(id);
            
            log.debug("生成的雪花ID: {}", id);
        }
        
        log.info("成功生成了 {} 个唯一的雪花ID字符串", idSet.size());
        assertEquals(1000, idSet.size());
    }

    /**
     * 测试雪花ID数字生成
     */
    @Test
    public void testSnowflakeNumberId() {
        // 生成多个雪花ID数字
        Set<Long> idSet = new HashSet<>();
        
        for (int i = 0; i < 1000; i++) {
            Long id = IdUtil.getSnowflakeNextId();
            assertNotNull(id);
            assertTrue(id > 0, "雪花ID应该是正数");
            
            // 确保唯一性
            assertFalse(idSet.contains(id), "雪花ID应该是唯一的");
            idSet.add(id);
            
            log.debug("生成的雪花ID: {}", id);
        }
        
        log.info("成功生成了 {} 个唯一的雪花ID数字", idSet.size());
        assertEquals(1000, idSet.size());
    }

    /**
     * 测试BPMN中使用的ID格式
     */
    @Test
    public void testBpmnIdFormat() {
        // 测试各种BPMN元素的ID格式
        String definitionId = "Definitions_" + IdUtil.getSnowflakeNextIdStr();
        String processId = "Process_" + IdUtil.getSnowflakeNextIdStr();
        String startEventId = "StartEvent_" + IdUtil.getSnowflakeNextIdStr();
        String userTaskId = "UserTask_" + IdUtil.getSnowflakeNextIdStr();
        String gatewayId = "Gateway_" + IdUtil.getSnowflakeNextIdStr();
        String serviceTaskId = "ServiceTask_" + IdUtil.getSnowflakeNextIdStr();
        String endEventId = "EndEvent_" + IdUtil.getSnowflakeNextIdStr();
        String sequenceFlowId = "SequenceFlow_" + IdUtil.getSnowflakeNextIdStr();
        
        // 验证ID格式
        assertTrue(definitionId.startsWith("Definitions_"));
        assertTrue(processId.startsWith("Process_"));
        assertTrue(startEventId.startsWith("StartEvent_"));
        assertTrue(userTaskId.startsWith("UserTask_"));
        assertTrue(gatewayId.startsWith("Gateway_"));
        assertTrue(serviceTaskId.startsWith("ServiceTask_"));
        assertTrue(endEventId.startsWith("EndEvent_"));
        assertTrue(sequenceFlowId.startsWith("SequenceFlow_"));
        
        // 验证唯一性
        Set<String> allIds = Set.of(definitionId, processId, startEventId, 
                                   userTaskId, gatewayId, serviceTaskId, 
                                   endEventId, sequenceFlowId);
        assertEquals(8, allIds.size(), "所有ID应该是唯一的");
        
        log.info("BPMN ID格式验证通过:");
        log.info("- Definition ID: {}", definitionId);
        log.info("- Process ID: {}", processId);
        log.info("- StartEvent ID: {}", startEventId);
        log.info("- UserTask ID: {}", userTaskId);
        log.info("- Gateway ID: {}", gatewayId);
        log.info("- ServiceTask ID: {}", serviceTaskId);
        log.info("- EndEvent ID: {}", endEventId);
        log.info("- SequenceFlow ID: {}", sequenceFlowId);
    }

    /**
     * 测试性能对比（雪花ID vs UUID）
     */
    @Test
    public void testPerformanceComparison() {
        int iterations = 10000;
        
        // 测试雪花ID性能
        long startTime = System.currentTimeMillis();
        for (int i = 0; i < iterations; i++) {
            IdUtil.getSnowflakeNextIdStr();
        }
        long snowflakeTime = System.currentTimeMillis() - startTime;
        
        // 测试UUID性能
        startTime = System.currentTimeMillis();
        for (int i = 0; i < iterations; i++) {
            java.util.UUID.randomUUID().toString().replace("-", "");
        }
        long uuidTime = System.currentTimeMillis() - startTime;
        
        log.info("性能对比 (生成 {} 个ID):", iterations);
        log.info("- 雪花ID耗时: {} ms", snowflakeTime);
        log.info("- UUID耗时: {} ms", uuidTime);
        log.info("- 雪花ID性能提升: {}%", 
                Math.round((double)(uuidTime - snowflakeTime) / uuidTime * 100));
        
        // 通常雪花ID性能会更好
        assertTrue(snowflakeTime <= uuidTime * 2, "雪花ID性能不应该明显差于UUID");
    }
} 