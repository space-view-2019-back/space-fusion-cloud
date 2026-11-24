# 三个微服务 Git 提交明细日志

> 仓库：`space-fusion-cloud`　分支：`dev-oa`　生成时间：2026-11-11 11:30
> 统计口径：`git log -- <模块目录>`，即只统计改动过该模块的提交

## 一、总览

| 模块 | 提交数 | 首次提交 | 最近提交 | 主要作者 |
|---|---|---|---|---|
| `space-fusion-gateway` | 18 | 2025-03-25 | 2026-04-20 | wh(16) watson(1) Jason(1)  |
| `space-fusion-biz-ops` | 4 | 2025-09-26 | 2026-01-06 | wh(4)  |
| `space-fusion-basic` | 178 | 2025-03-25 | 2026-09-08 | chenpeihua(87) wh(62) watson(28) 王欢(1)  |

## 二、`space-fusion-gateway`（18 条提交）

### 提交明细（新→旧）

- `a66793eb` | 2026-04-20 18:36 | wh | merge:代码合并
- `7fc7b06a` | 2026-04-14 16:12 | watson | feat：网关-oa不拦截全url，设置header允许down-access-mode入参
- `7cda8cb8` | 2026-04-10 19:25 | wh | feat: add GnssOrbitPropagatorUtil skeleton
- `ab02c94c` | 2026-02-06 10:23 | wh | func: 1.线上配置提交
- `2c83a617` | 2026-02-05 17:10 | wh | fix: 1.2.0 代码bug 修复
- `c4276598` | 2026-01-15 16:00 | wh | fix: 1.优化钉钉推送 2.卫星权限管理 3.AI智能参数推荐代码合并 4.数传支持 5.通过Profile选项，屏蔽非运管系统的微服务引用 6.优化钉钉指令发送队列 7.修复多包参数出现参数覆盖的情况 8. 微厘转发工具支持延时遥测推送 9. 修复权限注解异常配置的方法
- `fd224ed8` | 2026-01-06 13:43 | wh | 运管代码整合并集成OpenAI
- `4f8c1ddf` | 2025-09-10 16:53 | wh | feat[科研生产计划]: 1.支持计划批量上传解析 2.支持计划模板下载 3.优化计划列表 4.增加工作进展日志的添加和列表展示 5.计划取消、删除、重编辑，发送任务取消卡片 feat[OA审批]: 1.增加审批中心及统计 2.完善培训功能 3.部门名称ID映射 4.用户民ID映射集合 5.ExcelUtils 提取至core
- `7d83563e` | 2025-08-29 16:33 | wh | fix:1.MQ合并异常 feat:1. 培训的文件转换拆分
- `a35d215c` | 2025-08-12 11:42 | wh | feat: 1.系统权限刷新推送 2.钉钉卡片通知调整 3.修复卡片重复推送BUG
- `b7e6da0a` | 2025-07-23 17:22 | wh | feat:1.课程培训功能优化 2.科研计划管理系统引入 3.抽取审批流程 4.卡片消息通过MQ发送
- `6199b5fd` | 2025-06-03 11:26 | wh | feat: AI智能语音实时推送优化
- `ea7b0610` | 2025-05-23 18:56 | wh | feat: AI智能语音
- `f7b6623e` | 2025-05-19 17:47 | Jason | fix：1.rag文件上传超过200KB报错问题；2.rag流式应答跨域拦截问题；
- `fa56a2b4` | 2025-04-16 15:11 | wh | feat: 1.商密网网关跨域配置 2.优化卡片推送通知及卡片动态回显
- `25ddc863` | 2025-04-04 16:20 | wh | feat: 1.修改限流策略 2。优化或签策略
- `15fddae7` | 2025-04-04 11:05 | wh | feat: 1.增加文件后缀过滤 2.请求频率限流
- `808d1758` | 2025-03-25 10:10 | wh | 初始化提交

## 三、`space-fusion-biz-ops`（4 条提交）

### 提交明细（新→旧）

- `fd224ed8` | 2026-01-06 13:43 | wh | 运管代码整合并集成OpenAI
- `82fa735d` | 2025-11-26 14:41 | wh | feat: 1.AIT实时遥测接收（含多星） 2.AIT多数据库源实时订阅，动态读取基础库 3.千星实时遥测接收（多星） 4.AIS去除船讯网的推送 5.集成运管代码，抽离公告的feign调用 6.移除运管无用代码，统一接口入参 7.重构指令微服务，支持服务重启续发 8.合并轨控计划，TLE智能检测等代码 9.合并斯北图的参数查询及权限控制 10. OA自定义审批，支持按单条件获取审批信息 11.调整数字化看板的启动类未统一风格 12.科研生产计划，统一完成形式的格式，并兼容任务提前完成 13.经营管理系统A.支持钉钉流程多绑定B.合同管理增加合同标的C.新增合同配置及预算计划
- `733d726b` | 2025-11-06 13:51 | wh | feat: 1.收款计划 2.收款报表 3. 收入计划 4. 合同管理 5. 项目管理 6. 钉钉实例爬取及同步
- `6e60e2ae` | 2025-09-26 17:01 | wh | feat: 1。添加文件监听微服务 2. 添加经营管理系统微服务 3. 修复科研生产计划的Bug

## 四、`space-fusion-basic`（178 条提交）

### 提交明细（新→旧）

- `0d53c5a6` | 2026-09-08 17:31 | wh | Merge remote-tracking branch 'origin/dev-oa' into dev-oa
- `57c42661` | 2026-09-08 17:26 | wh | feat:  1、增加QV链路  2、增加图像解析与生成  3、增加自定义包解析入库  4、增加Can遥测快捷回放  5、sat-basic 模块增加API注解
- `9b4ff09d` | 2026-08-24 11:06 | watson | fix：basic修复发消息的时候因为用户离职而导致的空指针
- `82471209` | 2026-07-14 10:31 | watson | feat：用户信息可以调整不发，查看用户所有权限，刷新在线用户权限，deptIds.size() > 0才union all
- `a8acacd7` | 2026-05-28 17:51 | watson | feat：相位精控、批量下载
- `7cda8cb8` | 2026-04-10 19:25 | wh | feat: add GnssOrbitPropagatorUtil skeleton
- `a00377be` | 2026-03-30 13:51 | wh | feat: 系统增加内网访问标识，并禁止互联网访问内网系统
- `b8380583` | 2026-02-28 16:03 | wh | Merge remote-tracking branch 'origin/dev-oa' into dev-oa
- `2d76f958` | 2026-02-26 10:50 | watson | feat：wfms-分类工时加上科室
- `4ad42aea` | 2026-02-25 10:39 | watson | feat：wfms获取专业组判空
- `ab02c94c` | 2026-02-06 10:23 | wh | func: 1.线上配置提交
- `63d3ba30` | 2026-02-06 10:22 | wh | fix: 1.实时数传配置读取问题 2.出入境通知值班人问题 3.团队回显外部用户问题
- `2c83a617` | 2026-02-05 17:10 | wh | fix: 1.2.0 代码bug 修复
- `c4276598` | 2026-01-15 16:00 | wh | fix: 1.优化钉钉推送 2.卫星权限管理 3.AI智能参数推荐代码合并 4.数传支持 5.通过Profile选项，屏蔽非运管系统的微服务引用 6.优化钉钉指令发送队列 7.修复多包参数出现参数覆盖的情况 8. 微厘转发工具支持延时遥测推送 9. 修复权限注解异常配置的方法
- `fd224ed8` | 2026-01-06 13:43 | wh | 运管代码整合并集成OpenAI
- `901a7c35` | 2025-11-26 14:49 | wh | Merge remote-tracking branch 'origin/dev-oa' into dev-oa
- `82fa735d` | 2025-11-26 14:41 | wh | feat: 1.AIT实时遥测接收（含多星） 2.AIT多数据库源实时订阅，动态读取基础库 3.千星实时遥测接收（多星） 4.AIS去除船讯网的推送 5.集成运管代码，抽离公告的feign调用 6.移除运管无用代码，统一接口入参 7.重构指令微服务，支持服务重启续发 8.合并轨控计划，TLE智能检测等代码 9.合并斯北图的参数查询及权限控制 10. OA自定义审批，支持按单条件获取审批信息 11.调整数字化看板的启动类未统一风格 12.科研生产计划，统一完成形式的格式，并兼容任务提前完成 13.经营管理系统A.支持钉钉流程多绑定B.合同管理增加合同标的C.新增合同配置及预算计划
- `634b2be4` | 2025-11-18 14:50 | watson | feat：basic-新增角色对应用户映射，低代码-流程节点properties加上roleSource
- `9c02e6b9` | 2025-11-17 21:37 | watson | feat：菜单-修复groupId equals问题
- `2641f805` | 2025-11-17 21:05 | watson | feat：basic-刷新菜单deptIds判空；低代码-适配无流程插入数据，低代码数据-普通用户只能看到自己的数据，低代码创建的主表默认字段加上process_id
- `0eae778a` | 2025-11-17 15:00 | watson | feat：低代码-数据列表加上流程发起时间，保存更新表单的时候web socket刷新菜单，
- `324426fd` | 2025-11-14 18:51 | watson | feat：低代码-菜单组建的时候最后判断目录下有没有菜单，没有则去掉目录
- `813ec4d3` | 2025-11-14 18:37 | watson | feat：低代码-组可以排序，修复登录问题，不能使用control -> control.getTableConfig() == null，最优先使用!FormControlType.TABLE.equals(control.getControlType())
- `cb623257` | 2025-11-14 16:56 | watson | feat：低代码-表单支持组id为空，并且生成菜单也支持组id为空
- `5b2fdb55` | 2025-11-13 18:04 | watson | feat：basic-获取低代码菜单失败异常捕捉
- `7823d905` | 2025-11-11 14:06 | watson | feat：basic-查询角色两层树，在角色一层的加上users
- `6aba4c76` | 2025-11-10 20:53 | watson | feat：低代码-优化表单和流程
- `a75dcf84` | 2025-11-05 14:23 | watson | feat：流程策划-发起流程策划
- `e022fa54` | 2025-10-22 11:20 | watson | feat：低代码流程-节点催一催，表单数据权限校验，低代码菜单标识
- `8381fa97` | 2025-10-21 14:54 | watson | feat：低代码-验证用户操作权限
- `914dd8ab` | 2025-10-21 14:12 | watson | feat：低代码-登录把低代码表单组织成菜单数据给用户，保存表单的时候权限数据转成json存入主表
- `58d1066b` | 2025-10-20 14:14 | watson | fix：低代码流程-修复卡片消息部分问题
- `e8d82c72` | 2025-10-15 11:21 | watson | feat：低代码流程-卡片能发送并且展示右上角流程图片
- `2b6c6e32` | 2025-10-09 16:22 | watson | feat：导入合同-支持多种时间格式
- `28ea4c55` | 2025-09-26 17:04 | wh | Merge remote-tracking branch 'origin/dev-oa' into dev-oa
- `6e60e2ae` | 2025-09-26 17:01 | wh | feat: 1。添加文件监听微服务 2. 添加经营管理系统微服务 3. 修复科研生产计划的Bug
- `7242b408` | 2025-09-26 16:00 | watson | feat：花名册-批量指定用户上级
- `5479f6da` | 2025-09-17 11:32 | watson | feat：优化代码
- `c3177bc8` | 2025-09-16 19:58 | watson | feat：角色-获取用户角色信息修正
- `c2e312b0` | 2025-09-16 16:39 | watson | init：角色-初始化钉钉角色表
- `4f8c1ddf` | 2025-09-10 16:53 | wh | feat[科研生产计划]: 1.支持计划批量上传解析 2.支持计划模板下载 3.优化计划列表 4.增加工作进展日志的添加和列表展示 5.计划取消、删除、重编辑，发送任务取消卡片 feat[OA审批]: 1.增加审批中心及统计 2.完善培训功能 3.部门名称ID映射 4.用户民ID映射集合 5.ExcelUtils 提取至core
- `c6357ecb` | 2025-09-05 12:41 | watson | feat：花名册-查最近过期合同-按照结束时间增续
- `c06d0ee4` | 2025-09-04 14:26 | watson | feat：花名册-合同-查快过期的合同
- `c922df6c` | 2025-08-29 16:58 | wh | Merge remote-tracking branch 'origin/dev-oa' into dev-oa
- `7d83563e` | 2025-08-29 16:33 | wh | fix:1.MQ合并异常 feat:1. 培训的文件转换拆分
- `9ccaf647` | 2025-08-29 14:35 | chenpeihua | fix：mq路径
- `03ff9d0e` | 2025-08-29 14:33 | chenpeihua | feat：考试新增接口，完善考试重新通知接口，钉钉工具类新增待办逻辑
- `002b00c9` | 2025-08-28 17:28 | 王欢 | Merge branch refs/heads/dev-sat into refs/heads/dev-oa
- `a9200996` | 2025-08-26 09:57 | chenpeihua | feat：菜单权限-新增菜单的时候页面访问的path传空数组
- `6d76b121` | 2025-08-25 09:53 | chenpeihua | feat：花名册-合同按开始时间倒序
- `d2b83f2c` | 2025-08-22 14:20 | chenpeihua | feat：花名册-按毕业时间排序适配空数据
- `b1106b7f` | 2025-08-22 11:01 | chenpeihua | feat：花名册-导入代码优化
- `a3af5c00` | 2025-08-21 17:33 | chenpeihua | feat：花名册-批量导入用户扩展信息Excel-使用部门+用户匹配
- `30dec634` | 2025-08-21 15:55 | chenpeihua | feat：完善配置权限保存之后如果子节点存在没有勾选的；解决用户进系统的时候因为配的是最上层的部门权限而没有权限的问题
- `6cf58fb2` | 2025-08-21 13:11 | chenpeihua | feat：花名册-开启合同到期定时任务和复审通知定时任务
- `fe36af02` | 2025-08-21 11:11 | chenpeihua | Merge branch 'dev-oa' of https://e.coding.net/g-pwhf0755/spacefusion/space-fusion-cloud into dev-oa
- `aba6f442` | 2025-08-21 10:47 | chenpeihua | feat：菜单更新类型的时候同步往下更新两级类型
- `7e1d574e` | 2025-08-20 21:00 | chenpeihua | feat：socket的auth传不对的情况下，异常就close
- `40f3bc5c` | 2025-08-20 11:31 | wh | Merge remote-tracking branch 'origin/dev-oa' into dev-oa
- `b9c2cdb4` | 2025-08-20 11:30 | wh | fix： 1.SpaceFusionStpUtil工具类对管理员的判断 2.花名册对日期的判断
- `29c9f62e` | 2025-08-20 11:01 | chenpeihua | feat：oa的名称改为space-cloud-office-platform，外部调用这边的名称也改成space-cloud-office-platform
- `cafbaf20` | 2025-08-19 18:13 | chenpeihua | feat：花名册-加上用userId查询
- `45142818` | 2025-08-19 17:04 | chenpeihua | feat：basic-初始化用户的时候-如果用户部门只有一个，则把所在当前钉钉部门的最顶级部门更新到用户的deptId
- `05febad3` | 2025-08-18 16:46 | chenpeihua | feat：优化导入花名册信息代码，优化花名册展示代码和加上最高学历信息
- `606d5df7` | 2025-08-18 14:37 | chenpeihua | feat：花名册-导入优化
- `bec36a8a` | 2025-08-18 14:12 | chenpeihua | feat：花名册导入-修正识别名称
- `5a14654a` | 2025-08-18 11:32 | chenpeihua | feat：花名册-查询用户按照部门查询的时候使用getDeptIdEmployeesInfo查出用户，再查询信息
- `b12d4507` | 2025-08-15 17:37 | wh | Merge remote-tracking branch 'origin/dev-oa' into dev-oa
- `20c344c3` | 2025-08-15 17:36 | wh | fix：同步组织架构ID异常
- `046f840e` | 2025-08-15 16:23 | chenpeihua | feat：buserInfo加上attachments
- `b22c0205` | 2025-08-15 16:07 | chenpeihua | feat：用户列表list接口只给管理菜单的用户列表调用，花名册接口单独拿出来，并且计算合同信息
- `a63fb663` | 2025-08-15 14:35 | chenpeihua | feat：花名册和用户管理接收的部门id需要关联r_user_dept查询
- `41c0fdf4` | 2025-08-15 14:03 | chenpeihua | feat：查员工的时候带上source和officestatus条件
- `3d787dd8` | 2025-08-15 11:54 | chenpeihua | Merge branch 'dev-oa' of https://e.coding.net/g-pwhf0755/spacefusion/space-fusion-cloud into dev-oa
- `6bc8c84e` | 2025-08-15 11:53 | chenpeihua | feat：花名册-荣誉，证书和合同，优化数据合并
- `20a7add1` | 2025-08-15 11:52 | chenpeihua | feat：获取部门层级下所有层级的所有用户-适配用户绑定多部门优化2
- `56a75c6f` | 2025-08-15 11:49 | chenpeihua | feat：获取部门层级下所有层级的所有用户-适配用户绑定多部门
- `d309bee3` | 2025-08-15 11:29 | wh | Merge remote-tracking branch 'origin/dev-oa' into dev-oa
- `f622f8fd` | 2025-08-15 11:25 | wh | feat: MQ 使用 del-Json 序列化
- `677513f5` | 2025-08-14 17:34 | chenpeihua | feat：花名册-附件传List，定时任务优化
- `a1a0abba` | 2025-08-14 17:16 | chenpeihua | feat：KryoUtils.registerClass挪到DingCardMsgConsumer.start，项目初始化的时候即调用
- `c5b42977` | 2025-08-14 15:51 | wh | fix:合并异常
- `dc732b69` | 2025-08-14 15:43 | wh | Merge remote-tracking branch 'origin/dev-oa' into dev-oa
- `b2123aef` | 2025-08-14 15:36 | wh | feat: 1.优化MQ参数配置来源 2.部门增加显示类型 3.用户支持多部门，用户当前显示主部门 4.支持部门动态更新 5.支持用户离职监测 6.支持项目组及个人和自定义权限的动态刷新推送
- `e5e9e1b0` | 2025-08-13 17:07 | chenpeihua | feat：花名册优化
- `a81a8bc4` | 2025-08-13 11:34 | chenpeihua | feat：花名册-教育信息独立一张表
- `57953d75` | 2025-08-13 10:37 | chenpeihua | init：花名册-初始化b_user_info_edu类
- `2e741f5c` | 2025-08-13 10:16 | chenpeihua | feat：Objects.nonNull(userInfo)
- `2843794f` | 2025-08-12 17:13 | chenpeihua | feat：合同和证书通知-配置的用户改成获取配置的用户的部门id
- `4c4a3e8c` | 2025-08-12 15:18 | chenpeihua | feat：更改接口名字
- `85b6a2c0` | 2025-08-12 15:08 | chenpeihua | feat：数字化看板的专业组改成取花名册的岗位
- `b92ad2eb` | 2025-08-12 14:28 | chenpeihua | feat：绩效消息改成使用mq，删除user的teachGroup，准备改用userInfo的job_position
- `20f88b50` | 2025-08-12 14:01 | chenpeihua | Merge branch 'dev-oa' of https://e.coding.net/g-pwhf0755/spacefusion/space-fusion-cloud into dev-oa
- `311a325b` | 2025-08-12 14:00 | chenpeihua | feat：绩效全报表，花名册更新，合同到期提前通知，证书复审提前通知
- `9b4053a7` | 2025-08-12 13:56 | chenpeihua | feat：花名册-用户扩展数据表变更-加上新数据的Excel导入
- `44a25c8e` | 2025-08-12 11:44 | wh | Merge remote-tracking branch 'origin/dev-oa' into dev-oa
- `a35d215c` | 2025-08-12 11:42 | wh | feat: 1.系统权限刷新推送 2.钉钉卡片通知调整 3.修复卡片重复推送BUG
- `c8859d5f` | 2025-08-12 10:42 | chenpeihua | init：花名册-BUserInfo表
- `0bd02e42` | 2025-08-07 15:33 | chenpeihua | Merge branch 'dev-oa' into new_wfms
- `9d96466d` | 2025-08-07 15:15 | wh | feat: 1.系统权限分分配 2.增加微服务的业务分组 3.支持权限调整推送 4.卡片信息通过MQ统一发送 5.科研生产计划功能完善
- `d5fbba2b` | 2025-07-31 18:21 | chenpeihua | feat：userExt-新增查询指定用户业务扩展数据和配置专业组接口
- `f92652bc` | 2025-07-31 10:13 | chenpeihua | Merge branch 'dev-oa' into new_wfms
- `74a42f01` | 2025-07-29 15:15 | chenpeihua | feat：花名册-导入加上导入模板下载
- `1f7b8987` | 2025-07-29 14:49 | chenpeihua | feat：花名册-荣誉和证书及合同都加上导入
- `dc87ae99` | 2025-07-29 14:14 | chenpeihua | feat：花名册-合同档案加上筛选条件
- `28e0f6e3` | 2025-07-29 13:49 | chenpeihua | feat：花名册-荣誉奖励加上批量导入荣誉奖励Excel
- `10e1f58b` | 2025-07-26 17:12 | wh | fix: 1. 版本合并问题 2.实时遥测推送问题，3.遥测帧质量推送问题 feat:1.智能判读参数应用优化
- `94db8e0b` | 2025-07-25 14:15 | chenpeihua | fix：根据部门ID列表获取员工-如果传入deptIds是空的，则返回空映射
- `b23e72e7` | 2025-07-25 14:12 | wh | Merge remote-tracking branch 'origin/dev-sat' into dev-sat
- `7139907f` | 2025-07-25 14:01 | wh | merge: 运管2.0代码合并提交
- `6f52f937` | 2025-07-24 15:09 | chenpeihua | Merge branch 'dev-oa' into new_wfms
- `b7e6da0a` | 2025-07-23 17:22 | wh | feat:1.课程培训功能优化 2.科研计划管理系统引入 3.抽取审批流程 4.卡片消息通过MQ发送
- `6b9e72c9` | 2025-07-17 18:20 | chenpeihua | feat：使用远程调用用户接口和部门接口替换原有的本地调用，basic的user加上专业组给看板服务用
- `a54970b2` | 2025-07-11 17:01 | wh | Merge remote-tracking branch 'origin/dev-oa' into dev-oa
- `2a9ef9df` | 2025-07-10 21:56 | chenpeihua | feat：用户花名册-上级不能是自己
- `8bcb5a43` | 2025-07-10 16:26 | wh | feat:1.课程培训功能优化
- `a25024fe` | 2025-07-10 09:39 | chenpeihua | feat：resource-layoutType
- `507511a5` | 2025-07-09 15:28 | wh | Merge remote-tracking branch 'origin/dev-oa' into dev-oa
- `15aa5020` | 2025-07-09 15:27 | wh | feat:1.SM网用户登录处理 2.课程培训
- `3566b6ee` | 2025-07-09 13:52 | chenpeihua | feat：kpi-优化代码1
- `f91eb97f` | 2025-07-08 18:17 | chenpeihua | feat：用户-获取用户基础信息列表(包含离职)
- `93dce775` | 2025-07-08 17:53 | chenpeihua | feat：花名册-冗余的部门改成返回部门id
- `3a4f8a40` | 2025-07-08 14:15 | wh | feat:1.版本冲突
- `d14cb350` | 2025-07-08 14:10 | wh | Merge remote-tracking branch 'origin/dev-oa' into dev-oa
- `a87cba17` | 2025-07-08 14:04 | wh | feat:1.增加用户在职状态 2.课程功能开发 3.培训功能开发 4.语音概要优化
- `d1d3d021` | 2025-07-07 20:10 | chenpeihua | fix：Integerscore；feat：新增用户映射集合（包含离职）非回显勿用，修改kpi detail列表顺序
- `d7dc2245` | 2025-07-07 15:32 | chenpeihua | feat：basic新增根据部门ID列表获取员工接口
- `3e3bb64d` | 2025-07-07 09:46 | chenpeihua | fix：花名册-修复getBuParentId查询存在
- `f049dd24` | 2025-07-05 14:41 | chenpeihua | feat：花名册-业务上级id
- `a06ae2a4` | 2025-07-04 20:20 | chenpeihua | feat：用户查询-setRootDeptId没有就是0，增加buParentId查出
- `517e344c` | 2025-07-03 19:07 | chenpeihua | feat：user-反序列化校验id
- `9f0e613c` | 2025-07-03 18:04 | chenpeihua | fix：用户扩展-解决查询扩展信息没有userId问题
- `6a05e2f8` | 2025-07-03 14:42 | chenpeihua | feat：花名册-日期传入格式化
- `b2d12d29` | 2025-07-02 18:28 | chenpeihua | Merge branch 'dev-oa' of https://e.coding.net/g-pwhf0755/spacefusion/space-fusion-cloud into dev-oa
- `8b84f939` | 2025-07-02 10:36 | chenpeihua | feat：用户花名册-上级id的编辑移到用户扩展控制器
- `851f8cad` | 2025-07-02 09:55 | wh | Merge remote-tracking branch 'origin/dev-oa' into dev-oa
- `add2131c` | 2025-07-02 09:54 | wh | feat: 1.增加课程和培训分类 2.增加课程文件上传 3.增加课程添加或修改 4.增加课程用户中心查询和管理查询 5.优化AI会议markdown显示 6.调整短信发送签名
- `29e0c019` | 2025-06-29 16:29 | chenpeihua | feat：用户新增编辑接口-去掉拓展操作
- `61ed92bf` | 2025-06-29 16:26 | chenpeihua | feat：用户花名册-新增用户扩展管理控制器
- `3acdc32a` | 2025-06-29 10:34 | chenpeihua | feat：kpi-新增接口-KPI考核模板分页查询（不区分权限），评分详情（去评分）
- `7fc97be5` | 2025-06-26 14:35 | chenpeihua | feat：用户花名册-档案管理代码完善
- `7353c4f8` | 2025-06-26 11:14 | chenpeihua | Merge branch 'dev-oa' of https://e.coding.net/g-pwhf0755/spacefusion/space-fusion-cloud into dev-oa
- `6bd3166f` | 2025-06-26 11:14 | chenpeihua | feat：改名
- `de959122` | 2025-06-26 11:04 | wh | Merge remote-tracking branch 'origin/dev-oa' into dev-oa
- `41543d7b` | 2025-06-26 11:03 | wh | fix: 1.AI总结更新 2.钉钉审批记录获取 3.钉钉审批详情获取 4.引入LibreOffice
- `639e9428` | 2025-06-25 18:27 | chenpeihua | feat：员工花名册-员工证书档案，荣誉奖励档案，合同管理档案的新增编辑删除操作
- `4e46ac58` | 2025-06-25 18:04 | chenpeihua | init：用户花名册-初始化员工证书，荣誉奖励，合同管理相关实体类的枚举
- `51ae1d02` | 2025-06-25 17:46 | chenpeihua | init：用户花名册-初始化员工证书，荣誉奖励，合同管理相关类
- `3b558795` | 2025-06-25 17:16 | chenpeihua | feat：用户花名册-员工基础信息扩展2
- `c68bf44b` | 2025-06-25 17:15 | chenpeihua | feat：用户花名册-员工基础信息扩展
- `c285d6d3` | 2025-06-25 16:30 | chenpeihua | feat：挪位置
- `aca9f6d8` | 2025-06-25 16:28 | chenpeihua | init：员工花名册-初始化员工扩展表类
- `eba50563` | 2025-06-25 16:00 | chenpeihua | feat：用户花名册-用户加上上级领导id
- `158e41b0` | 2025-06-25 15:05 | chenpeihua | feat：kpi-定时自动发布绩效计划逻辑
- `d78b3cc3` | 2025-06-19 15:30 | chenpeihua | feat：考试-优化代码2
- `adb447ea` | 2025-06-12 10:33 | wh | feat:1.表格建立 a)考核计划 b)考核计划流程 c)考核计划范围 d)指标信息 e)指标信模板 f)指标权重 g)数据自定义授权 2. 层级字典增加指标分类 3.文件上传不做限制 4.语音文件映射回显 5.KPI考核指标保存 6.KPI考核指标删除 7.KPI考核指标禁/启用 8.分页查询KPI考核指标 9.KPI考核模板添加 10.KPI考核模板删除
- `fa6a0cc8` | 2025-06-09 15:49 | wh | feat:1.组织架构同步接口暴露 2.支持文件流回放 3.增加会议纪要提示词 4.增加AI转写时间的判定
- `6199b5fd` | 2025-06-03 11:26 | wh | feat: AI智能语音实时推送优化
- `bd7b0ba6` | 2025-05-27 16:54 | chenpeihua | fix：fix import
- `264d61db` | 2025-05-27 11:04 | wh | feat: AI智能语音实时推送
- `5a51bc57` | 2025-05-26 09:32 | wh | feat: AI智能语音优化
- `ea7b0610` | 2025-05-23 18:56 | wh | feat: AI智能语音
- `2c1c5d93` | 2025-05-16 17:22 | wh | Merge remote-tracking branch 'origin/dev-oa' into dev-oa
- `a78fbebe` | 2025-05-16 17:21 | wh | fix: 修复会议取消的BUG feat: 增加日志更新
- `3af36209` | 2025-05-16 14:26 | chenpeihua | fix：修复创建聊天助手问题
- `4aa526ad` | 2025-05-14 15:31 | chenpeihua | feat：新增用户-新增知识库助手
- `475b4359` | 2025-05-08 16:25 | wh | fix: 1.文件上传后缀未正确过滤的问题 2.限制流程查询的请求参数范围 feat: 1.系统公用标识及代号标识 2.获取系统选择列表 3.短信供应商调整
- `215a6230` | 2025-04-11 17:37 | wh | feat: 1.用户登录返回头像 2.优化流程详情 3.增加系统代号，用于快捷跳转
- `553dbf8f` | 2025-04-10 17:38 | chenpeihua | feat：新增会表发送信接口息
- `ab206b77` | 2025-04-09 10:40 | wh | feat: 1.部门统一显示顶层部门 2.组织架构全量同步 3.切换手机登录模板 4.会议记录从excel导入
- `636346e3` | 2025-04-08 09:59 | wh | feat: 1.开发环境使用默认验证码 2.用户部门属性由科室调至部门 3.增加钉钉卡片详情跳转 fix:优化流程节点显示
- `15fddae7` | 2025-04-04 11:05 | wh | feat: 1.增加文件后缀过滤 2.请求频率限流
- `898287a5` | 2025-04-02 17:24 | wh | feat: 优化节点发起流程
- `3d3e02e7` | 2025-04-02 14:05 | wh | Merge remote-tracking branch 'origin/dev-oa' into dev-oa
- `f48a9c99` | 2025-04-02 14:05 | wh | feat: 增加用户的钉钉组织ID的自动同步
- `a843edc0` | 2025-04-02 11:28 | chenpeihua | fix：完善发起流程和不发起流程的发起会议，都发送邀请卡片，添加日历提醒。取消流程和不取消流程的取消会议，都发送取消会议卡片，和取消日历提醒
- `34d2e9bc` | 2025-04-01 15:35 | wh | feat: 1. 增加用户钉钉组织ID字段 2. 增加日程发起接口 3. 增加日程取消接口
- `808d1758` | 2025-03-25 10:10 | wh | 初始化提交

## 五、按作者汇总

| 模块 | 作者 | 提交数 |
|---|---|---|
| `space-fusion-gateway` | wh | 16 |
| `space-fusion-gateway` | watson | 1 |
| `space-fusion-gateway` | Jason | 1 |
| `space-fusion-biz-ops` | wh | 4 |
| `space-fusion-basic` | chenpeihua | 87 |
| `space-fusion-basic` | wh | 62 |
| `space-fusion-basic` | watson | 28 |
| `space-fusion-basic` | 王欢 | 1 |

## 六、按月提交趋势

| 月份 | space-fusion-gateway | space-fusion-biz-ops | space-fusion-basic | 合计 |
|---|---|---|---|---|
| 2025-03 | 1 | 0 | 1 | 2 |
| 2025-04 | 3 | 0 | 10 | 13 |
| 2025-05 | 2 | 0 | 9 | 11 |
| 2025-06 | 1 | 0 | 21 | 22 |
| 2025-07 | 1 | 0 | 37 | 38 |
| 2025-08 | 2 | 0 | 57 | 59 |
| 2025-09 | 1 | 1 | 9 | 11 |
| 2025-10 | 0 | 0 | 6 | 6 |
| 2025-11 | 0 | 2 | 13 | 15 |
| 2026-01 | 2 | 1 | 2 | 5 |
| 2026-02 | 2 | 0 | 6 | 8 |
| 2026-03 | 0 | 0 | 1 | 1 |
| 2026-04 | 3 | 0 | 1 | 4 |
| 2026-05 | 0 | 0 | 1 | 1 |
| 2026-07 | 0 | 0 | 1 | 1 |
| 2026-08 | 0 | 0 | 1 | 1 |
| 2026-09 | 0 | 0 | 2 | 2 |

## 七、当前工作区未提交变更（分支 `dev-oa`）

### `space-fusion-gateway`

```
 M space-fusion-gateway/src/main/resources/application-dev.yml
 M space-fusion-gateway/src/main/resources/application-local.yml
 M space-fusion-gateway/src/main/resources/application-sat.yml
```

变更行数统计：

```
 .../src/main/resources/application-dev.yml         | 58 ++++------------------
 .../src/main/resources/application-local.yml       | 21 +++++---
 .../src/main/resources/application-sat.yml         | 23 ++++++---
 3 files changed, 42 insertions(+), 60 deletions(-)
```

### `space-fusion-biz-ops`

```
 M space-fusion-biz-ops/pom.xml
 M space-fusion-biz-ops/src/main/java/com/sf/biz/config/BasicConfig.java
AM space-fusion-biz-ops/src/main/java/com/sf/biz/controller/CustomDictController.java
 M space-fusion-biz-ops/src/main/java/com/sf/biz/dao/mapper/DCustomDictMapper.java
 M space-fusion-biz-ops/src/main/java/com/sf/biz/lifecycle/RunAtStart.java
 M space-fusion-biz-ops/src/main/java/com/sf/biz/model/entity/DCustomDict.java
 M space-fusion-biz-ops/src/main/java/com/sf/biz/service/IDCustomDictService.java
 M space-fusion-biz-ops/src/main/java/com/sf/biz/service/impl/DCustomDictServiceImpl.java
 M space-fusion-biz-ops/src/main/resources/application-dev.yml
 M space-fusion-biz-ops/src/main/resources/mapper/DCustomDictMapper.xml
?? space-fusion-biz-ops/src/main/java/com/sf/biz/model/dto/dict/
?? space-fusion-biz-ops/src/main/java/com/sf/biz/model/enums/CustomDictTypeEnum.java
?? space-fusion-biz-ops/src/main/java/com/sf/biz/model/vo/dict/
```

变更行数统计：

```
 space-fusion-biz-ops/pom.xml                       |   6 +
 .../main/java/com/sf/biz/config/BasicConfig.java   |   2 +-
 .../sf/biz/controller/CustomDictController.java    |  38 +---
 .../com/sf/biz/dao/mapper/DCustomDictMapper.java   |  11 ++
 .../main/java/com/sf/biz/lifecycle/RunAtStart.java | 199 +--------------------
 .../java/com/sf/biz/model/entity/DCustomDict.java  |   8 +
 .../com/sf/biz/service/IDCustomDictService.java    |  34 +++-
 .../biz/service/impl/DCustomDictServiceImpl.java   |  67 ++++++-
 .../src/main/resources/application-dev.yml         |   2 +-
 .../main/resources/mapper/DCustomDictMapper.xml    |  25 +++
 10 files changed, 159 insertions(+), 233 deletions(-)
```

### `space-fusion-basic`

```
 M space-fusion-basic/pom.xml
 M space-fusion-basic/src/main/java/com/sf/basic/config/BasicConfig.java
 M space-fusion-basic/src/main/java/com/sf/basic/lifecycle/RunAtStart.java
 M space-fusion-basic/src/main/resources/application-dev.yml
 M space-fusion-basic/src/main/resources/application-sat.yml
```

变更行数统计：

```
 space-fusion-basic/pom.xml                                   |  7 +++++++
 .../src/main/java/com/sf/basic/config/BasicConfig.java       |  2 +-
 .../src/main/java/com/sf/basic/lifecycle/RunAtStart.java     |  2 +-
 space-fusion-basic/src/main/resources/application-dev.yml    | 12 ++++++------
 space-fusion-basic/src/main/resources/application-sat.yml    |  3 ---
 5 files changed, 15 insertions(+), 11 deletions(-)
```

