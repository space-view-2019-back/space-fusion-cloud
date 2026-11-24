# sat-ait-handle 项目分析与数据流向说明

> 模块定位：**AIT（卫星在轨测试）前端实时数据网关**
> 职责：把 MTP 测控系统通过 Redis Pub/Sub 推送过来的遥测帧 / 遥测包 / 遥测参数 / 指令回执，
> 经过解码、聚合、帧连续性校验后，通过 **Netty WebSocket** 实时推送给测试前端；
> 同时提供少量 HTTP 查询接口（参数包分组、卫星授权分组）。

---

## 一、项目定位速览

| 维度 | 说明 |
|---|---|
| 端口 | HTTP `8124`（context-path `/sat-ait-handle`）；WebSocket `8124 + 100 = 8224` |
| WS 路径 | `ws://host:8224/socket/ait-info` |
| 主库 | SQL Server `HT2GLOBAL`（数据源 key `ait_global`），存元数据 |
| 动态库 | 每种 `STYLE` 一个独立 SQL Server 业务库，启动时动态注册数据源 |
| 中间件 | Redis Pub/Sub（**只订阅，不发布**） |
| 注册发现 | 主动排除 Nacos 相关自动配置（`SatAitHandleApplication`） |
| 线程模型 | Netty NIO 事件循环 + 虚拟线程（`VirtualThreadExecutorSingleton`）+ 单条指令消费线程 |

---

## 二、思维导图

```mermaid
mindmap
  root((sat-ait-handle))
    启动引导
      SatAitHandleApplication
        排除 Nacos 自动配置
        开启定时任务
      ServiceUtil
        全局单例 instance
        启动 CommandQueueThread
        各类内存缓存 Map
      RunAtStart
        启动 Netty WebSocketServer
        创建 AitDynamicDataSourceCache
        加载 G_STYLE / G_SATELITE / G_BATH
        注册 Redis 订阅主题
        初始化遥测包与遥测参数缓存

    配置层 config
      BasicConfig
        全局异常处理
      RedisConfig
        RedisMessageListenerContainer
        MessageListenerAdapter 反射 receiveMessage
      RedisTelemetryTopicRegistrar
        遥测参数 / 遥测帧 / 遥测包
        指令发送 / 指令应答 / 指令判读
        帧中断预警
      MybatisPlusConfig
      CorsConfigure
      RedisMessageReceiver
        handleTmParam
        handleTmFrame
        handleTmPackage
        handleTmFrameJumpAlert
        指令类转投队列

    缓存层 cache
      AitDynamicDataSourceCache
        动态注册样式数据源
        execute / executeDB 数据域切换

    数据模型 model
      entity
        GStyle 样式
        GSatelite 卫星
        GBath 批次
        BParaClass 遥测包
        BParam 遥测参数
        BSysClass 系统分类
        BCodec 帧计数偏移
        BPkg
      dto
        TelemetryFrameData
        TelemetryPackageData
        AitWebSocketMessage
        AitWebSocketSubscribeDto
      vo
        redis 遥测帧/包/参数
        instruction 指令日志与判读
        websocket 推送包
        param 分组树
      enums
        AitWebSocketTypeEnum

    服务层 service
      IBCodecService 帧计数偏移初始化
      IBParaClassService 遥测包与参数缓存加载
      IBParamService
      IBSysClassService
      IBPkgService
      IGSateliteService
      IGBathService
      IGStyleService

    DAO 层 dao/mapper
      MyBatis-Plus Mapper
      XML 自定义 SQL

    线程层 thread
      CommandQueueThread
        并发队列削峰
        指令合并与状态推进
        推送 INSTRUCTION

    WebSocket 层
      WebSocketServer Netty 服务端
      WebSocketChannelInitializer 管线
      WebSocketFactory 服务注册单例
      WebSocketSession
        类型到客户端集合
        订阅交集匹配推送
      TextWebSocketFrameHandler
        订阅 / 心跳 / 切类型移除
        首帧补发

    工具层 util
      ServiceUtil 全局门面
      WebSocketFactory

    控制层 controller
      PkgController 参数包分组树
      SateliteController 样式批次卫星树

    外部依赖
      Redis Pub/Sub 上游 MTP
      各样式 SQL Server 业务库
      HT2GLOBAL 元数据库
      前端测试客户端
```

---

## 三、包结构一览

```
com.ht.cloud
├── cache/          AitDynamicDataSourceCache（动态数据源）
├── config/         Redis / MyBatis-Plus / CORS / 基础配置
├── constant/       AitCustomGlobalConstant
├── controller/     PkgController、SateliteController
├── dao/mapper/     MyBatis-Plus Mapper（8 个）
├── lifecycle/      RunAtStart（ApplicationRunner）
├── model/
│   ├── bo/         CommandInfo、WebSocketClientInfo
│   ├── dto/        redis（帧/包原始 DTO）、socket（WS 收发消息）
│   ├── entity/     G* 元数据 + B* 业务（样式/卫星/批次/包/参数/编解码）
│   ├── enums/      AitWebSocketTypeEnum
│   └── vo/         redis 转换 VO、instruction、websocket、param 分组树
├── service/        8 组 IService + impl
├── thread/         CommandQueueThread
├── util/           ServiceUtil、WebSocketFactory
└── websocket/      Netty 服务端与处理器
```

---

## 四、核心流程

### 4.1 启动引导（RunAtStart）

```
ApplicationRunner.run
  └─ loadStyleDb()
       ├─ ① 虚拟线程启动 WebSocketServer（port = server.port + 100）
       ├─ ② 创建 AitDynamicDataSourceCache，注入 ServiceUtil
       ├─ ③ 查询 G_STYLE 全部样式（主库）
       ├─ ④ 查询 G_SATELITE 卫星列表 → 订阅 Redis 全部遥测主题
       │     并填充 satCodeMap（GUID ⇄ SERIALNUM 双向映射）
       ├─ ⑤ 按 styleGuid / parentGuid 聚合，计算每个样式下的卫星序列号
       └─ ⑥ 逐个样式：
              register(style)  → 创建 SQLServer DataSource 动态注册
              initParamClass() → 查该库的 B_PARA_CLASS / B_PARAM 灌入内存缓存
                                同时补订阅 MTP:TM:TM_PACKAGE:{sat}:{pkg}:48/49
```

### 4.2 Redis 订阅主题清单

| 主题 | 含义 | 消息体 |
|---|---|---|
| `MTP:TM:TM_PARAM:{sat}:48` | 实时遥测参数 | `AitBatchParamVO` |
| `MTP:TM:TM_PARAM:{sat}:49` | 延时遥测参数 | `AitBatchParamVO` |
| `MTP:TM:TM_FRAME:{sat}` | 遥测帧 | `TelemetryFrameData` |
| `MTP:TM:TM_FRAME:{sat}:FRAME_JUMP_ALERT` | 帧中断预警（⚠ 见 8.1，分流失效） | — |
| `MTP:TM:TM_PACKAGE:{sat}:{pkg}:48` | 实时遥测包 | `TelemetryPackageData` |
| `MTP:TM:TM_PACKAGE:{sat}:{pkg}:49` | 延时遥测包 | `TelemetryPackageData` |
| `MTP:MTP_SEND_COMMAND:{sat}` | 指令下发 | `InstructionLogs` |
| `MTP:MTP_COMMAND_CACK:{sat}` | 指令应答 | `InstructionLogs` |
| `MTP:MTP_JUDGE_RESULT:{sat}:48/49/50` | 前判/后判/序列判读 | `InstructionJudgeLogs` |

> 主题中的 `{sat}` 是 `G_SATELITE.SATELITE_SERIALNUM`；遥测包主题的 `{pkg}` 是 `B_PARA_CLASS.CLASS_NAME`。

### 4.3 WebSocket 推送类型（AitWebSocketTypeEnum）

| type | 枚举 | 含义 |
|---|---|---|
| 0 | `HEART` | 心跳（仅回 "success"，不入订阅表） |
| 1 | `INSTRUCTION` | 指令状态推进 |
| 2 | `PACKAGE` | 实时遥测参数包 |
| 21 | `DELAY_PACKAGE` | 延时遥测参数包 |
| 3 | `FRAME` | 遥测帧 |
| 4 | `PACKAGE_DATA` | 实时遥测包 |
| 41 | `DELAY_PACKAGE_DATA` | 延时遥测包 |
| 5 | `CUSTOM_PARAM` | 单条自定义遥测参数 |
| 6 | `FRAME_JUMP_ALERT` | 帧中断预警 |

---

## 五、数据流向说明

### 5.1 全景图

```mermaid
flowchart LR
    subgraph UP["上游（测控/MTP）"]
        MTP["MTP 测控系统<br/>遥测帧 / 遥测包 / 遥测参数 / 指令"]
    end

    subgraph STORE["数据存储"]
        META[("HT2GLOBAL 元数据库<br/>G_STYLE G_SATELITE G_BATH B_CODEC")]
        BIZ[("各样式业务库<br/>B_SYS_CLASS B_PARA_CLASS B_PARAM")]
    end

    R[("Redis<br/>Pub/Sub")]

    subgraph AIT["sat-ait-handle"]
        SUB["RedisTelemetryTopicRegistrar<br/>订阅主题"]
        RECV["RedisMessageReceiver<br/>按前缀分流"]
        Q["CommandQueueThread<br/>ConcurrentLinkedQueue"]
        MEM[("ServiceUtil 内存缓存<br/>satCodeMap / satelliteFrameMap<br/>satelliteCommandMap / satellitePackageDataMap")]
        WS["WebSocketSession<br/>按类型+订阅交集推送"]
    end

    FE["AIT 测试前端<br/>ws://:8224/socket/ait-info"]

    MTP -->|PUBLISH| R
    R -->|SUBSCRIBE| SUB --> RECV
    META -->|启动时加载| AIT
    BIZ -->|按样式动态注册数据源| AIT
    RECV -->|遥测类| MEM
    RECV -->|指令类| Q -->|合并推进| MEM
    MEM --> WS --> FE
```

### 5.2 遥测参数流（PACKAGE / DELAY_PACKAGE / CUSTOM_PARAM）

```
Redis  MTP:TM:TM_PARAM:{satNum}:48|49
  → RedisMessageReceiver.receiveMessage（按 channel 前缀判断）
  → handleTmParam
      · 末尾两位判类型：48 → PACKAGE，49 → DELAY_PACKAGE
      · Jackson 反序列化为 AitBatchParamVO {starCode, batchData:[AitParamVO]}
      · 逐条转换为 PushParamDataVo，聚合进 PushPackageDataVo
           packageId = {starCode}_{paramCode 前 2 位}   // 包号
           paramId   = {starCode}_{包号}_{paramCode}      // 参数 ID
           satelliteTime = gatherTime 前 19 位
      · 推送 type=PACKAGE / DELAY_PACKAGE，target = packageId
  → WebSocketSession.sendMessage
      · 从 webSocketMap.get(type) 取出订阅该类型的客户端
      · 客户端 paramsSet 与 targetSet 有交集才发（交集为空则全员广播）
  → 前端
  → 若 type=PACKAGE：再对每条参数单独推 type=CUSTOM_PARAM，target = paramId
```

**关键点**：一次 Redis 消息会扇出 N+1 条 WebSocket 消息（1 条包级 + N 条参数级）。

### 5.3 遥测帧流（FRAME）

```
Redis  MTP:TM:TM_FRAME:{satNum}
  → handleTmFrame
      · TelemetryFrameData → AitFrameDataVO（hex 串按 2 位切成 String[]）
      · satCodeMap.get(starCode) → 卫星 GUID
      · satelliteFrameCodeMap.get(guid) → B_CODEC(TM_NUMPOS)
            ← 该编解码值在首次订阅 FRAME 时由 BCodecService.initFrameByteOffset() 懒加载
      · tmFrameData[codecValue] → HexUtil.hexToInt → 帧序号 frameIdx
      · valid(上一帧快照)
            subIdx = 当前帧序号 - 上帧序号
            subIdx != 1 且 非 (255→0 正常回绕) → frameIdxError = true
      · 把当前帧写回 satelliteFrameMap 作为下一次比对基准
      · 推送 type=FRAME，target = parentGuid（卫星 GUID）
```

### 5.4 遥测包流（PACKAGE_DATA / DELAY_PACKAGE_DATA）

```
Redis  MTP:TM:TM_PACKAGE:{satNum}:{pkgCode}:48|49
  → handleTmPackage
      · AitPackageDataVO，transData()
           tmPkgData → tmPkg[]（按 2 位切分）
           tmPkgHeadData → tmPkgHead（版本/类型/分段/序号/长度/报警次数）
      · pushCode = {starCode}_{tmPkgCode}
      · 写入 satellitePackageDataMap[pushCode_{type}]  （用于客户端新订阅时首帧补发）
      · 推送 type=PACKAGE_DATA(48) / DELAY_PACKAGE_DATA(49)，target = pushCode
```

### 5.5 指令流（INSTRUCTION）—— 本模块最复杂的链路

```
Redis  MTP:MTP_SEND_COMMAND:{sat}
        MTP:MTP_COMMAND_CACK:{sat}
        MTP:MTP_JUDGE_RESULT:{sat}:48|49|50
  → RedisMessageReceiver
      · 把 channel 归一化为 "MTP:{二级段}:" 前缀
      · 投递 CommandInfo(jsonData, channelPrefix) 到 ConcurrentLinkedQueue
  → CommandQueueThread（单线程消费，队列空则 wait/notify 削峰）
      ├─ SEND_COMMAND / COMMAND_CACK → handleSend → ServiceUtil.putCommand(InstructionLogs)
      └─ JUDGE_RESULT               → handleJudgeResult → ServiceUtil.putCommand(InstructionJudgeLogs)
  → ServiceUtil.putCommand 的状态机（satelliteCommandMap，key = starCode）：
      · 缓存无        → 直接放入
      · waterId 不同  → 视为新指令，整体替换
      · 缓存项 error  → 继承旧判读信息，替换
      · userName 为空 → copyAck（应答/结果类字段合并）
      · userName 非空 → copyBasic（指令基本信息类字段合并）
  → 判读：addLogs 按 judgeType(48前判/49后判/50序列) 放入 judgeLogs
  → InstructionLogs.pushMsg()
      → AitWebSocketMessage(INSTRUCTION, target=卫星GUID, content=List.of(本条))
      → WebSocketSession 广播
```

**设计意图**：同一条指令（waterId）的多个 Redis 消息（发送 / 应答 / 多路判读）被合并成**一条**指令状态对象，
每一步都即时推一次，前端展示为"指令进度条"式推进；新的指令到来会整体顶替旧的。

### 5.6 WebSocket 订阅与推送匹配

```
前端连接 ws://:8224/socket/ait-info
  → TextWebSocketFrameHandler.handlerAdded     创建 WebSocketClientInfo(clientId=channelId)
  → 收到 {params:"id1,id2,id3", type:X}
      · @NotBlank/@NonNull 校验，失败回错误文本
      · HEART → 直接回 "success"
      · 若之前订阅的是别的类型 → 从旧类型集合中移除
      · params 按逗号切分写入 paramsSet（替换式订阅）
      · 按类型做首帧补发：
            INSTRUCTION      → 从 satelliteCommandMap 取该星最近指令列表下发
            FRAME            → 懒加载 B_CODEC 的 TM_NUMPOS 偏移
            PACKAGE_DATA     → 从 satellitePackageDataMap 取该包最近数据下发
            DELAY_PACKAGE_*  → 同上
      · 加入 webSocketMap.get(type) 集合
  → 服务端推送：sendToClients(type, targetSet, content)
      · 跳过 channel 非 active
      · targetSet 为空 或 客户端 paramsSet ∩ targetSet ≠ ∅ → writeAndFlush
```

---

## 六、数据模型与数据库

### 6.1 主库 `ait_global`（SQL Server `HT2GLOBAL`）

| 表 | 实体 | 说明 |
|---|---|---|
| `G_STYLE` | `GStyle` | 样式定义 + 各样式业务库的连接信息（IP/端口/库名/账号/密码） |
| `G_SATELITE` | `GSatelite` | 卫星，`PARENT_GUID` 指向样式或批次；`SATELITE_SERIALNUM` 为 Redis 主题里的星号 |
| `G_BATH` | `GBath` | 批次，`STYLE_GUID` 指向样式 |
| `B_CODEC` | `BCodec` | 编解码字典；`CODEC_KEY='TM_NUMPOS'` 的 `CODEC_VALUE` 是帧序号所在字节下标 |
| `B_PKG` | `BPkg` | 包定义 |

### 6.2 动态业务库（每个 STYLE 一个 SQL Server 库）

| 表 | 实体 | 说明 |
|---|---|---|
| `B_SYS_CLASS` | `BSysClass` | 系统分类（参数树一级） |
| `B_PARA_CLASS` | `BParaClass` | 遥测包定义，`CLASS_NAME` 即 Redis 包主题里的 `pkgCode` |
| `B_PARAM` | `BParam` | 遥测参数定义，`PARA_CODE` 前 2 位即包号 |

### 6.3 内存缓存总表（ServiceUtil）

| 字段 | 类型 | Key → Value |
|---|---|---|
| `satCodeMap` | `HashMap<Long,Long>` | 卫星 GUID ⇄ 序列号（双向） |
| `satellitePackageMap` | `HashMap` | `{PARENT_GUID}_{dbName}` → `List<BParaClass>` |
| `packageParamMap` | `HashMap` | `{satSeq}_{包号}` → `List<BParam>` |
| `satelliteFrameCodeMap` | `ConcurrentHashMap` | 卫星 GUID → `BCodec`(TM_NUMPOS) |
| `satelliteFrameMap` | `ConcurrentHashMap` | 卫星 GUID → 上一帧 `AitFrameDataVO`（帧跳检测基准） |
| `satelliteCommandMap` | `ConcurrentHashMap` | starCode → 当前指令 `InstructionLogs` |
| `instructionLogsCache` | `ConcurrentHashMap` | starCode → 最近 20 条指令历史 |
| `satellitePackageDataMap` | `ConcurrentHashMap` | `{starCode}_{pkgCode}_{type}` → 最新遥测包 |
| `aitDynamicDataSourceCache` | — | 动态数据源句柄 |

---

## 七、HTTP 接口

| 方法 | 路径 | 说明 |
|---|---|---|
| POST | `/sat-ait-handle/pkg/paramGroup` | 按卫星 ID 列表返回「系统分类 → 遥测包 → 参数」三级分组树；`satelliteDTO.pkg=false` 时附带包内参数。跨样式时会**逐库切换数据源**读 `B_SYS_CLASS` |
| GET | `/sat-ait-handle/satelite/queryAuthedSatellite` | 返回「样式 → 批次 → 卫星」树，前端授权分组选择器用 |

---

## 八、代码阅读中发现的注意点 / 潜在问题

1. **`FRAME_JUMP_ALERT` 分支收不到消息**
   两个常量值确实相同（都是 `"MTP:TM:TM_FRAME:"`），但拼接出的主题名是有区分的：

   | 常量 | 拼接结果 |
   |---|---|
   | `TOPIC_MTP_TM_FRAME` | `MTP:TM:TM_FRAME:{satNum}` |
   | `TOPIC_MTP_TM_FRAME_JUMP_ALERT` | `MTP:TM:TM_FRAME:{satNum}:FRAME_JUMP_ALERT` |

   区分做在**后缀**上，但分流用的是 `startsWith` **前缀**匹配：
   `"...:FRAME_JUMP_ALERT".startsWith("MTP:TM:TM_FRAME:")` 恒为 `true`，
   所以 `RedisMessageReceiver` 的 `else if` 链会先命中 `handleTmFrame`，
   `handleTmFrameJumpAlert` 永远收不到消息，帧中断预警会被当普通遥测帧解析
   （其 `frameIdxError` 位会被一并忽略）。

   佐证：line 42 在 **JUDGE_RESULT** 分支上写了 `&& !channel.endsWith("FRAME_JUMP_ALERT")`，
   说明作者已意识到歧义，但补丁贴错了分支——`MTP:MTP_JUDGE_RESULT:{sat}:48` 永远不会以
   `FRAME_JUMP_ALERT` 结尾，真正需要它的 TM_FRAME 分支反而没有。

   修法二选一：
   - 把常量改成前缀之外的形式（如 `"FRAME_JUMP_ALERT"`），在拼接处显式拼接；
   - 或在 TM_FRAME 分支加同样的 `endsWith` 排除：<br>
     `startsWith(TOPIC_MTP_TM_FRAME) && !channel.endsWith("FRAME_JUMP_ALERT")`

   顺带说明：`handleTmFrameJumpAlert` 当前只打日志，即使分流修好也还不会推送
   `AitWebSocketTypeEnum.FRAME_JUMP_ALERT`。

2. **`TOPIC_MTP_COMMAND_CACK` 重复订阅**（`buildTopic` 中连续 add 两次），冗余但无害。

3. **`getInstructionLogs(Long starCode)` 与缓存 key 类型不符**
   `instructionLogsCache` 的 key 是 `String`（`log.getStarCode()`），方法却以 `Long` 查询，恒返回 null。

4. **`CommandQueueThread` 与 `ServiceUtil` 互相依赖**
   `ServiceUtil.init()` 里 `new CommandQueueThread()` 再由虚拟线程启动；消费线程又直接 `ServiceUtil.instance` 取单例。
   初始化顺序一旦变化会 NPE（目前靠 `@PostConstruct` 保证顺序）。

5. **帧数据越界风险**：`tmFrameData[codec.getCodecValue()]` 未做数组长度校验，
   上游若下发短帧会抛 `ArrayIndexOutOfBoundsException`（当前在 `receiveMessage` 的 try 之外，未被捕获）。

6. **`RedisConfig` 中的固定订阅**（`TOPIC_LIBRE_OFFICE_TRANS_HANDLE_RESULT + "123456"`）与本服务无关，属复制残留。

7. **`instructionLogsCache` 的 20 条滑动窗口由 `addInstructionLog` 维护，但代码中没有调用点**，
   `getInstructionLogs` 配套的 `handleInstruction` 又直接用了 `getCommand`（单条），历史列表能力实际未接通。

8. **`satCodeMap` / `satellitePackageMap` / `packageParamMap` 是普通 `HashMap`**，
   在 Redis 监听线程与 HTTP 线程之间共享读写，存在并发可见性风险。

9. **密码明文**：`application-*.yml` 与 `GStyle.sytleDbPass` 均为明文存储。

---

## 九、快速上手路径（建议阅读顺序）

1. `SatAitHandleApplication` — 入口，看排除了什么
2. `lifecycle/RunAtStart` — 一切从这里长出来
3. `cache/AitDynamicDataSourceCache` — 多库怎么接进来的
4. `config/RedisTelemetryTopicRegistrar` — 订阅了哪些流
5. `config/RedisMessageReceiver` — 分流总闸
6. `thread/CommandQueueThread` + `util/ServiceUtil.putCommand` — 指令状态机
7. `websocket/WebSocketSession` + `TextWebSocketFrameHandler` — 推送与订阅匹配
8. `model/vo/redis/*` + `model/vo/websocket/*` — 数据形态