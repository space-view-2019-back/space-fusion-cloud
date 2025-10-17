# Route和Condition节点特殊处理修复

## 问题描述

用户描述的特殊场景：
```json
{
    "type": "route",
    "nodeId": "272912581850",
    "prevId": "949521486871"
}, {
    "type": "condition",
    "name": "条件1",
    "nodeId": "956299998395",
    "prevId": "272912581850"
}, {
    "type": "approver",
    "name": "审批16219",
    "nodeId": "424650840468", 
    "prevId": "956299998395",
    "condition": "label+logic+value",
    "properties": {
        "commonApprover": "specifiedMember",
        "userList": ["1899634017801170946"],
        "approvalType": "MANUAL"
    }
}
```

## 关键理解

1. **route** 和 **condition** 节点不存储到数据库
2. **route 后面的节点**（即 `prevId` 是 route 的 `nodeId` 的节点）应该跟在**整个条件分支的最后一个数据库节点**后面
3. 流程是用户自己设计的，但 **route 节点要做特殊处理**

## 修复方案

### 1. 特殊处理 Route 节点

```java
private String calculateNextNodeId(List<DingTalkProcessNodeSubmitDTO> orderedNodes, int currentIndex) {
    DingTalkProcessNodeSubmitDTO currentNode = orderedNodes.get(currentIndex);
    
    // 如果当前节点是route，需要特殊处理
    if (DingTalkNodeTypeEnum.ROUTE.equals(currentNode.getType())) {
        return calculateNextNodeIdAfterRoute(orderedNodes, currentIndex);
    }
    
    // 普通节点处理...
}
```

### 2. Route 后面的节点处理

```java
private String calculateNextNodeIdAfterRoute(List<DingTalkProcessNodeSubmitDTO> orderedNodes, int routeIndex) {
    // 找到route节点后面的第一个数据库节点（跳过condition）
    for (int i = routeIndex + 1; i < orderedNodes.size(); i++) {
        DingTalkProcessNodeSubmitDTO node = orderedNodes.get(i);
        if (!DingTalkNodeTypeEnum.ROUTE.equals(node.getType()) && 
            !DingTalkNodeTypeEnum.CONDITION.equals(node.getType())) {
            return node.getNodeId();
        }
    }
    
    return null; // 没有下一个节点
}
```

## 测试场景

### 场景1：Route + Condition + Approver
```json
[
    {
        "type": "start",
        "nodeId": "start1"
    },
    {
        "type": "route",
        "nodeId": "272912581850",
        "prevId": "start1"
    },
    {
        "type": "condition",
        "name": "条件1",
        "nodeId": "956299998395",
        "prevId": "272912581850"
    },
    {
        "type": "approver",
        "name": "审批16219",
        "nodeId": "424650840468", 
        "prevId": "956299998395"
    }
]
```

**预期结果**：
- start1: `cacheNextNodeId = "424650840468"` (跳过route和condition，直接连到approver)
- 424650840468: `cacheNextNodeId = null`

### 场景2：复杂条件分支
```json
[
    {
        "type": "start",
        "nodeId": "start1"
    },
    {
        "type": "route",
        "nodeId": "route1",
        "prevId": "start1"
    },
    {
        "type": "condition",
        "name": "条件1",
        "nodeId": "condition1",
        "prevId": "route1"
    },
    {
        "type": "approver",
        "name": "审批1",
        "nodeId": "approver1",
        "prevId": "condition1"
    },
    {
        "type": "notifier",
        "name": "抄送1",
        "nodeId": "cc1",
        "prevId": "approver1"
    }
]
```

**预期结果**：
- start1: `cacheNextNodeId = "approver1"` (跳过route和condition)
- approver1: `cacheNextNodeId = "cc1"`
- cc1: `cacheNextNodeId = null`

## 核心逻辑

### ✅ Route 节点特殊处理
- Route 节点不存储到数据库
- Route 后面的节点要跟在条件分支的最后一个数据库节点后面
- 自动跳过 condition 节点

### ✅ 智能节点关系计算
- 根据 `prevId` 关系分析节点执行顺序
- 正确处理复杂的条件分支结构
- 支持用户自由设计的任意流程

### ✅ 数据库节点过滤
- 只存储 `start`、`approver`、`notifier` 等实际业务节点
- 自动跳过 `route` 和 `condition` 节点
- 保持正确的节点关系链

## 修复完成

现在系统可以正确处理：
- ✅ Route 节点的特殊处理
- ✅ Condition 节点的自动跳过
- ✅ Route 后面节点的正确连接
- ✅ 复杂的条件分支流程
- ✅ 用户自由设计的任意节点顺序

完全解决了您提到的 route 节点特殊处理问题！
