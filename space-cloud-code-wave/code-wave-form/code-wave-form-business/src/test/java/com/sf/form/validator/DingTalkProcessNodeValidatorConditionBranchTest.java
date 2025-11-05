package com.sf.form.validator;

import com.sf.form.model.dto.DingTalkProcessNodeSubmitDTO;
import com.sf.form.model.dto.DingTalkProcessNodeSubmitPropertiesDTO;
import com.sf.form.model.enums.DingTalkNodeTypeEnum;
import com.sf.form.model.enums.DingTalkCommonApproverEnum;
import com.sf.form.model.enums.DingTalkActTypeEnum;
import com.sf.form.model.vo.ProcessConfigInfo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 条件分支校验测试
 * 测试条件节点只校验条件分支中的第一个节点和它后面跟着的节点
 */
@ExtendWith(MockitoExtension.class)
class DingTalkProcessNodeValidatorConditionBranchTest {

    @InjectMocks
    private DingTalkProcessNodeValidator validator;

    private ProcessConfigInfo processConfig;

    @BeforeEach
    void setUp() {
        // 模拟流程配置，包含条件分支
        processConfig = new ProcessConfigInfo();
        processConfig.setProcessJson(createProcessJsonWithConditionBranches());
    }

    /**
     * 测试条件分支1的校验（优先级1 - 左侧红色框）
     * 只校验"时长判断"和"部门领导审批"节点
     */
    @Test
    void testValidateConditionBranch1() {
        // 准备测试数据 - 条件分支1的节点
        List<DingTalkProcessNodeSubmitDTO> nodeList = createConditionBranch1Nodes();

        // 执行校验
        assertDoesNotThrow(() -> {
            validator.validateProcessNodeConfigList(nodeList, processConfig);
        });
    }

    /**
     * 测试条件分支2的校验（优先级2 - 中间路径）
     * 只校验"时长判断"和"审批46702"节点
     */
    @Test
    void testValidateConditionBranch2() {
        // 准备测试数据 - 条件分支2的节点
        List<DingTalkProcessNodeSubmitDTO> nodeList = createConditionBranch2Nodes();

        // 执行校验
        assertDoesNotThrow(() -> {
            validator.validateProcessNodeConfigList(nodeList, processConfig);
        });
    }

    /**
     * 测试条件分支3的校验（优先级3 - 右侧路径）
     * 只校验"默认条件"节点
     */
    @Test
    void testValidateConditionBranch3() {
        // 准备测试数据 - 条件分支3的节点
        List<DingTalkProcessNodeSubmitDTO> nodeList = createConditionBranch3Nodes();

        // 执行校验
        assertDoesNotThrow(() -> {
            validator.validateProcessNodeConfigList(nodeList, processConfig);
        });
    }

    /**
     * 测试混合条件分支校验
     * 同时校验多个条件分支的节点
     */
    @Test
    void testValidateMixedConditionBranches() {
        // 准备测试数据 - 混合条件分支的节点
        List<DingTalkProcessNodeSubmitDTO> nodeList = createMixedConditionBranchNodes();

        // 执行校验
        assertDoesNotThrow(() -> {
            validator.validateProcessNodeConfigList(nodeList, processConfig);
        });
    }

    /**
     * 测试条件分支节点类型不匹配
     */
    @Test
    void testValidateConditionBranchTypeMismatch() {
        // 准备测试数据 - 错误的节点类型
        List<DingTalkProcessNodeSubmitDTO> nodeList = createConditionBranchWithWrongType();

        // 执行校验，应该抛出异常
        assertThrows(Exception.class, () -> {
            validator.validateProcessNodeConfigList(nodeList, processConfig);
        });
    }

    /**
     * 测试条件分支节点缺失
     */
    @Test
    void testValidateConditionBranchMissingNode() {
        // 准备测试数据 - 缺少必要的节点
        List<DingTalkProcessNodeSubmitDTO> nodeList = createConditionBranchWithMissingNode();

        // 执行校验，应该抛出异常
        assertThrows(Exception.class, () -> {
            validator.validateProcessNodeConfigList(nodeList, processConfig);
        });
    }

    /**
     * 创建包含条件分支的流程配置JSON
     */
    private String createProcessJsonWithConditionBranches() {
        return """
        {
            "nodeId": "start",
            "type": "START",
            "name": "开始",
            "childNode": {
                "nodeId": "superior_leader_approval",
                "type": "APPROVER",
                "name": "上级领导审批",
                "properties": {
                    "commonApprover": "SPECIFIED_MEMBER",
                    "actType": "AND",
                    "userList": [1]
                },
                "childNode": {
                    "nodeId": "add_condition",
                    "type": "ROUTE",
                    "name": "添加条件",
                    "conditionNodes": [
                        {
                            "nodeId": "duration_judgment_1",
                            "type": "CONDITION",
                            "name": "时长判断",
                            "properties": {
                                "conditions": [
                                    {
                                        "type": "field",
                                        "key": "leave_duration",
                                        "logic": "ge",
                                        "value": 2
                                    }
                                ]
                            },
                            "childNode": {
                                "nodeId": "dept_manager_approval",
                                "type": "APPROVER",
                                "name": "部门领导审批",
                                "properties": {
                                    "commonApprover": "SPECIFIED_MEMBER",
                                    "actType": "AND",
                                    "userList": [2]
                                }
                            }
                        },
                        {
                            "nodeId": "duration_judgment_2",
                            "type": "CONDITION",
                            "name": "时长判断",
                            "properties": {
                                "conditions": [
                                    {
                                        "type": "field",
                                        "key": "leave_duration",
                                        "logic": "le",
                                        "value": 2
                                    }
                                ]
                            },
                            "childNode": {
                                "nodeId": "approval_46702",
                                "type": "APPROVER",
                                "name": "审批46702",
                                "properties": {
                                    "commonApprover": "SPECIFIED_MEMBER",
                                    "actType": "AND",
                                    "userList": [1]
                                }
                            }
                        },
                        {
                            "nodeId": "default_condition",
                            "type": "CONDITION",
                            "name": "默认条件",
                            "properties": {
                                "conditions": [
                                    {
                                        "type": "field",
                                        "key": "other",
                                        "logic": "eq",
                                        "value": "default"
                                    }
                                ]
                            }
                        }
                    ],
                    "childNode": {
                        "nodeId": "cc_52210",
                        "type": "CC",
                        "name": "抄送52210",
                        "properties": {
                            "userList": [1, 3]
                        }
                    }
                }
            }
        }
        """;
    }

    /**
     * 创建条件分支1的节点列表（优先级1 - 左侧红色框）
     */
    private List<DingTalkProcessNodeSubmitDTO> createConditionBranch1Nodes() {
        List<DingTalkProcessNodeSubmitDTO> nodeList = new ArrayList<>();

        // 基础节点
        DingTalkProcessNodeSubmitDTO startNode = new DingTalkProcessNodeSubmitDTO();
        startNode.setNodeId("start");
        startNode.setType(DingTalkNodeTypeEnum.START);
        startNode.setName("开始");
        nodeList.add(startNode);

        DingTalkProcessNodeSubmitDTO superiorLeaderNode = new DingTalkProcessNodeSubmitDTO();
        superiorLeaderNode.setNodeId("superior_leader_approval");
        superiorLeaderNode.setType(DingTalkNodeTypeEnum.APPROVER);
        superiorLeaderNode.setName("上级领导审批");
        DingTalkProcessNodeSubmitPropertiesDTO properties1 = new DingTalkProcessNodeSubmitPropertiesDTO();
        properties1.setCommonApprover(DingTalkCommonApproverEnum.SPECIFIED_MEMBER);
        properties1.setActType(DingTalkActTypeEnum.AND);
        properties1.setUserList(List.of("1"));
        superiorLeaderNode.setProperties(properties1);
        nodeList.add(superiorLeaderNode);

        // 条件分支1的节点
        DingTalkProcessNodeSubmitDTO conditionNode = new DingTalkProcessNodeSubmitDTO();
        conditionNode.setNodeId("add_condition");
        conditionNode.setType(DingTalkNodeTypeEnum.ROUTE);
        conditionNode.setName("添加条件");
        nodeList.add(conditionNode);

        DingTalkProcessNodeSubmitDTO durationJudgment1 = new DingTalkProcessNodeSubmitDTO();
        durationJudgment1.setNodeId("duration_judgment_1");
        durationJudgment1.setType(DingTalkNodeTypeEnum.CONDITION);
        durationJudgment1.setName("时长判断");
        nodeList.add(durationJudgment1);

        DingTalkProcessNodeSubmitDTO deptManagerNode = new DingTalkProcessNodeSubmitDTO();
        deptManagerNode.setNodeId("dept_manager_approval");
        deptManagerNode.setType(DingTalkNodeTypeEnum.APPROVER);
        deptManagerNode.setName("部门领导审批");
        DingTalkProcessNodeSubmitPropertiesDTO properties2 = new DingTalkProcessNodeSubmitPropertiesDTO();
        properties2.setCommonApprover(DingTalkCommonApproverEnum.SPECIFIED_MEMBER);
        properties2.setActType(DingTalkActTypeEnum.AND);
        properties2.setUserList(List.of("2"));
        deptManagerNode.setProperties(properties2);
        nodeList.add(deptManagerNode);

        DingTalkProcessNodeSubmitDTO ccNode = new DingTalkProcessNodeSubmitDTO();
        ccNode.setNodeId("cc_52210");
        ccNode.setType(DingTalkNodeTypeEnum.NOTIFIER);
        ccNode.setName("抄送52210");
        DingTalkProcessNodeSubmitPropertiesDTO properties3 = new DingTalkProcessNodeSubmitPropertiesDTO();
        properties3.setUserList(List.of("1", "3"));
        ccNode.setProperties(properties3);
        nodeList.add(ccNode);

        return nodeList;
    }

    /**
     * 创建条件分支2的节点列表（优先级2 - 中间路径）
     */
    private List<DingTalkProcessNodeSubmitDTO> createConditionBranch2Nodes() {
        List<DingTalkProcessNodeSubmitDTO> nodeList = new ArrayList<>();

        // 基础节点
        DingTalkProcessNodeSubmitDTO startNode = new DingTalkProcessNodeSubmitDTO();
        startNode.setNodeId("start");
        startNode.setType(DingTalkNodeTypeEnum.START);
        startNode.setName("开始");
        nodeList.add(startNode);

        DingTalkProcessNodeSubmitDTO superiorLeaderNode = new DingTalkProcessNodeSubmitDTO();
        superiorLeaderNode.setNodeId("superior_leader_approval");
        superiorLeaderNode.setType(DingTalkNodeTypeEnum.APPROVER);
        superiorLeaderNode.setName("上级领导审批");
        DingTalkProcessNodeSubmitPropertiesDTO properties1 = new DingTalkProcessNodeSubmitPropertiesDTO();
        properties1.setCommonApprover(DingTalkCommonApproverEnum.SPECIFIED_MEMBER);
        properties1.setActType(DingTalkActTypeEnum.AND);
        properties1.setUserList(List.of("1"));
        superiorLeaderNode.setProperties(properties1);
        nodeList.add(superiorLeaderNode);

        // 条件分支2的节点
        DingTalkProcessNodeSubmitDTO conditionNode = new DingTalkProcessNodeSubmitDTO();
        conditionNode.setNodeId("add_condition");
        conditionNode.setType(DingTalkNodeTypeEnum.ROUTE);
        conditionNode.setName("添加条件");
        nodeList.add(conditionNode);

        DingTalkProcessNodeSubmitDTO durationJudgment2 = new DingTalkProcessNodeSubmitDTO();
        durationJudgment2.setNodeId("duration_judgment_2");
        durationJudgment2.setType(DingTalkNodeTypeEnum.CONDITION);
        durationJudgment2.setName("时长判断");
        nodeList.add(durationJudgment2);

        DingTalkProcessNodeSubmitDTO approval46702Node = new DingTalkProcessNodeSubmitDTO();
        approval46702Node.setNodeId("approval_46702");
        approval46702Node.setType(DingTalkNodeTypeEnum.APPROVER);
        approval46702Node.setName("审批46702");
        DingTalkProcessNodeSubmitPropertiesDTO properties2 = new DingTalkProcessNodeSubmitPropertiesDTO();
        properties2.setCommonApprover(DingTalkCommonApproverEnum.SPECIFIED_MEMBER);
        properties2.setActType(DingTalkActTypeEnum.AND);
        properties2.setUserList(List.of("1"));
        approval46702Node.setProperties(properties2);
        nodeList.add(approval46702Node);

        DingTalkProcessNodeSubmitDTO ccNode = new DingTalkProcessNodeSubmitDTO();
        ccNode.setNodeId("cc_52210");
        ccNode.setType(DingTalkNodeTypeEnum.NOTIFIER);
        ccNode.setName("抄送52210");
        DingTalkProcessNodeSubmitPropertiesDTO properties3 = new DingTalkProcessNodeSubmitPropertiesDTO();
        properties3.setUserList(List.of("1", "3"));
        ccNode.setProperties(properties3);
        nodeList.add(ccNode);

        return nodeList;
    }

    /**
     * 创建条件分支3的节点列表（优先级3 - 右侧路径）
     */
    private List<DingTalkProcessNodeSubmitDTO> createConditionBranch3Nodes() {
        List<DingTalkProcessNodeSubmitDTO> nodeList = new ArrayList<>();

        // 基础节点
        DingTalkProcessNodeSubmitDTO startNode = new DingTalkProcessNodeSubmitDTO();
        startNode.setNodeId("start");
        startNode.setType(DingTalkNodeTypeEnum.START);
        startNode.setName("开始");
        nodeList.add(startNode);

        DingTalkProcessNodeSubmitDTO superiorLeaderNode = new DingTalkProcessNodeSubmitDTO();
        superiorLeaderNode.setNodeId("superior_leader_approval");
        superiorLeaderNode.setType(DingTalkNodeTypeEnum.APPROVER);
        superiorLeaderNode.setName("上级领导审批");
        DingTalkProcessNodeSubmitPropertiesDTO properties1 = new DingTalkProcessNodeSubmitPropertiesDTO();
        properties1.setCommonApprover(DingTalkCommonApproverEnum.SPECIFIED_MEMBER);
        properties1.setActType(DingTalkActTypeEnum.AND);
        properties1.setUserList(List.of("1"));
        superiorLeaderNode.setProperties(properties1);
        nodeList.add(superiorLeaderNode);

        // 条件分支3的节点
        DingTalkProcessNodeSubmitDTO conditionNode = new DingTalkProcessNodeSubmitDTO();
        conditionNode.setNodeId("add_condition");
        conditionNode.setType(DingTalkNodeTypeEnum.ROUTE);
        conditionNode.setName("添加条件");
        nodeList.add(conditionNode);

        DingTalkProcessNodeSubmitDTO defaultConditionNode = new DingTalkProcessNodeSubmitDTO();
        defaultConditionNode.setNodeId("default_condition");
        defaultConditionNode.setType(DingTalkNodeTypeEnum.CONDITION);
        defaultConditionNode.setName("默认条件");
        nodeList.add(defaultConditionNode);

        DingTalkProcessNodeSubmitDTO ccNode = new DingTalkProcessNodeSubmitDTO();
        ccNode.setNodeId("cc_52210");
        ccNode.setType(DingTalkNodeTypeEnum.NOTIFIER);
        ccNode.setName("抄送52210");
        DingTalkProcessNodeSubmitPropertiesDTO properties3 = new DingTalkProcessNodeSubmitPropertiesDTO();
        properties3.setUserList(List.of("1", "3"));
        ccNode.setProperties(properties3);
        nodeList.add(ccNode);

        return nodeList;
    }

    /**
     * 创建混合条件分支的节点列表
     */
    private List<DingTalkProcessNodeSubmitDTO> createMixedConditionBranchNodes() {
        List<DingTalkProcessNodeSubmitDTO> nodeList = new ArrayList<>();

        // 基础节点
        DingTalkProcessNodeSubmitDTO startNode = new DingTalkProcessNodeSubmitDTO();
        startNode.setNodeId("start");
        startNode.setType(DingTalkNodeTypeEnum.START);
        startNode.setName("开始");
        nodeList.add(startNode);

        DingTalkProcessNodeSubmitDTO superiorLeaderNode = new DingTalkProcessNodeSubmitDTO();
        superiorLeaderNode.setNodeId("superior_leader_approval");
        superiorLeaderNode.setType(DingTalkNodeTypeEnum.APPROVER);
        superiorLeaderNode.setName("上级领导审批");
        DingTalkProcessNodeSubmitPropertiesDTO properties1 = new DingTalkProcessNodeSubmitPropertiesDTO();
        properties1.setCommonApprover(DingTalkCommonApproverEnum.SPECIFIED_MEMBER);
        properties1.setActType(DingTalkActTypeEnum.AND);
        properties1.setUserList(List.of("1"));
        superiorLeaderNode.setProperties(properties1);
        nodeList.add(superiorLeaderNode);

        // 条件节点
        DingTalkProcessNodeSubmitDTO conditionNode = new DingTalkProcessNodeSubmitDTO();
        conditionNode.setNodeId("add_condition");
        conditionNode.setType(DingTalkNodeTypeEnum.ROUTE);
        conditionNode.setName("添加条件");
        nodeList.add(conditionNode);

        // 条件分支1的节点
        DingTalkProcessNodeSubmitDTO durationJudgment1 = new DingTalkProcessNodeSubmitDTO();
        durationJudgment1.setNodeId("duration_judgment_1");
        durationJudgment1.setType(DingTalkNodeTypeEnum.CONDITION);
        durationJudgment1.setName("时长判断");
        nodeList.add(durationJudgment1);

        DingTalkProcessNodeSubmitDTO deptManagerNode = new DingTalkProcessNodeSubmitDTO();
        deptManagerNode.setNodeId("dept_manager_approval");
        deptManagerNode.setType(DingTalkNodeTypeEnum.APPROVER);
        deptManagerNode.setName("部门领导审批");
        DingTalkProcessNodeSubmitPropertiesDTO properties2 = new DingTalkProcessNodeSubmitPropertiesDTO();
        properties2.setCommonApprover(DingTalkCommonApproverEnum.SPECIFIED_MEMBER);
        properties2.setActType(DingTalkActTypeEnum.AND);
        properties2.setUserList(List.of("2"));
        deptManagerNode.setProperties(properties2);
        nodeList.add(deptManagerNode);

        // 条件分支2的节点
        DingTalkProcessNodeSubmitDTO durationJudgment2 = new DingTalkProcessNodeSubmitDTO();
        durationJudgment2.setNodeId("duration_judgment_2");
        durationJudgment2.setType(DingTalkNodeTypeEnum.CONDITION);
        durationJudgment2.setName("时长判断");
        nodeList.add(durationJudgment2);

        DingTalkProcessNodeSubmitDTO approval46702Node = new DingTalkProcessNodeSubmitDTO();
        approval46702Node.setNodeId("approval_46702");
        approval46702Node.setType(DingTalkNodeTypeEnum.APPROVER);
        approval46702Node.setName("审批46702");
        DingTalkProcessNodeSubmitPropertiesDTO properties3 = new DingTalkProcessNodeSubmitPropertiesDTO();
        properties3.setCommonApprover(DingTalkCommonApproverEnum.SPECIFIED_MEMBER);
        properties3.setActType(DingTalkActTypeEnum.AND);
        properties3.setUserList(List.of("1"));
        approval46702Node.setProperties(properties3);
        nodeList.add(approval46702Node);

        DingTalkProcessNodeSubmitDTO ccNode = new DingTalkProcessNodeSubmitDTO();
        ccNode.setNodeId("cc_52210");
        ccNode.setType(DingTalkNodeTypeEnum.NOTIFIER);
        ccNode.setName("抄送52210");
        DingTalkProcessNodeSubmitPropertiesDTO properties4 = new DingTalkProcessNodeSubmitPropertiesDTO();
        properties4.setUserList(List.of("1", "3"));
        ccNode.setProperties(properties4);
        nodeList.add(ccNode);

        return nodeList;
    }

    /**
     * 创建错误的节点类型
     */
    private List<DingTalkProcessNodeSubmitDTO> createConditionBranchWithWrongType() {
        List<DingTalkProcessNodeSubmitDTO> nodeList = new ArrayList<>();

        // 基础节点
        DingTalkProcessNodeSubmitDTO startNode = new DingTalkProcessNodeSubmitDTO();
        startNode.setNodeId("start");
        startNode.setType(DingTalkNodeTypeEnum.START);
        startNode.setName("开始");
        nodeList.add(startNode);

        DingTalkProcessNodeSubmitDTO superiorLeaderNode = new DingTalkProcessNodeSubmitDTO();
        superiorLeaderNode.setNodeId("superior_leader_approval");
        superiorLeaderNode.setType(DingTalkNodeTypeEnum.APPROVER);
        superiorLeaderNode.setName("上级领导审批");
        DingTalkProcessNodeSubmitPropertiesDTO properties1 = new DingTalkProcessNodeSubmitPropertiesDTO();
        properties1.setCommonApprover(DingTalkCommonApproverEnum.SPECIFIED_MEMBER);
        properties1.setActType(DingTalkActTypeEnum.AND);
        properties1.setUserList(List.of("1"));
        superiorLeaderNode.setProperties(properties1);
        nodeList.add(superiorLeaderNode);

        // 条件分支1的节点 - 错误的类型
        DingTalkProcessNodeSubmitDTO conditionNode = new DingTalkProcessNodeSubmitDTO();
        conditionNode.setNodeId("add_condition");
        conditionNode.setType(DingTalkNodeTypeEnum.ROUTE);
        conditionNode.setName("添加条件");
        nodeList.add(conditionNode);

        DingTalkProcessNodeSubmitDTO durationJudgment1 = new DingTalkProcessNodeSubmitDTO();
        durationJudgment1.setNodeId("duration_judgment_1");
        durationJudgment1.setType(DingTalkNodeTypeEnum.CONDITION);
        durationJudgment1.setName("时长判断");
        nodeList.add(durationJudgment1);

        // 错误的节点类型
        DingTalkProcessNodeSubmitDTO wrongTypeNode = new DingTalkProcessNodeSubmitDTO();
        wrongTypeNode.setNodeId("dept_manager_approval");
        wrongTypeNode.setType(DingTalkNodeTypeEnum.NOTIFIER); // 应该是APPROVER
        wrongTypeNode.setName("部门领导审批");
        nodeList.add(wrongTypeNode);

        return nodeList;
    }

    /**
     * 创建缺少必要节点的条件分支
     */
    private List<DingTalkProcessNodeSubmitDTO> createConditionBranchWithMissingNode() {
        List<DingTalkProcessNodeSubmitDTO> nodeList = new ArrayList<>();

        // 基础节点
        DingTalkProcessNodeSubmitDTO startNode = new DingTalkProcessNodeSubmitDTO();
        startNode.setNodeId("start");
        startNode.setType(DingTalkNodeTypeEnum.START);
        startNode.setName("开始");
        nodeList.add(startNode);

        DingTalkProcessNodeSubmitDTO superiorLeaderNode = new DingTalkProcessNodeSubmitDTO();
        superiorLeaderNode.setNodeId("superior_leader_approval");
        superiorLeaderNode.setType(DingTalkNodeTypeEnum.APPROVER);
        superiorLeaderNode.setName("上级领导审批");
        DingTalkProcessNodeSubmitPropertiesDTO properties1 = new DingTalkProcessNodeSubmitPropertiesDTO();
        properties1.setCommonApprover(DingTalkCommonApproverEnum.SPECIFIED_MEMBER);
        properties1.setActType(DingTalkActTypeEnum.AND);
        properties1.setUserList(List.of("1"));
        superiorLeaderNode.setProperties(properties1);
        nodeList.add(superiorLeaderNode);

        // 条件分支1的节点 - 缺少部门领导审批节点
        DingTalkProcessNodeSubmitDTO conditionNode = new DingTalkProcessNodeSubmitDTO();
        conditionNode.setNodeId("add_condition");
        conditionNode.setType(DingTalkNodeTypeEnum.ROUTE);
        conditionNode.setName("添加条件");
        nodeList.add(conditionNode);

        DingTalkProcessNodeSubmitDTO durationJudgment1 = new DingTalkProcessNodeSubmitDTO();
        durationJudgment1.setNodeId("duration_judgment_1");
        durationJudgment1.setType(DingTalkNodeTypeEnum.CONDITION);
        durationJudgment1.setName("时长判断");
        nodeList.add(durationJudgment1);

        // 缺少部门领导审批节点

        return nodeList;
    }
}
