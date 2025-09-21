package com.sf.process.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sf.process.model.dto.DingTalkProcessNodeDTO;
import com.sf.process.model.dto.ProcessConvertRequestDTO;
import com.sf.process.model.enums.ProcessBusTypeEnum;
import com.sf.process.model.vo.ProcessConvertResponseVO;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 流程转换服务测试
 *
 * @author system
 * @since 2025-01-15
 */
@Slf4j
@SpringBootTest
@ActiveProfiles("test")
public class ProcessConvertServiceTest {

    @Autowired
    private IBProcessConfigService processConfigService;

    @Autowired
    private ObjectMapper objectMapper;

    /**
     * 测试钉钉流程转换为BPMN
     */
    @Test
    public void testConvertDingTalkToBpmn() throws Exception {
        // 准备测试数据
        String dingTalkJsonStr = """
        {
            "type": "start",
            "name": "发起人",
            "nodeId": "sid-startevent",
            "properties": {},
            "childNode": {
                "name": "审批12",
                "isDefaultName": false,
                "type": "approver",
                "prevId": "sid-startevent",
                "nodeId": "a3e1_5c33",
                "properties": {
                    "activateType": "ONE_BY_ONE",
                    "agreeAll": false,
                    "actionerRules": [
                        {
                            "type": "target_originator",
                            "isEmpty": false
                        }
                    ],
                    "approvalType": "MANUAL"
                }
            }
        }
        """;

        DingTalkProcessNodeDTO processJson = objectMapper.readValue(dingTalkJsonStr, DingTalkProcessNodeDTO.class);
        
        ProcessConvertRequestDTO request = new ProcessConvertRequestDTO();
        request.setBusId(1001L);
        request.setBusType(ProcessBusTypeEnum.LOW_CODE_BUSINESS);
        request.setProcessJson(processJson);
        request.setCreateBy(1L);

        // 执行转换
        ProcessConvertResponseVO response = processConfigService.convertDingTalkToBpmn(request);

        // 验证结果
        assertNotNull(response);
        assertTrue(response.getSuccess());
        assertNotNull(response.getBpmnXml());
        assertTrue(response.getBpmnXml().contains("bpmn:definitions"));
        assertTrue(response.getBpmnXml().contains("bpmn:startEvent"));
        assertTrue(response.getBpmnXml().contains("bpmn:userTask"));
        
        // 验证使用的是雪花ID（数字格式）
        assertTrue(response.getBpmnXml().contains("id=\"Definitions_"), "应该包含Definitions ID");
        assertTrue(response.getBpmnXml().contains("id=\"Process_"), "应该包含Process ID");
        assertTrue(response.getBpmnXml().contains("id=\"StartEvent_"), "应该包含StartEvent ID");
        assertTrue(response.getBpmnXml().contains("id=\"UserTask_"), "应该包含UserTask ID");
        assertTrue(response.getBpmnXml().contains("id=\"EndEvent_"), "应该包含EndEvent ID");
        assertTrue(response.getBpmnXml().contains("id=\"SequenceFlow_"), "应该包含SequenceFlow ID");
        
        log.info("转换成功，BPMN XML使用雪花ID: \n{}", response.getBpmnXml());
    }

    /**
     * 测试无效参数
     */
    @Test
    public void testInvalidRequest() {
        ProcessConvertRequestDTO request = new ProcessConvertRequestDTO();
        // 不设置必要参数
        
        ProcessConvertResponseVO response = processConfigService.convertDingTalkToBpmn(request);
        
        assertNotNull(response);
        assertFalse(response.getSuccess());
        assertNotNull(response.getMessage());
    }
} 