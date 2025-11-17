package com.sf.basic.service.impl;

import cn.dev33.satoken.session.SaSession;
import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sf.basic.constant.SvgDefaultConstant;
import com.sf.basic.model.enums.LayoutTypeEnum;
import com.sf.basic.model.enums.ResourceRelateTypeEnum;
import com.sf.basic.model.enums.SystemIdentityTypeEnum;
import com.sf.basic.service.feign.CodeWaveFormFeignService;
import com.sf.core.model.enums.wave.SfDynamicFormInitiatorPermissionType;
import com.sf.core.model.vo.wave.SfWaveResourceInitiatorPermissionVo;
import com.sf.core.model.vo.wave.SfWaveResourceVo;
import com.sf.mq.service.IRocketMQService;
import com.sf.basic.constant.RedisGlobalConstant;
import com.sf.basic.constant.SystemGlobalConstant;
import com.sf.basic.model.dto.user.QueryRosterUserDTO;
import com.sf.basic.model.dto.user.UserChangePositionDTO;
import com.sf.basic.model.entity.*;
import com.sf.basic.model.vo.user.RosterSUserVo;
import com.sf.basic.service.IBSystemService;
import com.sf.basic.socket.GlobalWebSocket;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.bo.permission.UserPermissionBO;
import com.sf.core.model.bo.websocket.SendWebSocketMessage;
import com.sf.core.model.bo.websocket.WebSocketMsgTypeEnum;
import com.sf.core.model.enums.OfficeStatusEnum;
import com.sf.core.model.enums.ResourcePermissionTypeEnum;
import com.sf.basic.model.vo.resource.ResourceVo;
import com.sf.basic.dao.mapper.SUserMapper;
import com.sf.basic.service.ISResourceService;
import com.sf.basic.service.feign.SatBasicFeignService;
import com.sf.basic.utils.MenuUtil;
import com.sf.basic.model.dto.user.CheckAccountDTO;
import com.sf.basic.model.dto.user.QueryUserDTO;
import com.sf.basic.service.ISUserService;
import com.sf.basic.utils.ServiceUtil;
import com.sf.core.constant.SfCoreRedisGlobalConstant;
import com.sf.core.model.bo.user.LoginUserInfo;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import com.sf.core.service.IRedisService;
import com.sf.core.utils.JacksonUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author JiachengLai
 * @since 2020-06-18
 */
@Slf4j
@Service
public class SUserServiceImpl extends ServiceImpl<SUserMapper, SUser> implements ISUserService {

    @Autowired
    private SUserMapper userMapper;

    @Autowired
    private ISResourceService resourceService;

    @Autowired
    private IRedisService redisService;

    @Autowired
    private SatBasicFeignService basicFeignService;

    @Autowired
    private IBSystemService systemService;

    @Autowired
    private IRocketMQService rocketMQService;

    @Autowired
    private CodeWaveFormFeignService codeWaveFormFeignService;

    @Override
    public List<SUser> queryList(QueryUserDTO query) {
        return userMapper.queryList(query);
    }

    public List<RosterSUserVo> queryRosterList(QueryRosterUserDTO query) {
        return userMapper.queryRosterList(query);
    }

    @Override
    public List<String> getSourceList() {
        return userMapper.getUserSourceList();
    }


    private LoginUserInfo userInfo(SUser user) {
        LoginUserInfo  loginUserInfo = new  LoginUserInfo(user.getId(), user.getNickname(), ServiceUtil.instance.getDeptNameMap().get(user.getDeptId()), user.getPosition(), user.getRole());
        loginUserInfo.setAvatar(user.getAvatar());
        return  loginUserInfo;
    }

    @Override
    public void refreshPermission(SUser loginUser) {
        log.info("用户【{}】登录 刷新用户权限 ==>>> 开始",loginUser.getNickname());
        LoginUserInfo userInfo = refreshUserPermission(loginUser);
        log.info("用户【{}】登录 刷新用户权限 ==>>> 完成",loginUser.getNickname());
        /* 更新session */
        SaSession session = StpUtil.getSessionByLoginId(userInfo.getUserId(), true);
        session.set("userInfo", userInfo);
    }


    public LoginUserInfo  refreshUserPermission(SUser loginUser) {
        log.info("刷新用户权限 {}",loginUser.getNickname());
        LoginUserInfo userInfo = userInfo(loginUser);
        /* 找出所有的用户分配资源菜单 */
        List<SResource> resourceList = resourceService.lambdaQuery().eq(SResource::getStatus, Boolean.TRUE)
                .orderByAsc(SResource::getSort).list();

        Set<Long> commonSystemSet = new HashSet<>(),adminSystemSet = new HashSet<>();
        // 存放所有API权限
        Set<String> apiPermissionList = new HashSet<>();
        // 存放各系统的路由地址
        Map<Long, List<ResourceVo>> systemRouterMap = new HashMap<>();
        Map<Long, List<SResource>> systemGroupMap = resourceList.stream().collect(Collectors.groupingBy(SResource::getSystemId));

        // 获取低代码平台菜单数据
        // groupId map List
        Map<Long, Map<Long, List<SfWaveResourceVo>>> waveResourceGroupBySystemIdByGroupIdMap = new HashMap<>();
        Map<Long, String> groupIdNameMap = new HashMap<>();
        /*// formId map List
        Map<Long, List<SfWaveResourceInitiatorPermissionVo>> waveResourceInitiatorPermissionGroupByFormIdMap = new HashMap<>();*/
        // 组装wave map数据
        List<SfWaveResourceVo> waveResourceList = null;
        List<SfWaveResourceInitiatorPermissionVo> waveResourceInitiatorPermissionList = null;
        try {
            CommonResponse<List<SfWaveResourceVo>> allWaveMenuResourceResponse = codeWaveFormFeignService.findAllMenuResource();
            if (allWaveMenuResourceResponse.isStatus()) {
                waveResourceList = allWaveMenuResourceResponse.getInfo();
            }
        } catch (Exception e) {
            log.error("获取低代码平台菜单数据失败", e);
        }
/*        CommonResponse<List<SfWaveResourceInitiatorPermissionVo>> allWaveMenuResourceInitPermResponse = codeWaveFormFeignService.findAllMenuResourceInitPerm();
        if(allWaveMenuResourceInitPermResponse.isStatus()){
            waveResourceInitiatorPermissionList = allWaveMenuResourceInitPermResponse.getInfo();
        }*/
        if(CollectionUtil.isNotEmpty(waveResourceList)){
            // waveResourceList按照systemId去group 再按照groupId去group
            Map<Long, Map<Long, List<SfWaveResourceVo>>> systemGroupedBySystemId = waveResourceList.stream()
                    .filter(waveResource -> Objects.nonNull(waveResource.getSystemId())).collect(Collectors.groupingBy(SfWaveResourceVo::getSystemId,
                            Collectors.groupingBy(SfWaveResourceVo::getGroupId)));
            waveResourceGroupBySystemIdByGroupIdMap.putAll(systemGroupedBySystemId);
            // waveResourceList按照groupId去对应上唯一的groupName
            groupIdNameMap.putAll(waveResourceList.stream().collect(Collectors.toMap(
                    SfWaveResourceVo::getGroupId,
                    SfWaveResourceVo::getGroupName,
                    (existing, replacement) -> replacement // 当groupId相同时，用新的值替换旧的值
            )));
        }
/*        if(CollectionUtil.isNotEmpty(waveResourceInitiatorPermissionList)){
            // waveResourceInitiatorPermissionList按照formId去group
            waveResourceInitiatorPermissionGroupByFormIdMap.putAll(waveResourceInitiatorPermissionList.stream().collect(Collectors.groupingBy(SfWaveResourceInitiatorPermissionVo::getFormId)));
        }*/


        // 读取所有API地址
        Map<Object, Object> redisPermissionMap = redisService.hGetAll(SfCoreRedisGlobalConstant.HASH_SMC_SF_CORE_PERMISSION_RESOURCE_API);
        Map<Long, String> systemIdMap = systemService.list().stream().collect(Collectors.toMap(BSystem::getId,BSystem::getSysCode));
        Map<String, Object> redisSatelliteMap = new HashMap<>();
        if (!userInfo.isSuperAdmin()) {
            Map<Long,RTeamMember> teamMemberMap  =  userMapper.adminTeamMember(userInfo.getUserId()).stream().collect(Collectors.toMap(RTeamMember::getSystemId, Function.identity()));
            teamMemberMap.forEach((systemId,teamMember)->{
                adminSystemSet.add(systemId);
                commonSystemSet.add(systemId);
                Map<Long, List<SResource>> resGroupMap = systemGroupMap.get(systemId).stream().collect(Collectors.groupingBy(SResource::getParentId));;
                // 生成当前系统管理员的路由树
                createCommonRouters( systemRouterMap, MenuUtil.DEF_PARENT_ID, ResourceVo.NULL(), resGroupMap, null, apiPermissionList, redisPermissionMap, redisSatelliteMap);
            });

            List<Long> deptIds =   ServiceUtil.instance.getUserDeptPathMap().get(userInfo.getUserId());

            Map<Long, List<Long>> deptParentPathMap = ServiceUtil.instance.getDeptParentPathMap();

            List<Long> allDeptIds = new ArrayList<>();
            if(CollectionUtil.isNotEmpty(deptIds)) {
                allDeptIds.addAll(deptIds);
                deptIds.forEach(deptId -> {
                    List<Long> deptParentIdList = deptParentPathMap.get(deptId);
                    if (CollectionUtil.isNotEmpty(deptParentIdList)) {
                        allDeptIds.addAll(deptParentIdList);
                    }
                });
            }

            //找到普通的权限，按系统进行遍历 1.项目组权限 2.个人权限 3.部门权限
            Map<Long, List<RTeamPermission>> resourcePermissionSystemGroup = userMapper.commonUserResourcePermission(userInfo.getUserId(),allDeptIds).stream().collect(Collectors.groupingBy(RTeamPermission::getSystemId));

            systemIdMap.keySet().stream().filter(systemId->!adminSystemSet.contains(systemId)).forEach(systemId->{
                List<RTeamPermission> systemTeamPermission = resourcePermissionSystemGroup.get(systemId);
                if(CollectionUtil.isNotEmpty(systemTeamPermission)){
                    commonSystemSet.add(systemId);
                    Map<Long, List<SResource>> resGroupMap = systemGroupMap.get(systemId).stream().collect(Collectors.groupingBy(SResource::getParentId));;
                    Map<Long, List<RTeamPermission>> resourcePermissionGroup = systemTeamPermission.stream().collect(Collectors.groupingBy(RTeamPermission::getReferenceId));
                    // 生成路由树
                    createCommonRouters( systemRouterMap, MenuUtil.DEF_PARENT_ID, ResourceVo.NULL(), resGroupMap, resourcePermissionGroup, apiPermissionList, redisPermissionMap, redisSatelliteMap);
                }
            });

            // 处理低代码菜单
            boolean isAdmin = false;
            makeWaveFormMenu(waveResourceGroupBySystemIdByGroupIdMap, groupIdNameMap, systemRouterMap, isAdmin, userInfo, allDeptIds);

        } else {
            systemIdMap.keySet().forEach(systemId->{
                adminSystemSet.add(systemId);
                commonSystemSet.add(systemId);
                Map<Long, List<SResource>> resGroupMap = systemGroupMap.getOrDefault(systemId,new ArrayList<>()).stream().collect(Collectors.groupingBy(SResource::getParentId));
                if(CollectionUtil.isNotEmpty(resGroupMap)){
                    // 生成当前系统管理员的路由树
                    createCommonRouters( systemRouterMap, MenuUtil.DEF_PARENT_ID, ResourceVo.NULL(), resGroupMap, null, apiPermissionList, redisPermissionMap, redisSatelliteMap);
                }
            });
            // 处理低代码菜单
            boolean isAdmin = true;
            makeWaveFormMenu(waveResourceGroupBySystemIdByGroupIdMap, groupIdNameMap, systemRouterMap, isAdmin, userInfo, new ArrayList<>());
        }
        String loginId = userInfo.getUserId().toString();
        userInfo.setCommonSystemSet(commonSystemSet);
        //存储系统代号及KEY的ID
        adminSystemSet.forEach(systemId->{
            userInfo.getAdminSystemSet().add(systemIdMap.get(systemId));
        });
        Map<String, String> transSystemRouterMap = new HashMap<>();
        systemRouterMap.forEach((sys, resGroup) -> {
            transSystemRouterMap.put(sys.toString(), JacksonUtil.toJsonString(resGroup));
        });
        /*路由缓存*/
        redisService.del(String.format(RedisGlobalConstant.HASH_SMC_SF_BASIC_USER_RESOURCE_CODE, loginId));
        redisService.hSetAll(String.format(RedisGlobalConstant.HASH_SMC_SF_BASIC_USER_RESOURCE_CODE, loginId), transSystemRouterMap);

        /*API请求权限缓存*/
        redisService.hSet(SfCoreRedisGlobalConstant.HASH_SMC_SF_BASIC_USER_PERMISSION_API, loginId, JacksonUtil.toJsonString(apiPermissionList));
        /*用户的菜单与卫星资源缓存*/
        redisService.del(String.format(RedisGlobalConstant.HASH_SMC_SF_BASIC_USER_PERMISSION_SATELLITE, loginId));
        redisService.hSetAll(String.format(RedisGlobalConstant.HASH_SMC_SF_BASIC_USER_PERMISSION_SATELLITE, loginId), redisSatelliteMap);
        return userInfo;
    }

    private void makeWaveFormMenu(Map<Long, Map<Long, List<SfWaveResourceVo>>> waveResourceGroupBySystemIdByGroupIdMap, Map<Long, String> groupIdNameMap, Map<Long, List<ResourceVo>> systemRouterMap, boolean isAdmin, LoginUserInfo userInfo, List<Long> allDeptIds) {
        if(CollectionUtil.isNotEmpty(waveResourceGroupBySystemIdByGroupIdMap)){
            waveResourceGroupBySystemIdByGroupIdMap.forEach((systemId, groupIdWaveGroupMapIn)->{
                if(CollectionUtil.isNotEmpty(groupIdWaveGroupMapIn)){
                    groupIdWaveGroupMapIn.forEach((groupId, waveGroupMapIn)->{
                        AtomicBoolean hadGroup = new AtomicBoolean(true);
                        if(Objects.isNull(groupId)){
                            // 直接加菜单，没有分组
                            hadGroup.set(false);
                        }
                        // 存在父目录的时候有
                        ResourceVo resVo = null;
                        // 使用原子类引用
                        AtomicReference<ResourceVo> parentResVo = new AtomicReference<>();
                        if(hadGroup.get()) {
                            SResource resInfo = new SResource(groupId, 0L, groupIdNameMap.get(groupId), SvgDefaultConstant.MENU_ICON, 1000000, true, groupIdNameMap.get(groupId), systemId);
                            resInfo.setComponent("LowCodeView/index");
                            resVo = ResourceVo.makeDir(resInfo);
                            resVo.setSystemIdentityType(SystemIdentityTypeEnum.LOW_CODE);
                            resVo.setId(groupId);
                            systemRouterMap.putIfAbsent(resInfo.getSystemId(), new ArrayList<>());
                            systemRouterMap.get(resInfo.getSystemId()).add(resVo);
                        }
                        parentResVo.set(resVo);
                        if(CollectionUtil.isNotEmpty(waveGroupMapIn)){
                            // 子菜单
                            AtomicInteger sortAtomic = new AtomicInteger(1);
                            waveGroupMapIn.forEach(waveForm->{
                                // hadGroup.get() 用于判断是否有父目录
                                SResource resInfoMenu = new SResource(waveForm.getFormId(), hadGroup.get() ? groupId : 0L, waveForm.getFormName(), null, "/LowCodeView/" + waveForm.getFormId(), "LowCodeView/index", null, sortAtomic.decrementAndGet(), LayoutTypeEnum.NORMAL_LAYOUT, true, ResourceRelateTypeEnum.UN_RELATE
                                        , waveForm.getFormName(), systemId, false);
                                ResourceVo resVoMenu = ResourceVo.makeMenu(resInfoMenu);
                                resVoMenu.setSystemIdentityType(SystemIdentityTypeEnum.LOW_CODE);
                                if(isAdmin) {
                                    if(hadGroup.get()) {
                                        // 管理员默认都加
                                        // 使用原子类引用
                                        parentResVo.get().getResources().add(resVoMenu);
                                    } else {
                                        // 没有上层的组，直接加到最外层菜单
                                        systemRouterMap.putIfAbsent(resVoMenu.getSystemId(), new ArrayList<>());
                                        systemRouterMap.get(resVoMenu.getSystemId()).add(resVoMenu);
                                    }
                                } else {
                                    String initPermissionInfo = waveForm.getInitPermissionInfo();
                                    if(StrUtil.isNotBlank(initPermissionInfo)){
                                        List<SfWaveResourceInitiatorPermissionVo> waveResourceInitiatorPermissionVos = JacksonUtil.jsonToList(initPermissionInfo, SfWaveResourceInitiatorPermissionVo.class);
                                        if(CollectionUtil.isNotEmpty(waveResourceInitiatorPermissionVos)) {
                                            boolean anyMatchUserId = waveResourceInitiatorPermissionVos.stream().anyMatch(sfWaveResourceInitiatorPermissionVo -> SfDynamicFormInitiatorPermissionType.SPECIFIC.equals(sfWaveResourceInitiatorPermissionVo.getPermissionType())
                                                    && sfWaveResourceInitiatorPermissionVo.getUserId().equals(userInfo.getUserId()));
                                            // allDeptIds
                                            boolean anyMatchDeptId = waveResourceInitiatorPermissionVos.stream().anyMatch(sfWaveResourceInitiatorPermissionVo -> SfDynamicFormInitiatorPermissionType.SPECIFIC.equals(sfWaveResourceInitiatorPermissionVo.getPermissionType())
                                                    && allDeptIds.contains(sfWaveResourceInitiatorPermissionVo.getDeptId()));
                                            boolean anyMatchAll = waveResourceInitiatorPermissionVos.stream().anyMatch(sfWaveResourceInitiatorPermissionVo -> SfDynamicFormInitiatorPermissionType.ALL.equals(sfWaveResourceInitiatorPermissionVo.getPermissionType()));
                                            if(anyMatchUserId || anyMatchDeptId || anyMatchAll){
                                                if(hadGroup.get()) {
                                                    // 管理员默认都加
                                                    // 使用原子类引用
                                                    parentResVo.get().getResources().add(resVoMenu);
                                                } else {
                                                    // 没有上层的组，直接加到最外层菜单
                                                    systemRouterMap.putIfAbsent(resVoMenu.getSystemId(), new ArrayList<>());
                                                    systemRouterMap.get(resVoMenu.getSystemId()).add(resVoMenu);
                                                }
                                            }
                                        }
                                    }
                                    // 否则不加进去，因为谁都没权限
                                    // 还需要对上层菜单进行权限过滤
/*                                    if(hadGroup.get()) {
                                        systemRouterMap.get(parentResVo.get().getSystemId()).removeIf(resVoIn -> resVoIn.getId().equals(groupId));
                                    }*/
                                }
                            });
                        }
                        // 如果当前组内没有数据则移除
                        if(hadGroup.get()){
                            // resVo是当前组对应目录的vo，直接查询下面有没有菜单，没有的话直接清除这个目录
                            List<ResourceVo> resources = resVo.getResources();
                            if(CollectionUtil.isEmpty(resources)){
                                systemRouterMap.get(resVo.getSystemId()).removeIf(resVoIn -> groupId.equals(resVoIn.getId()));
                            }
                        }
                    });
                }
            });
        }
    }


    @Override
    public void refreshPermission(Long userId) {
        log.info("移除项目组【{}】 刷新用户权限 ==>>> 开始",userId);
        SUser loginUser =  getById(userId);
        LoginUserInfo userInfo = refreshUserPermission(loginUser);
        log.info("移除项目组【{}】登录 刷新用户权限 ==>>> 完成",loginUser.getNickname());
        /* 更新session */
        SaSession session = StpUtil.getSessionByLoginId(userInfo.getUserId(), true);
        session.set("userInfo", userInfo);
//        rocketMQService.asyncSendOrderly(SfRocketMQGlobalConstant.TOPIC_GLOBAL_WEBSOCKET_MSG, SendWebSocketMessage.makeVo(WebSocketMsgTypeEnum.PERMISSION_REFRESH,Set.of(String.valueOf(userId))));
        GlobalWebSocket.sendMessage(SendWebSocketMessage.makeVo(WebSocketMsgTypeEnum.PERMISSION_REFRESH,Set.of(String.valueOf(userId))));
    }

    private void cacheExtPermission(LoginUserInfo userInfo, Map<ResourcePermissionTypeEnum, List<UserPermissionBO>> userPermissionGroup, ResourcePermissionTypeEnum resourcePermissionTypeEnum, String permissionKey) {
        permissionKey += userInfo.getUserId();
        Map<Long, List<UserPermissionBO>> satParamGroup = userPermissionGroup.get(resourcePermissionTypeEnum).stream().collect(Collectors.groupingBy(UserPermissionBO::getSatelliteId));
        Map<String, String> satPermissionMap = new HashMap<>();
        satParamGroup.forEach((sat, list) -> {
            satPermissionMap.put(sat.toString(), JacksonUtil.toJsonString(list));
        });
        redisService.hSetAll(permissionKey, satPermissionMap);
    }


    private void createCommonRouters(Map<Long, List<ResourceVo>> systemRouterMap
            , Long parenId
            , ResourceVo dirVo
            ,Map<Long, List<SResource>> resGroupMap
            , Map<Long, List<RTeamPermission>> resourcePermissionGroup,
                                     Set<String> apiPermissionList,
                                     Map<Object, Object> redisPermssionMap,
                                     Map<String, Object> redisSatelliteMap) {
        resGroupMap.getOrDefault(parenId, new ArrayList<>()).stream().sorted(Comparator.comparing(SResource::getSort))
                //这里放行null，是因为系统管理员过来的MAP是null
                .filter(item ->  ObjectUtil.isNull(resourcePermissionGroup)
                        ||  resourcePermissionGroup.containsKey(item.getId())).forEach(resInfo -> {
                    switch (resInfo.getType()) {
                        case MENU -> {
                            ResourceVo resVo = ResourceVo.makeMenu(resInfo);
                            dirVo.getResources().add(resVo);
                            createCommonRouters(systemRouterMap, resInfo.getId(), resVo, resGroupMap, resourcePermissionGroup, apiPermissionList, redisPermssionMap, redisSatelliteMap);
                        }
                        case DIRECTORY -> {
                            ResourceVo resVo = ResourceVo.makeDir(resInfo);
                            systemRouterMap.putIfAbsent(resInfo.getSystemId(), new ArrayList<>());
                            systemRouterMap.get(resInfo.getSystemId()).add(resVo);
                            createCommonRouters( systemRouterMap, resInfo.getId(), resVo, resGroupMap, resourcePermissionGroup, apiPermissionList, redisPermssionMap, redisSatelliteMap);
                        }
                        case BUTTON -> {
                            switch (resInfo.getRelatedType()) {
                                case UN_RELATE -> {
                                    dirVo.getButtons().put(resInfo.getPermissionCode(), resInfo.getName());
                                    if(StrUtil.isNotBlank(resInfo.getPath())){
                                        JacksonUtil.jsonToList(resInfo.getPath(), String.class).forEach(apiPath -> {
                                            apiPermissionList.add(apiPath);
                                        });
                                    }
                                }
                                case SATELLITE -> {
                                    if(CollectionUtil.isNotEmpty(resourcePermissionGroup)) {
                                        resourcePermissionGroup.get(resInfo.getId()).stream().filter(item -> ObjectUtil.isNotNull(item.getSatelliteId())).forEach(memPer -> {
                                            dirVo.getButtons().put(resInfo.transPermissionCode(memPer.getSatelliteId()), resInfo.getName());
                                        });
                                    }

//                                    if (StrUtil.isNotBlank(resInfo.getPath())) {
//                                        JacksonUtil.jsonToList(resInfo.getPath(), String.class).forEach(apiPath -> {
//                                            Boolean joinSat = (Boolean) redisPermssionMap.get(apiPath);
//                                            if (ObjectUtil.isNull(joinSat)) {
//                                                log.error(resInfo.getName() + " 》》 异常API地址：" + apiPath);
//                                                return;
//                                            }
//                                            if (joinSat) {
//                                                resourcePermissionGroup.get(resInfo.getId()).forEach(memPer -> {
//                                                    apiPermissionList.add(String.format("%s/%s", apiPath, memPer.getSatelliteId()));
//                                                });
//                                                if (SystemGlobalConstant.WEB_PAGE_ACCESS.equals(resInfo.getName())) {
//                                                    redisSatelliteMap.put(dirVo.getId().toString(), JacksonUtil.toJsonString(resourcePermissionGroup.get(resInfo.getId()).stream().map(RTeamPermission::getSatelliteId).collect(Collectors.toList())));
//                                                }
//                                            }
//                                            apiPermissionList.add(apiPath);
//                                        });
//                                    }
                                }
                            }
                        }
                    }
                });
    }

//    private void createAdminRouters(LoginUserInfo userInfo, Map<Long, List<ResourceVo>> systemRouterMap, Long parenId, ResourceVo dirVo, Map<Long, List<SResource>> resGroupMap
//            , Set<String> apiPermissionList, Map<Long, String> satelliteMap, Map<Object, Object> redisPermissionMap) {
//        resGroupMap.getOrDefault(parenId, new ArrayList<>()).stream().sorted(Comparator.comparing(SResource::getSort)).forEach(resInfo -> {
//            switch (resInfo.getType()) {
//                case MENU -> {
//                    userInfo.getSystems().add(resInfo.getSystemId());
//                    ResourceVo resVo = ResourceVo.makeMenu(resInfo);
//                    dirVo.getResources().add(resVo);
//                    createAdminRouters(userInfo, systemRouterMap, resInfo.getId(), resVo, resGroupMap, apiPermissionList, satelliteMap, redisPermissionMap);
//                }
//                case DIRECTORY -> {
//                    ResourceVo resVo = ResourceVo.makeDir(resInfo);
//                    systemRouterMap.putIfAbsent(resInfo.getSystemId(), new ArrayList<>());
//                    systemRouterMap.get(resInfo.getSystemId()).add(resVo);
//                    createAdminRouters(userInfo, systemRouterMap, resInfo.getId(), resVo, resGroupMap, apiPermissionList, satelliteMap, redisPermissionMap);
//                }
//                case BUTTON -> {
//                    switch (resInfo.getRelatedType()) {
//                        case UN_RELATE -> dirVo.getButtons().put(resInfo.getPermissionCode(), resInfo.getName());
//                        case SATELLITE -> satelliteMap.forEach((satId, satInfo) -> {
//                            dirVo.getButtons().put(resInfo.transPermissionCode(satId), resInfo.getName());
//                        });
//                    }
//                    if (StrUtil.isNotBlank(resInfo.getPath())) {
//                        JacksonUtil.jsonToList(resInfo.getPath(), String.class).forEach(apiPath -> {
//                            Boolean joinSat = (Boolean) redisPermissionMap.get(apiPath);
//                            if (ObjectUtil.isNull(joinSat)) {
//                                log.error(resInfo.getName() + " 》》 异常API地址：" + apiPath);
//                                return;
//                            }
//                            if (joinSat) {
//                                satelliteMap.forEach((satId, satInfo) -> {
//                                    apiPermissionList.add(String.format("%s/%s", apiPath, satId));
//                                });
//                            }
//                            apiPermissionList.add(apiPath);
//                        });
//                    }
//                }
//            }
//        });
//    }



    @Override
    public Map<Long, UserBasicInfoVo> basicInfoMap(Collection<?> userColl) {
        return lambdaQuery().select(SUser::getId, SUser::getNickname, SUser::getAvatar, SUser::getDingId, SUser::getDeptId, SUser::getDingUnionId, SUser::getParentId, SUser::getPosition, SUser::getBuParentId)
                .in(CollectionUtil.isNotEmpty(userColl), SUser::getId, userColl)
                .eq(SUser::getSource, SystemGlobalConstant.SYSTEM_COM_SOURCE)
                .eq(SUser::getOfficeStatus, OfficeStatusEnum.WORK)
                .isNotNull(SUser::getDingId)
                .list()
                .stream().peek(item -> {
                    item.setDepartment(ServiceUtil.instance.getDeptNameMap().get(item.getDeptId()));
                })
                .collect(Collectors.toMap(SUser::getId, SUser::transBasic));

    }


    public Map<Long, UserBasicInfoVo> basicInfoMapAll(Collection<?> userColl) {
        return lambdaQuery().select(SUser::getId, SUser::getNickname, SUser::getAvatar, SUser::getDingId, SUser::getDeptId, SUser::getDingUnionId, SUser::getParentId, SUser::getPosition, SUser::getBuParentId)
                .in(CollectionUtil.isNotEmpty(userColl), SUser::getId, userColl)
                .eq(SUser::getSource, SystemGlobalConstant.SYSTEM_COM_SOURCE)
                .list()
                .stream().peek(item -> {
                    item.setDepartment(ServiceUtil.instance.getDeptNameMap().get(item.getDeptId()));
                })
                .collect(Collectors.toMap(SUser::getId, SUser::transBasic));
    }

    @Override
    public Map<String, Long> basicInfoMap() {
        return lambdaQuery()
                .eq(SUser::getSource, SystemGlobalConstant.SYSTEM_COM_SOURCE)
                .eq(SUser::getOfficeStatus, OfficeStatusEnum.WORK)
                .list()
                .stream()
                .collect(Collectors.toMap(SUser::getNickname,SUser::getId));
    }

    @Override
    public Map<String, Long> basicHrInfoMap() {
        return lambdaQuery()
                .isNotNull(SUser::getHrId)
                .list()
                .stream()
                .collect(Collectors.toMap(SUser::getHrId,SUser::getId));
    }


    @Override
    public boolean checkAccount(CheckAccountDTO checkAccountDTO) {
        return lambdaQuery()
                .ne(ObjectUtil.isNotNull(checkAccountDTO.getUserId()), SUser::getId, checkAccountDTO.getUserId()).and(item ->
                        item.eq(SUser::getUsername, checkAccountDTO.getAccount()).or().eq(SUser::getMobile, checkAccountDTO.getAccount())
                ).count() > 0;
    }

    /**
     * @param updateList
     */
    @Override
    public void batchUpdateUser(List<SUser> updateList) {
        userMapper.batchUpdateUser(updateList);
    }

    public List<UserBasicInfoVo> userListAll() {
        return lambdaQuery().select(SUser::getId, SUser::getNickname, SUser::getAvatar)
                .eq(SUser::getSource, SystemGlobalConstant.SYSTEM_COM_SOURCE)
                .list()
                .stream()
                .map(SUser::transBasic).toList();
    }

    @Override
    public void updateDeptRootId(List<RUserDept> userDeptList) {
        userMapper.updateDeptRootId(userDeptList);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CommonResponse<?> batchChangePosition(UserChangePositionDTO userChangePositionDTO) {
        // 先查询用户
        List<Long> userIdList = userChangePositionDTO.getUserIdList();
        List<SUser> userList = lambdaQuery().in(SUser::getId, userIdList).list();
        if(CollectionUtil.isEmpty(userList)){
            return CommonResponse.error("用户不存在");
        }
        boolean update = this.lambdaUpdate().in(SUser::getId, userIdList).set(SUser::getPosition, userChangePositionDTO.getPosition()).update();
        if(!update){
            throw new InvalidParamException("更新用户职位失败");
        }
        return CommonResponse.success();
    }

    @Override
    public Map<String, UserBasicInfoVo> getNameMapping(OfficeStatusEnum officeStatus) {
        return lambdaQuery().select(SUser::getId, SUser::getNickname, SUser::getAvatar, SUser::getDingId, SUser::getDeptId, SUser::getDingUnionId, SUser::getParentId, SUser::getPosition, SUser::getBuParentId)
                .eq(SUser::getSource, SystemGlobalConstant.SYSTEM_COM_SOURCE)
                .eq(ObjectUtil.isNotNull(officeStatus), SUser::getOfficeStatus, officeStatus)
                .list()
                .stream().peek(item -> {
                    item.setDepartment(ServiceUtil.instance.getDeptNameMap().get(item.getDeptId()));
                })
                .collect(Collectors.toMap(SUser::getNickname, SUser::transBasic,(e1, e2) -> e1));
    }

}
