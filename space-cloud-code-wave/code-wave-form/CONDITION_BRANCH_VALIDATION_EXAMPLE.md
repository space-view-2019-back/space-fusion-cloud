# 条件分支校验示例

## 概述

本文档展示了新的条件分支校验功能，该功能允许对条件节点只校验条件分支中的第一个节点和它后面跟着的节点。

## 流程图示例

根据提供的流程图，系统支持以下条件分支校验：

### 条件分支1（优先级1 - 左侧红色框）
- **时长判断**：条件节点，判断请假时长 >= 2
- **部门领导审批**：审批节点，审批人：王欢

### 条件分支2（优先级2 - 中间路径）
- **时长判断**：条件节点，判断请假时长 <= 2
- **审批46702**：审批节点，审批人：吕广强

### 条件分支3（优先级3 - 右侧路径）
- **默认条件**：条件节点，其他条件进入此流程

## 前端调用示例

### 条件分支1校验

```javascript
const submitData = {
    busType: 'LOW_CODE_BUSINESS',
    refId: formId,
    mainTableData: formData,
    processNodeConfigList: [
        {
            nodeId: 'start',
            type: 'START',
            name: '开始'
        },
        {
            nodeId: 'superior_leader_approval',
            type: 'APPROVER',
            name: '上级领导审批',
            properties: {
                commonApprover: 'SPECIFIED_MEMBER',
                actType: 'AND',
                userList: ['1']
            }
        },
        {
            nodeId: 'add_condition',
            type: 'ROUTE',
            name: '添加条件'
        },
        {
            nodeId: 'duration_judgment_1',
            type: 'CONDITION',
            name: '时长判断'
        },
        {
            nodeId: 'dept_manager_approval',
            type: 'APPROVER',
            name: '部门领导审批',
            properties: {
                commonApprover: 'SPECIFIED_MEMBER',
                actType: 'AND',
                userList: ['2']
            }
        },
        {
            nodeId: 'cc_52210',
            type: 'NOTIFIER',
            name: '抄送52210',
            properties: {
                userList: ['1', '3']
            }
        }
    ],
    currentUserId: currentUser.id,
    refInfo: refInfoJson
};
```

### 条件分支2校验

```javascript
const submitData = {
    busType: 'LOW_CODE_BUSINESS',
    refId: formId,
    mainTableData: formData,
    processNodeConfigList: [
        {
            nodeId: 'start',
            type: 'START',
            name: '开始'
        },
        {
            nodeId: 'superior_leader_approval',
            type: 'APPROVER',
            name: '上级领导审批',
            properties: {
                commonApprover: 'SPECIFIED_MEMBER',
                actType: 'AND',
                userList: ['1']
            }
        },
        {
            nodeId: 'add_condition',
            type: 'ROUTE',
            name: '添加条件'
        },
        {
            nodeId: 'duration_judgment_2',
            type: 'CONDITION',
            name: '时长判断'
        },
        {
            nodeId: 'approval_46702',
            type: 'APPROVER',
            name: '审批46702',
            properties: {
                commonApprover: 'SPECIFIED_MEMBER',
                actType: 'AND',
                userList: ['1']
            }
        },
        {
            nodeId: 'cc_52210',
            type: 'NOTIFIER',
            name: '抄送52210',
            properties: {
                userList: ['1', '3']
            }
        }
    ],
    currentUserId: currentUser.id,
    refInfo: refInfoJson
};
```

### 条件分支3校验

```javascript
const submitData = {
    busType: 'LOW_CODE_BUSINESS',
    refId: formId,
    mainTableData: formData,
    processNodeConfigList: [
        {
            nodeId: 'start',
            type: 'START',
            name: '开始'
        },
        {
            nodeId: 'superior_leader_approval',
            type: 'APPROVER',
            name: '上级领导审批',
            properties: {
                commonApprover: 'SPECIFIED_MEMBER',
                actType: 'AND',
                userList: ['1']
            }
        },
        {
            nodeId: 'add_condition',
            type: 'ROUTE',
            name: '添加条件'
        },
        {
            nodeId: 'default_condition',
            type: 'CONDITION',
            name: '默认条件'
        },
        {
            nodeId: 'cc_52210',
            type: 'NOTIFIER',
            name: '抄送52210',
            properties: {
                userList: ['1', '3']
            }
        }
    ],
    currentUserId: currentUser.id,
    refInfo: refInfoJson
};
```

## 后端校验逻辑

### 1. 条件分支节点确定

系统会根据提交的节点列表，确定需要校验的条件分支：

```java
private Set<String> determineConditionBranchNodes(List<DingTalkProcessNodeSubmitDTO> nodeList, DingTalkProcessNodeDTO definedConfig) {
    Set<String> definedNodeIds = new HashSet<>();
    
    // 收集所有非条件节点（基础节点）
    definedNodeIds.addAll(filterNonConditionNodes(definedConfig));
    
    // 如果提交的节点列表包含条件分支的节点，则添加对应的条件分支节点
    for (DingTalkProcessNodeSubmitDTO submittedNode : nodeList) {
        if (submittedNode.getType() == DingTalkNodeTypeEnum.CONDITION) {
            // 找到对应的条件分支节点
            Set<String> conditionBranchNodes = findConditionBranchNodes(submittedNode.getNodeId(), definedConfig);
            definedNodeIds.addAll(conditionBranchNodes);
        }
    }
    
    return definedNodeIds;
}
```

### 2. 条件分支节点查找

系统会查找条件分支中的第一个节点和它后面跟着的节点：

```java
private Set<String> findConditionBranchNodes(String conditionNodeId, DingTalkProcessNodeDTO definedConfig) {
    Set<String> branchNodes = new HashSet<>();
    
    // 递归查找条件节点
    DingTalkProcessNodeDTO conditionNode = findNodeById(conditionNodeId, definedConfig);
    if (conditionNode != null && !CollectionUtils.isEmpty(conditionNode.getConditionNodes())) {
        // 遍历所有条件分支
        for (DingTalkProcessNodeDTO branch : conditionNode.getConditionNodes()) {
            // 添加条件分支中的第一个节点
            if (StringUtils.hasText(branch.getNodeId())) {
                branchNodes.add(branch.getNodeId());
            }
            
            // 添加条件分支中第一个节点后面的节点
            if (branch.getChildNode() != null) {
                branchNodes.addAll(collectConditionBranchChildNodes(branch.getChildNode()));
            }
        }
    }
    
    return branchNodes;
}
```

## 校验规则

### 1. 节点结构校验
- 只校验条件分支中的第一个节点和它后面跟着的节点
- 条件节点本身不参与校验
- 基础节点（如开始节点、上级领导审批等）正常校验

### 2. 节点类型校验
- 校验节点类型是否匹配
- 校验节点属性是否匹配
- 校验必需属性是否存在

### 3. 错误处理
- 节点类型不匹配时抛出异常
- 缺少必要节点时抛出异常
- 节点属性不匹配时抛出异常

## 测试用例

### 1. 正常场景测试
- 条件分支1校验通过
- 条件分支2校验通过
- 条件分支3校验通过
- 混合条件分支校验通过

### 2. 异常场景测试
- 条件分支节点类型不匹配
- 条件分支节点缺失
- 节点属性不匹配

## 总结

新的条件分支校验功能提供了更精确的校验逻辑，只校验条件分支中的第一个节点和它后面跟着的节点，避免了不必要的校验，提高了系统的灵活性和效率。

这种设计特别适合复杂的条件分支场景，如请假审批流程中的不同时长条件分支，每个分支都有其特定的审批节点和流程。
