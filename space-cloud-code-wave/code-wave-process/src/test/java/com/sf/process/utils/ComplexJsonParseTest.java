package com.sf.process.utils;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sf.process.model.dto.DingTalkProcessNodeDTO;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 复杂JSON解析测试
 *
 * @author system
 * @since 2025-01-15
 */
@Slf4j
@SpringBootTest
@ActiveProfiles("test")
public class ComplexJsonParseTest {

    @Autowired
    private ObjectMapper objectMapper;

    /**
     * 测试解析用户提供的复杂JSON
     */
    @Test
    public void testParseComplexJson() throws Exception {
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

        // 解析JSON
        DingTalkProcessNodeDTO rootNode = objectMapper.readValue(complexJson, DingTalkProcessNodeDTO.class);

        // 验证基本结构
        assertNotNull(rootNode);
        assertEquals("start", rootNode.getType().getType());
        assertEquals("发起人", rootNode.getName());

        // 验证子节点
        DingTalkProcessNodeDTO childNode = rootNode.getChildNode();
        assertNotNull(childNode);
        assertEquals("approver", childNode.getType().getType());

        // 验证properties解析
        Map<String, Object> properties = childNode.getProperties();
        assertNotNull(properties);
        assertEquals("ONE_BY_ONE", properties.get("activateType"));
        assertEquals(false, properties.get("agreeAll"));
        assertEquals("MANUAL", properties.get("approvalType"));

        // 验证actionerRules
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> actionerRules = (List<Map<String, Object>>) properties.get("actionerRules");
        assertNotNull(actionerRules);
        assertEquals(1, actionerRules.size());
        assertEquals("target_originator", actionerRules.get(0).get("type"));

        // 验证route节点和conditionNodes
        DingTalkProcessNodeDTO routeNode = childNode.getChildNode();
        assertNotNull(routeNode);
        assertEquals("route", routeNode.getType().getType());
        
        List<DingTalkProcessNodeDTO> conditionNodes = routeNode.getConditionNodes();
        assertNotNull(conditionNodes);
        assertEquals(2, conditionNodes.size());

        // 验证条件节点的复杂properties
        DingTalkProcessNodeDTO conditionNode = conditionNodes.get(0);
        Map<String, Object> conditionProps = conditionNode.getProperties();
        assertNotNull(conditionProps);
        
        @SuppressWarnings("unchecked")
        List<List<Map<String, Object>>> conditions = (List<List<Map<String, Object>>>) conditionProps.get("conditions");
        assertNotNull(conditions);
        assertEquals(1, conditions.size());
        assertEquals(1, conditions.get(0).size());
        
        Map<String, Object> condition = conditions.get(0).get(0);
        assertEquals("dingtalk_origin_dept", condition.get("paramKey"));
        assertEquals("dingtalk_actioner_dept_condition", condition.get("type"));
        assertEquals("发起人", condition.get("paramLabel"));

        log.info("复杂JSON解析测试通过！");
        log.info("解析后的根节点类型: {}", rootNode.getType());
        log.info("子节点properties: {}", childNode.getProperties());
    }
} 