package com.sf.form.validator;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sf.core.exception.InvalidParamException;
import com.sf.form.model.dto.DingTalkProcessNodeDTO;
import com.sf.form.model.dto.DingTalkProcessNodeSubmitDTO;
import com.sf.form.model.dto.DingTalkProcessNodeSubmitPropertiesDTO;
import com.sf.form.model.enums.DingTalkNodeTypeEnum;
import com.sf.form.model.enums.DingTalkCommonApproverEnum;
import com.sf.form.model.enums.DingTalkActTypeEnum;
import com.sf.form.model.enums.DingTalkApprovalTypeEnum;
import com.sf.form.model.vo.ProcessConfigInfo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * 钉钉流程节点配置校验器测试
 *
 * @author system
 * @since 2025-01-15
 */
@ExtendWith(MockitoExtension.class)
class DingTalkProcessNodeValidatorTest {

    @Mock
    private ObjectMapper objectMapper;

    @InjectMocks
    private DingTalkProcessNodeValidator validator;

    private ProcessConfigInfo processConfig;
    private DingTalkProcessNodeDTO validProcessNodeConfig;
    private DingTalkProcessNodeDTO invalidProcessNodeConfig;

    @BeforeEach
    void setUp() {
        // 设置测试数据
        setupTestData();
    }

    private void setupTestData() {
        // 创建有效的流程配置
        processConfig = new ProcessConfigInfo();
        processConfig.setProcessJson(createValidProcessJson());

        // 创建有效的钉钉流程节点配置
        validProcessNodeConfig = createValidProcessNodeConfig();

        // 创建无效的钉钉流程节点配置
        invalidProcessNodeConfig = createInvalidProcessNodeConfig();
    }

    private String createValidProcessJson() {
        return """
            {
                "type": "APPROVER",
                "name": "部门审批",
                "nodeId": "node1",
                "properties": {
                    "approvalType": "user",
                    "actType": "AND",
                    "approvers": [
                        {
                            "approverType": "user",
                            "userIds": ["user123", "user456"]
                        }
                    ]
                },
                "childNode": {
                    "type": "ROUTE",
                    "name": "条件分支",
                    "nodeId": "node2",
                    "properties": {
                        "conditions": [
                            {
                                "type": "inputNumber",
                                "key": "amount",
                                "label": "金额",
                                "logic": "gt",
                                "value": 1000
                            }
                        ]
                    },
                    "conditionNodes": [
                        {
                            "type": "APPROVER",
                            "name": "财务审批",
                            "nodeId": "node3",
                            "properties": {
                                "approvalType": "user",
                                "actType": "OR",
                                "approvers": [
                                    {
                                        "approverType": "user",
                                        "userIds": ["user789"]
                                    }
                                ]
                            }
                        }
                    ]
                }
            }
            """;
    }

    private DingTalkProcessNodeDTO createValidProcessNodeConfig() {
        DingTalkProcessNodeDTO config = new DingTalkProcessNodeDTO();
        config.setType(DingTalkNodeTypeEnum.APPROVER);
        config.setName("部门审批");
        config.setNodeId("node1");

        Map<String, Object> properties = new HashMap<>();
        properties.put("approvalType", "user");
        properties.put("actType", "AND");
        
        List<Map<String, Object>> approvers = new ArrayList<>();
        Map<String, Object> approver = new HashMap<>();
        approver.put("approverType", "user");
        approver.put("userIds", Arrays.asList("user123", "user456"));
        approvers.add(approver);
        properties.put("approvers", approvers);
        
        config.setProperties(properties);

        // 创建子节点
        DingTalkProcessNodeDTO childNode = new DingTalkProcessNodeDTO();
        childNode.setType(DingTalkNodeTypeEnum.ROUTE);
        childNode.setName("条件分支");
        childNode.setNodeId("node2");

        Map<String, Object> childProperties = new HashMap<>();
        List<Map<String, Object>> conditions = new ArrayList<>();
        Map<String, Object> condition = new HashMap<>();
        condition.put("type", "inputNumber");
        condition.put("key", "amount");
        condition.put("label", "金额");
        condition.put("logic", "gt");
        condition.put("value", 1000);
        conditions.add(condition);
        childProperties.put("conditions", conditions);
        childNode.setProperties(childProperties);

        // 创建条件节点
        DingTalkProcessNodeDTO conditionNode = new DingTalkProcessNodeDTO();
        conditionNode.setType(DingTalkNodeTypeEnum.APPROVER);
        conditionNode.setName("财务审批");
        conditionNode.setNodeId("node3");

        Map<String, Object> conditionProperties = new HashMap<>();
        conditionProperties.put("approvalType", "user");
        conditionProperties.put("actType", "OR");
        
        List<Map<String, Object>> conditionApprovers = new ArrayList<>();
        Map<String, Object> conditionApprover = new HashMap<>();
        conditionApprover.put("approverType", "user");
        conditionApprover.put("userIds", Arrays.asList("user789"));
        conditionApprovers.add(conditionApprover);
        conditionProperties.put("approvers", conditionApprovers);
        
        conditionNode.setProperties(conditionProperties);
        childNode.setConditionNodes(Arrays.asList(conditionNode));
        config.setChildNode(childNode);

        return config;
    }

    private DingTalkProcessNodeDTO createInvalidProcessNodeConfig() {
        DingTalkProcessNodeDTO config = new DingTalkProcessNodeDTO();
        config.setType(DingTalkNodeTypeEnum.APPROVER);
        config.setName("错误的审批");
        config.setNodeId("node1");

        Map<String, Object> properties = new HashMap<>();
        properties.put("approvalType", "invalid_type"); // 无效的审批类型
        properties.put("actType", "AND");
        
        List<Map<String, Object>> approvers = new ArrayList<>();
        Map<String, Object> approver = new HashMap<>();
        approver.put("approverType", "user");
        approver.put("userIds", Arrays.asList("user999")); // 不在允许范围内的审批人
        approvers.add(approver);
        properties.put("approvers", approvers);
        
        config.setProperties(properties);

        return config;
    }

    @Test
    void testValidateProcessNodeConfig_Success() throws Exception {
        // 模拟ObjectMapper行为
        when(objectMapper.readValue(any(String.class), any(Class.class)))
            .thenReturn(createValidProcessNodeConfig());

        // 执行校验
        assertDoesNotThrow(() -> {
            validator.validateProcessNodeConfig((DingTalkProcessNodeDTO) validProcessNodeConfig, processConfig);
        });
    }

    @Test
    void testValidateProcessNodeConfig_NullProcessNodeConfig() {
        // 测试空配置
        assertThrows(InvalidParamException.class, () -> {
            validator.validateProcessNodeConfig((DingTalkProcessNodeDTO) null, processConfig);
        });
    }

    @Test
    void testValidateProcessNodeConfig_NullProcessConfig() {
        // 测试空流程配置
        assertThrows(InvalidParamException.class, () -> {
            validator.validateProcessNodeConfig((DingTalkProcessNodeDTO) validProcessNodeConfig, null);
        });
    }

    @Test
    void testValidateProcessNodeConfig_EmptyProcessJson() {
        // 测试空的流程JSON
        ProcessConfigInfo emptyConfig = new ProcessConfigInfo();
        emptyConfig.setProcessJson("");

        assertThrows(InvalidParamException.class, () -> {
            validator.validateProcessNodeConfig((DingTalkProcessNodeDTO) validProcessNodeConfig, emptyConfig);
        });
    }

    @Test
    void testValidateProcessNodeConfig_InvalidProcessJson() throws Exception {
        // 测试无效的流程JSON
        ProcessConfigInfo invalidConfig = new ProcessConfigInfo();
        invalidConfig.setProcessJson("invalid json");

        when(objectMapper.readValue(any(String.class), any(Class.class)))
            .thenThrow(new RuntimeException("Invalid JSON"));

        assertThrows(InvalidParamException.class, () -> {
            validator.validateProcessNodeConfig((DingTalkProcessNodeDTO) validProcessNodeConfig, invalidConfig);
        });
    }

    @Test
    void testValidateProcessNodeConfig_NodeIdMismatch() throws Exception {
        // 创建节点ID不匹配的配置
        DingTalkProcessNodeDTO mismatchedConfig = createValidProcessNodeConfig();
        mismatchedConfig.setNodeId("wrong_node_id");

        when(objectMapper.readValue(any(String.class), any(Class.class)))
            .thenReturn(createValidProcessNodeConfig());

        assertThrows(InvalidParamException.class, () -> {
            validator.validateProcessNodeConfig((DingTalkProcessNodeDTO) mismatchedConfig, processConfig);
        });
    }

    @Test
    void testValidateProcessNodeConfig_NodeTypeMismatch() throws Exception {
        // 创建节点类型不匹配的配置
        DingTalkProcessNodeDTO typeMismatchedConfig = createValidProcessNodeConfig();
        typeMismatchedConfig.setType(DingTalkNodeTypeEnum.ROUTE);

        when(objectMapper.readValue(any(String.class), any(Class.class)))
            .thenReturn(createValidProcessNodeConfig());

        assertThrows(InvalidParamException.class, () -> {
            validator.validateProcessNodeConfig((DingTalkProcessNodeDTO) typeMismatchedConfig, processConfig);
        });
    }

    @Test
    void testValidateProcessNodeConfig_NodeNameMismatch() throws Exception {
        // 创建节点名称不匹配的配置
        DingTalkProcessNodeDTO nameMismatchedConfig = createValidProcessNodeConfig();
        nameMismatchedConfig.setName("错误的名称");

        when(objectMapper.readValue(any(String.class), any(Class.class)))
            .thenReturn(createValidProcessNodeConfig());

        assertThrows(InvalidParamException.class, () -> {
            validator.validateProcessNodeConfig((DingTalkProcessNodeDTO) nameMismatchedConfig, processConfig);
        });
    }

    @Test
    void testValidateProcessNodeConfig_InvalidApprovalType() throws Exception {
        // 创建审批类型无效的配置
        DingTalkProcessNodeDTO invalidApprovalTypeConfig = createValidProcessNodeConfig();
        Map<String, Object> properties = new HashMap<>(invalidApprovalTypeConfig.getProperties());
        properties.put("approvalType", "invalid_type");
        invalidApprovalTypeConfig.setProperties(properties);

        when(objectMapper.readValue(any(String.class), any(Class.class)))
            .thenReturn(createValidProcessNodeConfig());

        assertThrows(InvalidParamException.class, () -> {
            validator.validateProcessNodeConfig((DingTalkProcessNodeDTO) invalidApprovalTypeConfig, processConfig);
        });
    }

    @Test
    void testValidateProcessNodeConfig_MissingRequiredProperty() throws Exception {
        // 创建缺少必需属性的配置
        DingTalkProcessNodeDTO missingPropertyConfig = createValidProcessNodeConfig();
        Map<String, Object> properties = new HashMap<>(missingPropertyConfig.getProperties());
        properties.remove("approvalType"); // 移除必需属性
        missingPropertyConfig.setProperties(properties);

        when(objectMapper.readValue(any(String.class), any(Class.class)))
            .thenReturn(createValidProcessNodeConfig());

        assertThrows(InvalidParamException.class, () -> {
            validator.validateProcessNodeConfig((DingTalkProcessNodeDTO) missingPropertyConfig, processConfig);
        });
    }

    @Test
    void testValidateProcessNodeConfig_InvalidConditionLogic() throws Exception {
        // 创建条件逻辑无效的配置
        DingTalkProcessNodeDTO invalidConditionConfig = createValidProcessNodeConfig();
        DingTalkProcessNodeDTO childNode = invalidConditionConfig.getChildNode();
        Map<String, Object> childProperties = new HashMap<>(childNode.getProperties());
        
        List<Map<String, Object>> conditions = new ArrayList<>();
        Map<String, Object> condition = new HashMap<>();
        condition.put("type", "inputNumber");
        condition.put("key", "amount");
        condition.put("label", "金额");
        condition.put("logic", "invalid_logic"); // 无效的逻辑操作符
        condition.put("value", 1000);
        conditions.add(condition);
        childProperties.put("conditions", conditions);
        childNode.setProperties(childProperties);

        when(objectMapper.readValue(any(String.class), any(Class.class)))
            .thenReturn(createValidProcessNodeConfig());

        assertThrows(InvalidParamException.class, () -> {
            validator.validateProcessNodeConfig((DingTalkProcessNodeDTO) invalidConditionConfig, processConfig);
        });
    }

    @Test
    void testValidateProcessNodeConfig_MissingConditionField() throws Exception {
        // 创建缺少条件字段的配置
        DingTalkProcessNodeDTO missingFieldConfig = createValidProcessNodeConfig();
        DingTalkProcessNodeDTO childNode = missingFieldConfig.getChildNode();
        Map<String, Object> childProperties = new HashMap<>(childNode.getProperties());
        
        List<Map<String, Object>> conditions = new ArrayList<>();
        Map<String, Object> condition = new HashMap<>();
        condition.put("type", "inputNumber");
        // 缺少必需的key字段
        condition.put("label", "金额");
        condition.put("logic", "gt");
        condition.put("value", 1000);
        conditions.add(condition);
        childProperties.put("conditions", conditions);
        childNode.setProperties(childProperties);

        when(objectMapper.readValue(any(String.class), any(Class.class)))
            .thenReturn(createValidProcessNodeConfig());

        assertThrows(InvalidParamException.class, () -> {
            validator.validateProcessNodeConfig((DingTalkProcessNodeDTO) missingFieldConfig, processConfig);
        });
    }

    @Test
    void testValidateProcessNodeConfig_ApproverOutOfRange() throws Exception {
        // 创建审批人超出范围的配置
        DingTalkProcessNodeDTO outOfRangeConfig = createValidProcessNodeConfig();
        Map<String, Object> properties = new HashMap<>(outOfRangeConfig.getProperties());
        
        List<Map<String, Object>> approvers = new ArrayList<>();
        Map<String, Object> approver = new HashMap<>();
        approver.put("approverType", "user");
        approver.put("userIds", Arrays.asList("user999")); // 不在允许范围内的审批人
        approvers.add(approver);
        properties.put("approvers", approvers);
        outOfRangeConfig.setProperties(properties);

        when(objectMapper.readValue(any(String.class), any(Class.class)))
            .thenReturn(createValidProcessNodeConfig());

        assertThrows(InvalidParamException.class, () -> {
            validator.validateProcessNodeConfig((DingTalkProcessNodeDTO) outOfRangeConfig, processConfig);
        });
    }

    @Test
    void testValidateProcessNodeConfig_ApprovalTypeMismatch() throws Exception {
        // 创建审批类型不匹配的配置
        DingTalkProcessNodeDTO typeMismatchedConfig = createValidProcessNodeConfig();
        Map<String, Object> properties = new HashMap<>(typeMismatchedConfig.getProperties());
        properties.put("approvalType", "role"); // 与定义的不匹配
        typeMismatchedConfig.setProperties(properties);

        when(objectMapper.readValue(any(String.class), any(Class.class)))
            .thenReturn(createValidProcessNodeConfig());

        assertThrows(InvalidParamException.class, () -> {
            validator.validateProcessNodeConfig((DingTalkProcessNodeDTO) typeMismatchedConfig, processConfig);
        });
    }

    @Test
    void testValidateProcessNodeConfig_ComplexStructure() throws Exception {
        // 测试复杂流程结构的校验
        DingTalkProcessNodeDTO complexConfig = createComplexProcessNodeConfig();
        ProcessConfigInfo complexProcessConfig = new ProcessConfigInfo();
        complexProcessConfig.setProcessJson(createComplexProcessJson());

        when(objectMapper.readValue(any(String.class), any(Class.class)))
            .thenReturn(createComplexProcessNodeConfig());

        assertDoesNotThrow(() -> {
            validator.validateProcessNodeConfig((DingTalkProcessNodeDTO) complexConfig, complexProcessConfig);
        });
    }

    private String createComplexProcessJson() {
        return """
            {
                "type": "APPROVER",
                "name": "部门审批",
                "nodeId": "node1",
                "properties": {
                    "approvalType": "user",
                    "actType": "AND",
                    "approvers": [
                        {
                            "approverType": "user",
                            "userIds": ["user123", "user456"]
                        }
                    ]
                },
                "childNode": {
                    "type": "ROUTE",
                    "name": "条件分支",
                    "nodeId": "node2",
                    "properties": {
                        "conditions": [
                            {
                                "type": "inputNumber",
                                "key": "amount",
                                "label": "金额",
                                "logic": "gt",
                                "value": 1000
                            }
                        ]
                    },
                    "conditionNodes": [
                        {
                            "type": "APPROVER",
                            "name": "财务审批",
                            "nodeId": "node3",
                            "properties": {
                                "approvalType": "user",
                                "actType": "OR",
                                "approvers": [
                                    {
                                        "approverType": "user",
                                        "userIds": ["user789"]
                                    }
                                ]
                            },
                            "childNode": {
                                "type": "NOTIFIER",
                                "name": "通知节点",
                                "nodeId": "node4",
                                "properties": {
                                    "notifyType": "user",
                                    "notifiers": [
                                        {
                                            "notifierType": "user",
                                            "userIds": ["user999"]
                                        }
                                    ]
                                }
                            }
                        }
                    ]
                }
            }
            """;
    }

    private DingTalkProcessNodeDTO createComplexProcessNodeConfig() {
        DingTalkProcessNodeDTO config = new DingTalkProcessNodeDTO();
        config.setType(DingTalkNodeTypeEnum.APPROVER);
        config.setName("部门审批");
        config.setNodeId("node1");

        Map<String, Object> properties = new HashMap<>();
        properties.put("approvalType", "user");
        properties.put("actType", "AND");
        
        List<Map<String, Object>> approvers = new ArrayList<>();
        Map<String, Object> approver = new HashMap<>();
        approver.put("approverType", "user");
        approver.put("userIds", Arrays.asList("user123", "user456"));
        approvers.add(approver);
        properties.put("approvers", approvers);
        
        config.setProperties(properties);

        // 创建子节点
        DingTalkProcessNodeDTO childNode = new DingTalkProcessNodeDTO();
        childNode.setType(DingTalkNodeTypeEnum.ROUTE);
        childNode.setName("条件分支");
        childNode.setNodeId("node2");

        Map<String, Object> childProperties = new HashMap<>();
        List<Map<String, Object>> conditions = new ArrayList<>();
        Map<String, Object> condition = new HashMap<>();
        condition.put("type", "inputNumber");
        condition.put("key", "amount");
        condition.put("label", "金额");
        condition.put("logic", "gt");
        condition.put("value", 1000);
        conditions.add(condition);
        childProperties.put("conditions", conditions);
        childNode.setProperties(childProperties);

        // 创建条件节点
        DingTalkProcessNodeDTO conditionNode = new DingTalkProcessNodeDTO();
        conditionNode.setType(DingTalkNodeTypeEnum.APPROVER);
        conditionNode.setName("财务审批");
        conditionNode.setNodeId("node3");

        Map<String, Object> conditionProperties = new HashMap<>();
        conditionProperties.put("approvalType", "user");
        conditionProperties.put("actType", "OR");
        
        List<Map<String, Object>> conditionApprovers = new ArrayList<>();
        Map<String, Object> conditionApprover = new HashMap<>();
        conditionApprover.put("approverType", "user");
        conditionApprover.put("userIds", Arrays.asList("user789"));
        conditionApprovers.add(conditionApprover);
        conditionProperties.put("approvers", conditionApprovers);
        
        conditionNode.setProperties(conditionProperties);

        // 创建通知子节点
        DingTalkProcessNodeDTO notifierNode = new DingTalkProcessNodeDTO();
        notifierNode.setType(DingTalkNodeTypeEnum.NOTIFIER);
        notifierNode.setName("通知节点");
        notifierNode.setNodeId("node4");

        Map<String, Object> notifierProperties = new HashMap<>();
        notifierProperties.put("notifyType", "user");
        
        List<Map<String, Object>> notifiers = new ArrayList<>();
        Map<String, Object> notifier = new HashMap<>();
        notifier.put("notifierType", "user");
        notifier.put("userIds", Arrays.asList("user999"));
        notifiers.add(notifier);
        notifierProperties.put("notifiers", notifiers);
        
        notifierNode.setProperties(notifierProperties);
        conditionNode.setChildNode(notifierNode);

        childNode.setConditionNodes(Arrays.asList(conditionNode));
        config.setChildNode(childNode);

        return config;
    }

    // ==================== 提交版本校验测试 ====================

    @Test
    void testValidateProcessNodeConfigSubmit_Success() throws Exception {
        // 创建有效的提交配置
        DingTalkProcessNodeSubmitDTO submitConfig = createValidSubmitConfig();
        ProcessConfigInfo processConfig = new ProcessConfigInfo();
        processConfig.setProcessJson(createValidProcessJson());

        when(objectMapper.readValue(any(String.class), any(Class.class)))
            .thenReturn(createValidProcessNodeConfig());

        // 执行校验
        assertDoesNotThrow(() -> {
            validator.validateProcessNodeConfig((DingTalkProcessNodeSubmitDTO) submitConfig, processConfig);
        });
    }

    @Test
    void testValidateProcessNodeConfigSubmit_MissingCommonApprover() throws Exception {
        // 创建缺少审批人配置的提交配置
        DingTalkProcessNodeSubmitDTO submitConfig = createValidSubmitConfig();
        submitConfig.getProperties().setCommonApprover(null);

        ProcessConfigInfo processConfig = new ProcessConfigInfo();
        processConfig.setProcessJson(createValidProcessJson());

        when(objectMapper.readValue(any(String.class), any(Class.class)))
            .thenReturn(createValidProcessNodeConfig());

        assertThrows(InvalidParamException.class, () -> {
            validator.validateProcessNodeConfig((DingTalkProcessNodeSubmitDTO) submitConfig, processConfig);
        });
    }

    @Test
    void testValidateProcessNodeConfigSubmit_SpecifiedMemberWithoutUserList() throws Exception {
        // 创建指定成员但没有用户列表的配置
        DingTalkProcessNodeSubmitDTO submitConfig = createValidSubmitConfig();
        submitConfig.getProperties().setCommonApprover(DingTalkCommonApproverEnum.SPECIFIED_MEMBER);
        submitConfig.getProperties().setUserList(null);

        ProcessConfigInfo processConfig = new ProcessConfigInfo();
        processConfig.setProcessJson(createValidProcessJson());

        when(objectMapper.readValue(any(String.class), any(Class.class)))
            .thenReturn(createValidProcessNodeConfig());

        assertThrows(InvalidParamException.class, () -> {
            validator.validateProcessNodeConfig((DingTalkProcessNodeSubmitDTO) submitConfig, processConfig);
        });
    }

    @Test
    void testValidateProcessNodeConfigSubmit_RoleWithoutRoleList() throws Exception {
        // 创建角色审批但没有角色列表的配置
        DingTalkProcessNodeSubmitDTO submitConfig = createValidSubmitConfig();
        submitConfig.getProperties().setCommonApprover(DingTalkCommonApproverEnum.ROLE);
        submitConfig.getProperties().setRoleList(null);

        ProcessConfigInfo processConfig = new ProcessConfigInfo();
        processConfig.setProcessJson(createValidProcessJson());

        when(objectMapper.readValue(any(String.class), any(Class.class)))
            .thenReturn(createValidProcessNodeConfig());

        assertThrows(InvalidParamException.class, () -> {
            validator.validateProcessNodeConfig((DingTalkProcessNodeSubmitDTO) submitConfig, processConfig);
        });
    }

    @Test
    void testValidateProcessNodeConfigSubmit_MissingActType() throws Exception {
        // 创建缺少审批方式的配置
        DingTalkProcessNodeSubmitDTO submitConfig = createValidSubmitConfig();
        submitConfig.getProperties().setActType(null);

        ProcessConfigInfo processConfig = new ProcessConfigInfo();
        processConfig.setProcessJson(createValidProcessJson());

        when(objectMapper.readValue(any(String.class), any(Class.class)))
            .thenReturn(createValidProcessNodeConfig());

        assertThrows(InvalidParamException.class, () -> {
            validator.validateProcessNodeConfig((DingTalkProcessNodeSubmitDTO) submitConfig, processConfig);
        });
    }

    @Test
    void testValidateProcessNodeConfigSubmit_MissingApprovalType() throws Exception {
        // 创建缺少审批类型的配置
        DingTalkProcessNodeSubmitDTO submitConfig = createValidSubmitConfig();
        submitConfig.getProperties().setApprovalType(null);

        ProcessConfigInfo processConfig = new ProcessConfigInfo();
        processConfig.setProcessJson(createValidProcessJson());

        when(objectMapper.readValue(any(String.class), any(Class.class)))
            .thenReturn(createValidProcessNodeConfig());

        assertThrows(InvalidParamException.class, () -> {
            validator.validateProcessNodeConfig((DingTalkProcessNodeSubmitDTO) submitConfig, processConfig);
        });
    }

    @Test
    void testValidateProcessNodeConfigSubmit_EmptyUserList() throws Exception {
        // 创建指定成员但用户列表为空的配置
        DingTalkProcessNodeSubmitDTO submitConfig = createValidSubmitConfig();
        submitConfig.getProperties().setCommonApprover(DingTalkCommonApproverEnum.SPECIFIED_MEMBER);
        submitConfig.getProperties().setUserList(new ArrayList<>());

        ProcessConfigInfo processConfig = new ProcessConfigInfo();
        processConfig.setProcessJson(createValidProcessJson());

        when(objectMapper.readValue(any(String.class), any(Class.class)))
            .thenReturn(createValidProcessNodeConfig());

        assertThrows(InvalidParamException.class, () -> {
            validator.validateProcessNodeConfig((DingTalkProcessNodeSubmitDTO) submitConfig, processConfig);
        });
    }

    @Test
    void testValidateProcessNodeConfigSubmit_EmptyRoleList() throws Exception {
        // 创建角色审批但角色列表为空的配置
        DingTalkProcessNodeSubmitDTO submitConfig = createValidSubmitConfig();
        submitConfig.getProperties().setCommonApprover(DingTalkCommonApproverEnum.ROLE);
        submitConfig.getProperties().setRoleList(new ArrayList<>());

        ProcessConfigInfo processConfig = new ProcessConfigInfo();
        processConfig.setProcessJson(createValidProcessJson());

        when(objectMapper.readValue(any(String.class), any(Class.class)))
            .thenReturn(createValidProcessNodeConfig());

        assertThrows(InvalidParamException.class, () -> {
            validator.validateProcessNodeConfig((DingTalkProcessNodeSubmitDTO) submitConfig, processConfig);
        });
    }

    @Test
    void testValidateProcessNodeConfigSubmit_SelfApprover() throws Exception {
        // 测试自己审批的配置（应该通过校验）
        DingTalkProcessNodeSubmitDTO submitConfig = createValidSubmitConfig();
        submitConfig.getProperties().setCommonApprover(DingTalkCommonApproverEnum.SELF);
        submitConfig.getProperties().setUserList(null);
        submitConfig.getProperties().setRoleList(null);

        ProcessConfigInfo processConfig = new ProcessConfigInfo();
        processConfig.setProcessJson(createValidProcessJson());

        when(objectMapper.readValue(any(String.class), any(Class.class)))
            .thenReturn(createValidProcessNodeConfig());

        assertDoesNotThrow(() -> {
            validator.validateProcessNodeConfig((DingTalkProcessNodeSubmitDTO) submitConfig, processConfig);
        });
    }

    /**
     * 创建有效的提交配置
     */
    private DingTalkProcessNodeSubmitDTO createValidSubmitConfig() {
        DingTalkProcessNodeSubmitDTO config = new DingTalkProcessNodeSubmitDTO();
        config.setType(DingTalkNodeTypeEnum.APPROVER);
        config.setName("部门审批");
        config.setNodeId("node1");

        DingTalkProcessNodeSubmitPropertiesDTO properties = new DingTalkProcessNodeSubmitPropertiesDTO();
        properties.setCommonApprover(DingTalkCommonApproverEnum.SPECIFIED_MEMBER);
        properties.setUserList(Arrays.asList("user123", "user456"));
        properties.setActType(DingTalkActTypeEnum.AND);
        properties.setApprovalType(DingTalkApprovalTypeEnum.MANUAL);

        config.setProperties(properties);
        return config;
    }
}
