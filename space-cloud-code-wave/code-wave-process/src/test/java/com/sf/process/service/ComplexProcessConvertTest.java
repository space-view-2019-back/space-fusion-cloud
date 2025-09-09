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
 * 复杂流程转换测试
 *
 * @author system
 * @since 2025-01-15
 */
@Slf4j
@SpringBootTest
@ActiveProfiles("test")
public class ComplexProcessConvertTest {

    @Autowired
    private IBProcessConfigService processConfigService;

    @Autowired
    private ObjectMapper objectMapper;

    /**
     * 测试复杂钉钉流程转换
     */
    @Test
    public void testComplexDingTalkProcessConversion() throws Exception {
        // 使用用户提供的复杂JSON（简化版本）
        String complexJson = """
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
                    "actionerRules": [{
                        "type": "target_originator",
                        "isEmpty": false
                    }],
                    "approvalType": "MANUAL"
                },
                "childNode": {
                    "type": "route",
                    "prevId": "a3e1_5c33",
                    "nodeId": "73a3_76d5",
                    "conditionNodes": [{
                        "name": "条件11",
                        "type": "condition",
                        "prevId": "73a3_76d5",
                        "nodeId": "a881_32e8",
                        "properties": {
                            "conditions": [[{
                                "paramKey": "dingtalk_origin_dept",
                                "type": "dingtalk_actioner_dept_condition",
                                "paramLabel": "发起人",
                                "isEmpty": false,
                                "conds": [{
                                    "type": "user",
                                    "value": "012366631420944375",
                                    "attrs": {
                                        "name": "王欢",
                                        "avatar": ""
                                    }
                                }]
                            }]]
                        },
                        "childNode": {
                            "name": "办理人",
                            "isDefaultName": true,
                            "type": "audit",
                            "prevId": "a881_32e8",
                            "nodeId": "7b59_a9e8",
                            "properties": {
                                "activateType": "ALL",
                                "agreeAll": true,
                                "actionerRules": [{
                                    "type": "target_select",
                                    "multi": 1,
                                    "select": ["allStaff"],
                                    "range": {
                                        "approvals": [],
                                        "labels": [],
                                        "allStaff": null
                                    },
                                    "isEmpty": false,
                                    "key": "manual_7b59_a9e8_c32e_51cb",
                                    "actType": "and"
                                }]
                            }
                        },
                        "isDefaultName": false
                    }, {
                        "name": "条件22",
                        "type": "condition",
                        "prevId": "73a3_76d5",
                        "nodeId": "92ff_8d1f",
                        "properties": {
                            "conditions": [[{
                                "bizAlias": "",
                                "setCondition": "",
                                "asyncCondition": "",
                                "type": "dingtalk_actioner_value_condition",
                                "paramKey": "DDSelectField_1QQ4705DOQ9S0",
                                "paramLabel": "单选框",
                                "paramValue": "",
                                "paramValues": ["option_0"],
                                "isEmpty": false,
                                "valid": "valid"
                            }]]
                        },
                        "isDefaultName": false
                    }, {
                        "name": "默认条件",
                        "type": "condition",
                        "prevId": "73a3_76d5",
                        "nodeId": "7ddf_0ce5",
                        "properties": {
                            "conditions": [[]]
                        },
                        "isdefault": true
                    }],
                    "properties": {}
                }
            }
        }
        """;

        // 解析JSON为DTO
        DingTalkProcessNodeDTO processJson = objectMapper.readValue(complexJson, DingTalkProcessNodeDTO.class);

        // 构建转换请求
        ProcessConvertRequestDTO request = new ProcessConvertRequestDTO();
        request.setBusId(2001L);
        request.setBusType(ProcessBusTypeEnum.LOW_CODE_BUSINESS);
        request.setProcessJson(processJson);
        request.setCreateBy(100L);

        // 执行转换
        ProcessConvertResponseVO response = processConfigService.convertDingTalkToBpmn(request);

        // 验证转换结果
        assertNotNull(response);
        assertTrue(response.getSuccess(), "转换应该成功");
        assertNotNull(response.getBpmnXml());

        String bpmnXml = response.getBpmnXml();
        log.info("复杂流程转换后的BPMN XML:\n{}", bpmnXml);

        // 验证BPMN XML包含预期元素
        assertTrue(bpmnXml.contains("bpmn:definitions"));
        assertTrue(bpmnXml.contains("bpmn:process"));
        assertTrue(bpmnXml.contains("bpmn:startEvent"));
        assertTrue(bpmnXml.contains("bpmn:userTask"));
        assertTrue(bpmnXml.contains("bpmn:exclusiveGateway"));
        assertTrue(bpmnXml.contains("bpmn:sequenceFlow"));
        assertTrue(bpmnXml.contains("bpmn:endEvent"));

        // 验证条件表达式
        assertTrue(bpmnXml.contains("bpmn:conditionExpression"));

        // 验证审批人配置
        assertTrue(bpmnXml.contains("flowable:assignee"));

        // 验证使用雪花ID
        assertTrue(bpmnXml.contains("UserTask_a3e1_5c33"));
        assertTrue(bpmnXml.contains("Gateway_73a3_76d5"));
        assertTrue(bpmnXml.contains("UserTask_7b59_a9e8"));

        log.info("复杂流程转换测试通过！");
    }

    /**
     * 测试条件表达式转换
     */
    @Test
    public void testConditionExpressionConversion() throws Exception {
        String conditionJson = """
        {
            "type": "start",
            "name": "发起人",
            "nodeId": "sid-startevent",
            "properties": {},
            "childNode": {
                "type": "route",
                "nodeId": "route_001",
                "conditionNodes": [{
                    "name": "部门条件",
                    "type": "condition",
                    "nodeId": "cond_001",
                    "properties": {
                        "conditions": [[{
                            "paramKey": "dingtalk_origin_dept",
                            "type": "dingtalk_actioner_dept_condition",
                            "paramLabel": "发起人部门",
                            "conds": [{
                                "type": "dept",
                                "value": "439437043",
                                "attrs": {"name": "保密管理办公室"}
                            }]
                        }, {
                            "type": "dingtalk_actioner_value_condition",
                            "paramKey": "DDSelectField_1QQ4705DOQ9S0",
                            "paramLabel": "单选框",
                            "paramValues": ["option_0", "option_1"]
                        }]]
                    }
                }, {
                    "name": "默认条件",
                    "type": "condition",
                    "nodeId": "default_cond",
                    "properties": {"conditions": [[]]},
                    "isdefault": true
                }]
            }
        }
        """;

        DingTalkProcessNodeDTO processJson = objectMapper.readValue(conditionJson, DingTalkProcessNodeDTO.class);
        
        ProcessConvertRequestDTO request = new ProcessConvertRequestDTO();
        request.setBusId(2002L);
        request.setBusType(ProcessBusTypeEnum.LOW_CODE_BUSINESS);
        request.setProcessJson(processJson);
        request.setCreateBy(101L);

        ProcessConvertResponseVO response = processConfigService.convertDingTalkToBpmn(request);

        assertNotNull(response);
        assertTrue(response.getSuccess());
        
        String bpmnXml = response.getBpmnXml();
        log.info("条件表达式转换后的BPMN XML:\n{}", bpmnXml);

        // 验证条件表达式被正确转换
        assertTrue(bpmnXml.contains("bpmn:conditionExpression"));
        assertTrue(bpmnXml.contains("${"));
        assertTrue(bpmnXml.contains("}"));

        log.info("条件表达式转换测试通过！");
    }
} 