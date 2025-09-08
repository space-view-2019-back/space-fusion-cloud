package com.sf.process.utils;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sf.process.model.dto.DingTalkProcessNodeDTO;
import com.sf.process.model.enums.DingTalkNodeTypeEnum;
import com.sf.process.model.enums.ProcessBusTypeEnum;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 枚举转换测试
 *
 * @author system
 * @since 2025-01-15
 */
@Slf4j
@SpringBootTest
@ActiveProfiles("test")
public class EnumConversionTest {

    @Autowired
    private ObjectMapper objectMapper;

    /**
     * 测试业务类型枚举序列化和反序列化
     */
    @Test
    public void testProcessBusTypeEnumSerialization() throws JsonProcessingException {
        // 测试序列化
        ProcessBusTypeEnum busType = ProcessBusTypeEnum.LOW_CODE_BUSINESS;
        String json = objectMapper.writeValueAsString(busType);
        log.info("业务类型枚举序列化结果: {}", json);
        assertEquals("0", json);
        
        // 测试反序列化
        ProcessBusTypeEnum deserialized = objectMapper.readValue("0", ProcessBusTypeEnum.class);
        assertEquals(ProcessBusTypeEnum.LOW_CODE_BUSINESS, deserialized);
        log.info("业务类型枚举反序列化结果: {}", deserialized);
    }

    /**
     * 测试节点类型枚举序列化和反序列化
     */
    @Test
    public void testDingTalkNodeTypeEnumSerialization() throws JsonProcessingException {
        // 测试所有节点类型
        DingTalkNodeTypeEnum[] nodeTypes = DingTalkNodeTypeEnum.values();
        
        for (DingTalkNodeTypeEnum nodeType : nodeTypes) {
            // 序列化
            String json = objectMapper.writeValueAsString(nodeType);
            log.info("节点类型 {} 序列化结果: {}", nodeType.name(), json);
            
            // 反序列化
            DingTalkNodeTypeEnum deserialized = objectMapper.readValue(json, DingTalkNodeTypeEnum.class);
            assertEquals(nodeType, deserialized);
            log.info("节点类型反序列化结果: {}", deserialized);
        }
    }

    /**
     * 测试完整的钉钉流程节点DTO序列化和反序列化
     */
    @Test
    public void testDingTalkProcessNodeDTOSerialization() throws JsonProcessingException {
        // 构建测试数据
        DingTalkProcessNodeDTO nodeDTO = new DingTalkProcessNodeDTO();
        nodeDTO.setType(DingTalkNodeTypeEnum.START);
        nodeDTO.setName("发起人");
        nodeDTO.setNodeId("sid-startevent");
        
        DingTalkProcessNodeDTO childNode = new DingTalkProcessNodeDTO();
        childNode.setType(DingTalkNodeTypeEnum.APPROVER);
        childNode.setName("审批人");
        childNode.setNodeId("approver-001");
        nodeDTO.setChildNode(childNode);
        
        // 序列化
        String json = objectMapper.writeValueAsString(nodeDTO);
        log.info("钉钉流程节点DTO序列化结果: {}", json);
        
        // 验证JSON中包含正确的类型值
        assertTrue(json.contains("\"type\":\"start\""));
        assertTrue(json.contains("\"type\":\"approver\""));
        
        // 反序列化
        DingTalkProcessNodeDTO deserialized = objectMapper.readValue(json, DingTalkProcessNodeDTO.class);
        
        // 验证结果
        assertNotNull(deserialized);
        assertEquals(DingTalkNodeTypeEnum.START, deserialized.getType());
        assertEquals("发起人", deserialized.getName());
        assertEquals("sid-startevent", deserialized.getNodeId());
        
        assertNotNull(deserialized.getChildNode());
        assertEquals(DingTalkNodeTypeEnum.APPROVER, deserialized.getChildNode().getType());
        assertEquals("审批人", deserialized.getChildNode().getName());
        assertEquals("approver-001", deserialized.getChildNode().getNodeId());
        
        log.info("钉钉流程节点DTO反序列化验证通过");
    }
} 