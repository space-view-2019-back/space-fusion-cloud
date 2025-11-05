package com.sf.form.utils;

import com.sf.form.model.dto.DingTalkProcessNodeSubmitDTO;
import com.sf.form.model.dto.DingTalkProcessNodeSubmitPropertiesDTO;
import com.sf.form.model.enums.DingTalkActTypeEnum;
import com.sf.form.model.enums.DingTalkApprovalTypeEnum;
import com.sf.form.model.enums.DingTalkCommonApproverEnum;
import com.sf.form.model.enums.DingTalkNodeTypeEnum;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * DingTalkProcessNodeParameterExtractor 测试类
 */
@SpringBootTest
public class DingTalkProcessNodeParameterExtractorTest {

    private DingTalkProcessNodeParameterExtractor parameterExtractor;

    @BeforeEach
    void setUp() {
        parameterExtractor = new DingTalkProcessNodeParameterExtractor(
            new DingTalkConditionConverter(),
            new com.fasterxml.jackson.databind.ObjectMapper()
        );
    }

    @Test
    void testExtractProcessVariablesFromNodeList() {
        // 准备测试数据
        List<DingTalkProcessNodeSubmitDTO> nodeList = createTestNodeList();
        Map<String, Object> formData = new HashMap<>();
        formData.put("initiator", "user1");
        formData.put("initiatorName", "张三");

        // 执行测试
        Map<String, Object> variables = parameterExtractor.extractProcessVariablesFromNodeList(nodeList, formData);

        // 验证结果
        assertNotNull(variables);
        assertFalse(variables.isEmpty());

        // 验证基础变量
        assertEquals("请假审批流程", variables.get("processName"));
        assertEquals("START", variables.get("processType"));
        assertEquals("user1", variables.get("initiator"));
        assertEquals("张三", variables.get("initiatorName"));

        // 验证审批节点变量
        assertTrue(variables.containsKey("approver_superior_leader_approval_assignee"));
        assertEquals("1", variables.get("approver_superior_leader_approval_assignee"));
        assertTrue(variables.containsKey("approver_superior_leader_approval_completionCondition"));
        assertEquals("${nrOfCompletedInstances == nrOfActiveInstances}", 
                    variables.get("approver_superior_leader_approval_completionCondition"));

        // 验证通知节点变量
        assertTrue(variables.containsKey("notifier_cc_52210_notifierList"));
    }

    @Test
    void testExtractProcessVariablesFromNodeListWithEmptyList() {
        // 测试空列表
        Map<String, Object> variables = parameterExtractor.extractProcessVariablesFromNodeList(null, null);
        assertNotNull(variables);
        assertTrue(variables.isEmpty());
    }

    @Test
    void testExtractProcessVariablesFromNodeListWithSingleNode() {
        // 准备测试数据
        DingTalkProcessNodeSubmitDTO singleNode = createSingleTestNode();
        List<DingTalkProcessNodeSubmitDTO> nodeList = Arrays.asList(singleNode);
        Map<String, Object> formData = new HashMap<>();

        // 执行测试
        Map<String, Object> variables = parameterExtractor.extractProcessVariablesFromNodeList(nodeList, formData);

        // 验证结果
        assertNotNull(variables);
        assertFalse(variables.isEmpty());
        assertEquals("测试节点", variables.get("processName"));
    }

    private List<DingTalkProcessNodeSubmitDTO> createTestNodeList() {
        // 开始节点
        DingTalkProcessNodeSubmitDTO startNode = new DingTalkProcessNodeSubmitDTO();
        startNode.setType(DingTalkNodeTypeEnum.START);
        startNode.setName("请假审批流程");
        startNode.setNodeId("start");

        // 上级领导审批节点
        DingTalkProcessNodeSubmitDTO approverNode = new DingTalkProcessNodeSubmitDTO();
        approverNode.setType(DingTalkNodeTypeEnum.APPROVER);
        approverNode.setName("上级领导审批");
        approverNode.setNodeId("superior_leader_approval");
        approverNode.setPrevId("start");

        DingTalkProcessNodeSubmitPropertiesDTO approverProps = new DingTalkProcessNodeSubmitPropertiesDTO();
        approverProps.setCommonApprover(DingTalkCommonApproverEnum.SPECIFIED_MEMBER);
        approverProps.setUserList(Arrays.asList("1"));
        approverProps.setActType(DingTalkActTypeEnum.AND);
        approverProps.setApprovalType(DingTalkApprovalTypeEnum.MANUAL);
        approverNode.setProperties(approverProps);

        // 抄送节点
        DingTalkProcessNodeSubmitDTO notifierNode = new DingTalkProcessNodeSubmitDTO();
        notifierNode.setType(DingTalkNodeTypeEnum.NOTIFIER);
        notifierNode.setName("抄送52210");
        notifierNode.setNodeId("cc_52210");
        notifierNode.setPrevId("superior_leader_approval");

        DingTalkProcessNodeSubmitPropertiesDTO notifierProps = new DingTalkProcessNodeSubmitPropertiesDTO();
        notifierNode.setProperties(notifierProps);

        return Arrays.asList(startNode, approverNode, notifierNode);
    }

    private DingTalkProcessNodeSubmitDTO createSingleTestNode() {
        DingTalkProcessNodeSubmitDTO node = new DingTalkProcessNodeSubmitDTO();
        node.setType(DingTalkNodeTypeEnum.START);
        node.setName("测试节点");
        node.setNodeId("test_node");
        return node;
    }
}