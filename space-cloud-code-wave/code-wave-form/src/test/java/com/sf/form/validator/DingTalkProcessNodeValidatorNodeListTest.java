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
 * 钉钉流程节点列表配置校验器测试
 *
 * @author system
 * @since 2025-01-15
 */
@ExtendWith(MockitoExtension.class)
class DingTalkProcessNodeValidatorNodeListTest {

    @Mock
    private ObjectMapper objectMapper;

    @InjectMocks
    private DingTalkProcessNodeValidator validator;

    private ProcessConfigInfo processConfig;

    @BeforeEach
    void setUp() {
        // 设置测试数据
        setupTestData();
    }

    private void setupTestData() {
        // 创建有效的流程配置
        processConfig = new ProcessConfigInfo();
        processConfig.setProcessJson(createValidProcessJson());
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
                }
            }
            """;
    }

    @Test
    void testValidateProcessNodeConfigList_Success() throws Exception {
        // 创建有效的节点列表
        List<DingTalkProcessNodeSubmitDTO> nodeList = createValidNodeList();
        
        // 模拟ObjectMapper行为
        when(objectMapper.readValue(any(String.class), any(Class.class)))
            .thenReturn(createValidProcessNodeConfig());

        // 执行校验
        assertDoesNotThrow(() -> {
            validator.validateProcessNodeConfigList(nodeList, processConfig);
        });
    }

    @Test
    void testValidateProcessNodeConfigList_EmptyList() {
        // 测试空列表
        assertThrows(InvalidParamException.class, () -> {
            validator.validateProcessNodeConfigList(new ArrayList<>(), processConfig);
        });
    }

    @Test
    void testValidateProcessNodeConfigList_NullList() {
        // 测试null列表
        assertThrows(InvalidParamException.class, () -> {
            validator.validateProcessNodeConfigList(null, processConfig);
        });
    }

    @Test
    void testValidateProcessNodeConfigList_NullProcessConfig() {
        // 测试空流程配置
        List<DingTalkProcessNodeSubmitDTO> nodeList = createValidNodeList();
        assertThrows(InvalidParamException.class, () -> {
            validator.validateProcessNodeConfigList(nodeList, null);
        });
    }

    @Test
    void testValidateProcessNodeConfigList_EmptyProcessJson() {
        // 测试空的流程JSON
        ProcessConfigInfo emptyConfig = new ProcessConfigInfo();
        emptyConfig.setProcessJson("");
        
        List<DingTalkProcessNodeSubmitDTO> nodeList = createValidNodeList();
        assertThrows(InvalidParamException.class, () -> {
            validator.validateProcessNodeConfigList(nodeList, emptyConfig);
        });
    }

    @Test
    void testValidateProcessNodeConfigList_InvalidProcessJson() throws Exception {
        // 测试无效的流程JSON
        ProcessConfigInfo invalidConfig = new ProcessConfigInfo();
        invalidConfig.setProcessJson("invalid json");

        when(objectMapper.readValue(any(String.class), any(Class.class)))
            .thenThrow(new RuntimeException("Invalid JSON"));

        List<DingTalkProcessNodeSubmitDTO> nodeList = createValidNodeList();
        assertThrows(InvalidParamException.class, () -> {
            validator.validateProcessNodeConfigList(nodeList, invalidConfig);
        });
    }

    @Test
    void testValidateProcessNodeConfigList_NodeIdMismatch() throws Exception {
        // 创建节点ID不匹配的列表
        List<DingTalkProcessNodeSubmitDTO> mismatchedList = createValidNodeList();
        mismatchedList.get(0).setNodeId("wrong_node_id");

        when(objectMapper.readValue(any(String.class), any(Class.class)))
            .thenReturn(createValidProcessNodeConfig());

        assertThrows(InvalidParamException.class, () -> {
            validator.validateProcessNodeConfigList(mismatchedList, processConfig);
        });
    }

    @Test
    void testValidateProcessNodeConfigList_NodeTypeMismatch() throws Exception {
        // 创建节点类型不匹配的列表
        List<DingTalkProcessNodeSubmitDTO> typeMismatchedList = createValidNodeList();
        typeMismatchedList.get(0).setType(DingTalkNodeTypeEnum.ROUTE);

        when(objectMapper.readValue(any(String.class), any(Class.class)))
            .thenReturn(createValidProcessNodeConfig());

        assertThrows(InvalidParamException.class, () -> {
            validator.validateProcessNodeConfigList(typeMismatchedList, processConfig);
        });
    }

    @Test
    void testValidateProcessNodeConfigList_NodeNameMismatch() throws Exception {
        // 创建节点名称不匹配的列表
        List<DingTalkProcessNodeSubmitDTO> nameMismatchedList = createValidNodeList();
        nameMismatchedList.get(0).setName("错误的名称");

        when(objectMapper.readValue(any(String.class), any(Class.class)))
            .thenReturn(createValidProcessNodeConfig());

        assertThrows(InvalidParamException.class, () -> {
            validator.validateProcessNodeConfigList(nameMismatchedList, processConfig);
        });
    }

    @Test
    void testValidateProcessNodeConfigList_MissingCommonApprover() throws Exception {
        // 创建缺少审批人配置的列表
        List<DingTalkProcessNodeSubmitDTO> missingApproverList = createValidNodeList();
        missingApproverList.get(0).getProperties().setCommonApprover(null);

        when(objectMapper.readValue(any(String.class), any(Class.class)))
            .thenReturn(createValidProcessNodeConfig());

        assertThrows(InvalidParamException.class, () -> {
            validator.validateProcessNodeConfigList(missingApproverList, processConfig);
        });
    }

    @Test
    void testValidateProcessNodeConfigList_SpecifiedMemberWithoutUserList() throws Exception {
        // 创建指定成员但没有用户列表的列表
        List<DingTalkProcessNodeSubmitDTO> noUserList = createValidNodeList();
        noUserList.get(0).getProperties().setCommonApprover(DingTalkCommonApproverEnum.SPECIFIED_MEMBER);
        noUserList.get(0).getProperties().setUserList(null);

        when(objectMapper.readValue(any(String.class), any(Class.class)))
            .thenReturn(createValidProcessNodeConfig());

        assertThrows(InvalidParamException.class, () -> {
            validator.validateProcessNodeConfigList(noUserList, processConfig);
        });
    }

    @Test
    void testValidateProcessNodeConfigList_RoleWithoutRoleList() throws Exception {
        // 创建角色审批但没有角色列表的列表
        List<DingTalkProcessNodeSubmitDTO> noRoleList = createValidNodeList();
        noRoleList.get(0).getProperties().setCommonApprover(DingTalkCommonApproverEnum.ROLE);
        noRoleList.get(0).getProperties().setRoleList(null);

        when(objectMapper.readValue(any(String.class), any(Class.class)))
            .thenReturn(createValidProcessNodeConfig());

        assertThrows(InvalidParamException.class, () -> {
            validator.validateProcessNodeConfigList(noRoleList, processConfig);
        });
    }

    @Test
    void testValidateProcessNodeConfigList_MissingActType() throws Exception {
        // 创建缺少审批方式的列表
        List<DingTalkProcessNodeSubmitDTO> missingActTypeList = createValidNodeList();
        missingActTypeList.get(0).getProperties().setActType(null);

        when(objectMapper.readValue(any(String.class), any(Class.class)))
            .thenReturn(createValidProcessNodeConfig());

        assertThrows(InvalidParamException.class, () -> {
            validator.validateProcessNodeConfigList(missingActTypeList, processConfig);
        });
    }

    @Test
    void testValidateProcessNodeConfigList_MissingApprovalType() throws Exception {
        // 创建缺少审批类型的列表
        List<DingTalkProcessNodeSubmitDTO> missingApprovalTypeList = createValidNodeList();
        missingApprovalTypeList.get(0).getProperties().setApprovalType(null);

        when(objectMapper.readValue(any(String.class), any(Class.class)))
            .thenReturn(createValidProcessNodeConfig());

        assertThrows(InvalidParamException.class, () -> {
            validator.validateProcessNodeConfigList(missingApprovalTypeList, processConfig);
        });
    }

    @Test
    void testValidateProcessNodeConfigList_EmptyUserList() throws Exception {
        // 创建指定成员但用户列表为空的列表
        List<DingTalkProcessNodeSubmitDTO> emptyUserList = createValidNodeList();
        emptyUserList.get(0).getProperties().setCommonApprover(DingTalkCommonApproverEnum.SPECIFIED_MEMBER);
        emptyUserList.get(0).getProperties().setUserList(new ArrayList<>());

        when(objectMapper.readValue(any(String.class), any(Class.class)))
            .thenReturn(createValidProcessNodeConfig());

        assertThrows(InvalidParamException.class, () -> {
            validator.validateProcessNodeConfigList(emptyUserList, processConfig);
        });
    }

    @Test
    void testValidateProcessNodeConfigList_EmptyRoleList() throws Exception {
        // 创建角色审批但角色列表为空的列表
        List<DingTalkProcessNodeSubmitDTO> emptyRoleList = createValidNodeList();
        emptyRoleList.get(0).getProperties().setCommonApprover(DingTalkCommonApproverEnum.ROLE);
        emptyRoleList.get(0).getProperties().setRoleList(new ArrayList<>());

        when(objectMapper.readValue(any(String.class), any(Class.class)))
            .thenReturn(createValidProcessNodeConfig());

        assertThrows(InvalidParamException.class, () -> {
            validator.validateProcessNodeConfigList(emptyRoleList, processConfig);
        });
    }

    @Test
    void testValidateProcessNodeConfigList_SelfApprover() throws Exception {
        // 测试自己审批的配置（应该通过校验）
        List<DingTalkProcessNodeSubmitDTO> selfApproverList = createValidNodeList();
        selfApproverList.get(0).getProperties().setCommonApprover(DingTalkCommonApproverEnum.SELF);
        selfApproverList.get(0).getProperties().setUserList(null);
        selfApproverList.get(0).getProperties().setRoleList(null);

        when(objectMapper.readValue(any(String.class), any(Class.class)))
            .thenReturn(createValidProcessNodeConfig());

        assertDoesNotThrow(() -> {
            validator.validateProcessNodeConfigList(selfApproverList, processConfig);
        });
    }

    @Test
    void testExtractVariablesFromNodeList_Success() {
        // 创建有效的节点列表
        List<DingTalkProcessNodeSubmitDTO> nodeList = createValidNodeList();
        Map<String, Object> formData = new HashMap<>();
        
        // 执行参数提取
        Map<String, Object> variables = validator.extractVariablesFromNodeList(nodeList, formData);
        
        // 验证提取的参数
        assertNotNull(variables);
        assertTrue(variables.containsKey("approvalType_node1"));
        assertTrue(variables.containsKey("actType_node1"));
        assertTrue(variables.containsKey("approvers_node1"));
        assertEquals("SPECIFIED_MEMBER", variables.get("approvalType_node1"));
        assertEquals("AND", variables.get("actType_node1"));
        assertEquals(Arrays.asList("user123", "user456"), variables.get("approvers_node1"));
    }

    @Test
    void testExtractVariablesFromNodeList_EmptyList() {
        // 测试空列表
        Map<String, Object> formData = new HashMap<>();
        Map<String, Object> variables = validator.extractVariablesFromNodeList(new ArrayList<>(), formData);
        
        assertNotNull(variables);
        assertTrue(variables.isEmpty());
    }

    @Test
    void testExtractVariablesFromNodeList_NullList() {
        // 测试null列表
        Map<String, Object> formData = new HashMap<>();
        Map<String, Object> variables = validator.extractVariablesFromNodeList(null, formData);
        
        assertNotNull(variables);
        assertTrue(variables.isEmpty());
    }

    /**
     * 创建有效的节点列表
     */
    private List<DingTalkProcessNodeSubmitDTO> createValidNodeList() {
        List<DingTalkProcessNodeSubmitDTO> nodeList = new ArrayList<>();
        
        DingTalkProcessNodeSubmitDTO node = new DingTalkProcessNodeSubmitDTO();
        node.setType(DingTalkNodeTypeEnum.APPROVER);
        node.setName("部门审批");
        node.setNodeId("node1");

        DingTalkProcessNodeSubmitPropertiesDTO properties = new DingTalkProcessNodeSubmitPropertiesDTO();
        properties.setCommonApprover(DingTalkCommonApproverEnum.SPECIFIED_MEMBER);
        properties.setUserList(Arrays.asList("user123", "user456"));
        properties.setActType(DingTalkActTypeEnum.AND);
        properties.setApprovalType(DingTalkApprovalTypeEnum.MANUAL);

        node.setProperties(properties);
        nodeList.add(node);
        
        return nodeList;
    }

    /**
     * 创建有效的流程节点配置（用于模拟ObjectMapper返回）
     */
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
        return config;
    }
}
