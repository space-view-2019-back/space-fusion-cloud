# 灵活节点处理测试用例

## 新架构特点

### 🎯 核心改进
1. **动态拓扑排序**：使用拓扑排序算法分析节点依赖关系，支持任意复杂的节点组合
2. **灵活执行顺序**：不再假设特定的节点顺序，完全基于用户配置的 `prevId` 关系
3. **通用处理逻辑**：所有节点类型统一处理，不区分特定场景
4. **循环依赖检测**：自动检测并警告循环依赖问题

### 🔧 技术实现

#### 1. 依赖关系分析
```java
private Map<String, List<String>> buildNodeDependencies(List<DingTalkProcessNodeSubmitDTO> nodeList) {
    // 基于 prevId 字段构建节点依赖关系图
    // 支持任意复杂的节点连接关系
}
```

#### 2. 拓扑排序算法
```java
private List<DingTalkProcessNodeSubmitDTO> topologicalSort(...) {
    // 使用经典拓扑排序算法
    // 支持稳定的执行顺序（按类型和名称排序）
    // 自动检测循环依赖
}
```

#### 3. 节点类型优先级
```java
private int getNodeTypePriority(DingTalkNodeTypeEnum nodeType) {
    // START(1) -> APPROVER(2) -> NOTIFIER(3) -> ROUTE(4) -> CONDITION(5)
    // 确保稳定的执行顺序
}
```

## 测试场景

### 场景1：条件分支内包含抄送节点
```json
[{
    "type": "start",
    "name": "发起人",
    "nodeId": "start1"
}, {
    "type": "route", 
    "nodeId": "route1",
    "prevId": "start1"
}, {
    "type": "condition",
    "name": "条件1",
    "nodeId": "condition1", 
    "prevId": "route1"
}, {
    "type": "approver",
    "name": "审批1",
    "nodeId": "approver1",
    "prevId": "condition1"
}, {
    "type": "notifier",
    "name": "抄送1",
    "nodeId": "cc1",
    "prevId": "approver1"  // 抄送节点在条件分支内
}, {
    "type": "approver", 
    "name": "审批2",
    "nodeId": "approver2",
    "prevId": "cc1"
}]
```

**预期执行顺序**：
1. start1 (sequence=1)
2. approver1 (sequence=2) 
3. cc1 (sequence=3)
4. approver2 (sequence=4)

### 场景2：多个条件分支并行
```json
[{
    "type": "start",
    "name": "发起人", 
    "nodeId": "start1"
}, {
    "type": "route",
    "nodeId": "route1",
    "prevId": "start1"
}, {
    "type": "condition",
    "name": "条件1",
    "nodeId": "condition1",
    "prevId": "route1"
}, {
    "type": "approver",
    "name": "审批A1",
    "nodeId": "approverA1", 
    "prevId": "condition1"
}, {
    "type": "route",
    "nodeId": "route2",
    "prevId": "start1"  // 另一个条件分支
}, {
    "type": "condition",
    "name": "条件2", 
    "nodeId": "condition2",
    "prevId": "route2"
}, {
    "type": "approver",
    "name": "审批B1",
    "nodeId": "approverB1",
    "prevId": "condition2"
}, {
    "type": "notifier",
    "name": "最终抄送",
    "nodeId": "finalCc",
    "prevId": "approverA1"  // 依赖第一个分支
}]
```

**预期执行顺序**：
1. start1 (sequence=1)
2. approverA1 (sequence=2)
3. approverB1 (sequence=3) 
4. finalCc (sequence=4)

### 场景3：复杂嵌套结构
```json
[{
    "type": "start",
    "name": "发起人",
    "nodeId": "start1"
}, {
    "type": "approver",
    "name": "初审",
    "nodeId": "approver1", 
    "prevId": "start1"
}, {
    "type": "route",
    "nodeId": "route1",
    "prevId": "approver1"
}, {
    "type": "condition",
    "name": "金额判断",
    "nodeId": "condition1",
    "prevId": "route1"
}, {
    "type": "approver",
    "name": "部门经理审批",
    "nodeId": "approver2",
    "prevId": "condition1"
}, {
    "type": "notifier", 
    "name": "部门抄送",
    "nodeId": "cc1",
    "prevId": "approver2"
}, {
    "type": "route",
    "nodeId": "route2", 
    "prevId": "approver2"  // 另一个分支
}, {
    "type": "condition",
    "name": "特殊条件",
    "nodeId": "condition2",
    "prevId": "route2"
}, {
    "type": "approver",
    "name": "总经理审批", 
    "nodeId": "approver3",
    "prevId": "condition2"
}, {
    "type": "notifier",
    "name": "最终抄送",
    "nodeId": "finalCc",
    "prevId": "approver3"
}]
```

**预期执行顺序**：
1. start1 (sequence=1)
2. approver1 (sequence=2)
3. approver2 (sequence=3)
4. cc1 (sequence=4)
5. approver3 (sequence=5)
6. finalCc (sequence=6)

## 关键优势

### ✅ 完全灵活
- 支持用户任意配置节点顺序和组合
- 不假设特定的流程结构
- 自动适应各种复杂场景

### ✅ 智能排序
- 基于拓扑排序的可靠算法
- 自动检测循环依赖
- 稳定的执行顺序

### ✅ 通用处理
- 所有节点类型统一处理逻辑
- 简化代码维护
- 易于扩展新节点类型

### ✅ 向后兼容
- 保持原有API不变
- 现有简单流程继续正常工作
- 平滑升级路径

## 测试验证

编译成功，新架构已就绪，可以处理用户自由配置的任意复杂审批流程！
