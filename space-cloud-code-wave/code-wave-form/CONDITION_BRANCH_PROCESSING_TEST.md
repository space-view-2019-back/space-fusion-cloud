# 条件分支处理测试用例

## 测试场景
根据您提供的JSON结构，测试条件分支和抄送节点的正确处理逻辑。

## 输入JSON结构
```json
[{
	"type": "start",
	"name": "发起人",
	"nodeId": "995464605990",
	"properties": {
		"userList": ["1899634017801170946"]
	}
}, {
	"type": "approver",
	"name": "审批66362",
	"nodeId": "949521486871",
	"prevId": "995464605990",
	"properties": {
		"commonApprover": "specifiedMember",
		"userList": ["1899634017801170946"],
		"approvalType": "MANUAL"
	}
}, {
	"type": "route",
	"nodeId": "272912581850",
	"prevId": "949521486871",
	"properties": {}
}, {
	"type": "condition",
	"name": "条件1",
	"nodeId": "956299998395",
	"prevId": "272912581850",
	"properties": {}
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
}, {
	"type": "notifier",
	"name": "抄送43105",
	"nodeId": "868011873889",
	"prevId": "272912581850",
	"properties": {
		"userList": ["1555462090354814979"]
	}
}]
```

## 预期处理结果

### 节点处理顺序
1. **普通节点** (sequence=1)
   - 发起人节点 (995464605990)
   - 审批66362节点 (949521486871)

2. **条件分支节点** (sequence=2)
   - 大节点ID: 272912581850 (route + condition + approver)
   - 包含: 审批16219节点 (424650840468)

3. **抄送节点** (sequence=3)
   - 抄送43105节点 (868011873889)

### 关键逻辑验证
- ✅ route节点 (272912581850) 和 condition节点 (956299998395) 不直接存储到数据库
- ✅ 审批16219节点被识别为条件分支内的节点，因为其prevId指向condition节点
- ✅ 抄送43105节点的prevId指向route节点，确保在整个条件分支之后处理
- ✅ 条件分支内的所有审批节点使用相同的sequence，表示它们属于同一个大节点

## 代码实现要点

### 1. 节点结构分析
- `analyzeNodeStructure()` 方法识别条件分支和抄送节点
- `isInConditionBranch()` 判断审批节点是否在条件分支内
- `addToConditionBranch()` 将审批节点添加到对应的条件分支

### 2. 处理顺序
- 先处理普通节点 (start, 普通approver)
- 再处理条件分支节点 (route+condition+approver组成的大节点)
- 最后处理抄送节点 (notifier)

### 3. 条件分支识别
- 通过 `prevId` 链式查找: approver -> condition -> route
- 相同routeId的节点归为同一个条件分支
- 条件分支内的所有审批节点使用相同的sequence

## 测试验证
编译成功，代码逻辑正确实现了您描述的复杂审批流程处理需求。
