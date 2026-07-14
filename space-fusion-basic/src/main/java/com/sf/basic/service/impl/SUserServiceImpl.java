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
import com.sf.core.constant.SfCoreSystemGlobalConstant;
import com.sf.core.model.enums.BooleanFlagEnum;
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
import com.sf.core.model.bo.websocket.SendWebSocketMessage;
import com.sf.core.model.bo.websocket.WebSocketMsgTypeEnum;
import com.sf.core.model.enums.OfficeStatusEnum;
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
import org.springframework.beans.factory.annotation.Value;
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

    @Autowired(required = false)
    private SatBasicFeignService satBasicFeignService;

    @Autowired
    private IBSystemService systemService;

    @Autowired
    private IRocketMQService rocketMQService;

    @Autowired(required = false)
    private CodeWaveFormFeignService codeWaveFormFeignService;

    @Value("${spring.profiles.active}")
    private String activeProfile;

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
        extractedCodeWaveFormInfo(waveResourceGroupBySystemIdByGroupIdMap, groupIdNameMap);

        // 读取所有API地址
        Map<Object, Object> redisPermissionMap = redisService.hGetAll(SfCoreRedisGlobalConstant.HASH_SMC_SF_CORE_PERMISSION_RESOURCE_API);
        List<BSystem> systemList = systemService.lambdaQuery().list();
        //互联网访问，进制查看内部系统
        Map<Long, String> systemIdMap =systemList.stream().collect(Collectors.toMap(BSystem::getId,BSystem::getSysCode));
        Map<Long, String> satelliteMap = getSatelliteMap();

        Map<String, String> satelliteMenuMap = new HashMap<>();
        if (!userInfo.isSuperAdmin()) {
            Map<Long,RTeamMember> teamMemberMap  =  userMapper.adminTeamMember(userInfo.getUserId()).stream().collect(Collectors.toMap(RTeamMember::getSystemId, Function.identity()));
            teamMemberMap.forEach((systemId,teamMember)->{
                adminSystemSet.add(systemId);
                commonSystemSet.add(systemId);
                Map<Long, List<SResource>> resGroupMap = systemGroupMap.get(systemId).stream().collect(Collectors.groupingBy(SResource::getParentId));;
                // 生成当前系统管理员的路由树
                createCommonRouters( systemRouterMap, MenuUtil.DEF_PARENT_ID, ResourceVo.NULL(), resGroupMap, null, apiPermissionList
                        , redisPermissionMap, satelliteMap,satelliteMenuMap);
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
                    createCommonRouters( systemRouterMap, MenuUtil.DEF_PARENT_ID, ResourceVo.NULL(), resGroupMap, resourcePermissionGroup, apiPermissionList
                            , redisPermissionMap, satelliteMap,satelliteMenuMap);
                }
            });
            // 处理低代码菜单-非管理员
            makeWaveFormMenu(waveResourceGroupBySystemIdByGroupIdMap, groupIdNameMap, systemRouterMap, Boolean.FALSE, userInfo, allDeptIds);

        } else {
            systemIdMap.keySet().forEach(systemId->{
                adminSystemSet.add(systemId);
                commonSystemSet.add(systemId);
                Map<Long, List<SResource>> resGroupMap = systemGroupMap.getOrDefault(systemId,new ArrayList<>()).stream().collect(Collectors.groupingBy(SResource::getParentId));
                if(CollectionUtil.isNotEmpty(resGroupMap)){
                    // 生成当前系统管理员的路由树
                    createCommonRouters( systemRouterMap, MenuUtil.DEF_PARENT_ID, ResourceVo.NULL(), resGroupMap, null, apiPermissionList
                            , redisPermissionMap, satelliteMap,satelliteMenuMap);
                }
            });
            // 处理低代码菜单-管理员
            makeWaveFormMenu(waveResourceGroupBySystemIdByGroupIdMap, groupIdNameMap, systemRouterMap, Boolean.TRUE, userInfo, new ArrayList<>());
        }

        String loginId = userInfo.getUserId().toString();
        if(!loginUser.isIntranetAccess()&& loginUser.isProd()
        ){
            systemList.stream().filter(item->item.getIntranetAccess().equals(BooleanFlagEnum.TRUE)).forEach(system->{
                commonSystemSet.remove(system.getId());
            });
        }
        //存储系统代号及KEY的ID
        adminSystemSet.forEach(systemId->{
            userInfo.getAdminSystemSet().add(systemIdMap.get(systemId));
        });
        userInfo.setCommonSystemSet(commonSystemSet);
        Map<String, String> transSystemRouterMap = new HashMap<>();
        systemRouterMap.forEach((sys, resGroup) -> {
            transSystemRouterMap.put(sys.toString(), JacksonUtil.toJsonString(resGroup));
        });
        /*路由缓存*/
        redisService.del(String.format(RedisGlobalConstant.HASH_SMC_SF_BASIC_USER_RESOURCE_CODE, loginId));
        redisService.hSetAll(String.format(RedisGlobalConstant.HASH_SMC_SF_BASIC_USER_RESOURCE_CODE, loginId), transSystemRouterMap);

        /*API请求权限缓存*/
        redisService.del(SfCoreRedisGlobalConstant.getUserPermissionApiKey(loginId));
        if (CollectionUtil.isNotEmpty(apiPermissionList)){
            redisService.sAdd(SfCoreRedisGlobalConstant.getUserPermissionApiKey(loginId),apiPermissionList.toArray());
        }
        /*用户的菜单与卫星资源缓存*/
        redisService.del(String.format(SfCoreRedisGlobalConstant.HASH_SMC_SF_BASIC_USER_PERMISSION_SATELLITE, loginId));
        if (CollectionUtil.isNotEmpty(satelliteMenuMap)){
            redisService.hSetAll(String.format(SfCoreRedisGlobalConstant.HASH_SMC_SF_BASIC_USER_PERMISSION_SATELLITE, loginId), satelliteMenuMap);
        }

        return userInfo;
    }

    private Map<Long, String> getSatelliteMap() {
        try {
            // 组装wave map数据
            if(ObjectUtil.isNotNull(satBasicFeignService)){
               return satBasicFeignService.satelliteNameMapping().getInfo();
            }
        } catch (Exception e) {
            log.error("获取【运管系统卫星】数据失败", e);
        }
        return new HashMap<>();
    }

    private void extractedCodeWaveFormInfo(Map<Long, Map<Long, List<SfWaveResourceVo>>> waveResourceGroupBySystemIdByGroupIdMap, Map<Long, String> groupIdNameMap) {
        try {
            // 组装wave map数据
            if(ObjectUtil.isNotNull(codeWaveFormFeignService)){
                CommonResponse<List<SfWaveResourceVo>> allWaveMenuResourceResponse = codeWaveFormFeignService.findAllMenuResource();
                if (allWaveMenuResourceResponse.isStatus()) {
                    List<SfWaveResourceVo> waveResourceList  = allWaveMenuResourceResponse.getInfo();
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
                }
            }
        } catch (Exception e) {
            log.error("获取低代码平台菜单数据失败", e);
        }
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



    private void createCommonRouters(Map<Long, List<ResourceVo>> systemRouterMap
            , Long parenId
            , ResourceVo dirVo
            ,Map<Long, List<SResource>> resGroupMap
            , Map<Long, List<RTeamPermission>> resourcePermissionGroup,
                                     Set<String> apiPermissionList,
                                     Map<Object, Object> redisPermssionMap,
                                     Map<Long, String> satelliteMap, Map<String,String> satelliteMenuMap) {
        resGroupMap.getOrDefault(parenId, new ArrayList<>()).stream().sorted(Comparator.comparing(SResource::getSort))
                //这里放行null，是因为系统管理员过来的MAP是null
                .filter(item ->  ObjectUtil.isNull(resourcePermissionGroup)
                        ||  resourcePermissionGroup.containsKey(item.getId())).forEach(resInfo -> {
                    switch (resInfo.getType()) {
                        case MENU -> {
                            ResourceVo resVo = ResourceVo.makeMenu(resInfo);
                            dirVo.getResources().add(resVo);
                            createCommonRouters(systemRouterMap, resInfo.getId(), resVo, resGroupMap, resourcePermissionGroup, apiPermissionList, redisPermssionMap, satelliteMap,satelliteMenuMap);
                        }
                        case DIRECTORY -> {
                            ResourceVo resVo = ResourceVo.makeDir(resInfo);
                            systemRouterMap.putIfAbsent(resInfo.getSystemId(), new ArrayList<>());
                            systemRouterMap.get(resInfo.getSystemId()).add(resVo);
                            createCommonRouters( systemRouterMap, resInfo.getId(), resVo, resGroupMap, resourcePermissionGroup, apiPermissionList, redisPermssionMap, satelliteMap,satelliteMenuMap);
                        }
                        case BUTTON -> {
                            switch (resInfo.getRelatedType()) {
                                case UN_RELATE -> {
                                    dirVo.getButtons().put(resInfo.getPermissionCode(), resInfo.getName());
                                    if(StrUtil.isNotBlank(resInfo.getPath())){
                                        apiPermissionList.addAll(Objects.requireNonNull(JacksonUtil.jsonToList(resInfo.getPath(), String.class)));
                                    }
                                    satelliteMenuMap.put(dirVo.getId().toString(), JacksonUtil.toJsonString(List.of(SfCoreSystemGlobalConstant.ALL_SAT)));
                                }
                                case SATELLITE -> {
                                    if(ObjectUtil.isNull(resourcePermissionGroup)) {
                                        //管理员，给全部的权限
                                        addSatelliteButton(satelliteMap.keySet().stream().toList(),dirVo,  apiPermissionList, redisPermssionMap,  satelliteMenuMap, resInfo);
                                    }else {
                                        addSatelliteButton(resourcePermissionGroup.get(resInfo.getId()).stream()
                                                .filter(item -> ObjectUtil.isNotNull(item.getSatelliteId()))
                                                .map(RTeamPermission::getSatelliteId).toList(),dirVo,  apiPermissionList, redisPermssionMap,  satelliteMenuMap, resInfo);
                                    }
                                }
                            }
                        }
                    }
                });
    }

    private static void addSatelliteButton(List<Long> satelliteIds, ResourceVo dirVo,  Set<String> apiPermissionList, Map<Object, Object> redisPermssionMap, Map<String, String> satelliteMenuMap, SResource resInfo) {
        if(StrUtil.isBlank(resInfo.getPath())){
            log.error("{} 》》 未配置AP使用I地址：{}", dirVo.getName(), resInfo.getName());
            return;
        }
        //以数据库的配置为主
        Objects.requireNonNull(JacksonUtil.jsonToList(resInfo.getPath(), String.class)).forEach(apiPath -> {
            Boolean joinSat = (Boolean) redisPermssionMap.get(apiPath);
            if (ObjectUtil.isNull(joinSat)) {
                log.error("{} 》》 异常API地址：{}", resInfo.getName(), apiPath);
                return;
            }
            apiPermissionList.add(apiPath);
            if (joinSat) {
                satelliteIds.forEach(satelliteId -> {
                    apiPermissionList.add(String.format("%s/%s", apiPath, satelliteId));
                    dirVo.getButtons().put(resInfo.transPermissionCode(satelliteId), resInfo.getName());
                });
                if (SystemGlobalConstant.WEB_PAGE_ACCESS.equals(resInfo.getName())) {
                    satelliteMenuMap.put(dirVo.getId().toString(), JacksonUtil.toJsonString(satelliteIds));
                }
            }else{
                dirVo.getButtons().put(resInfo.getPermissionCode(), resInfo.getName());
            }
        });

    }

    @Override
    public Map<Long, UserBasicInfoVo> basicInfoMap(Collection<?> userColl) {
        return basicInfoMap(userColl,Boolean.FALSE);
    }

    @Override
    public Map<Long, UserBasicInfoVo> basicInfoMap(Collection<?> userColl, boolean showMobile) {
        return lambdaQuery().select(SUser::getId,
                        SUser::getNickname,
                        SUser::getAvatar,
                        SUser::getDingId,
                        SUser::getDeptId,
                        SUser::getDingUnionId,
                        SUser::getParentId,
                        SUser::getMobile,
                        SUser::getPosition,
                        SUser::getBuParentId)
                .in(CollectionUtil.isNotEmpty(userColl), SUser::getId, userColl)
//                .eq(SUser::getSource, SystemGlobalConstant.SYSTEM_COM_SOURCE)
                .eq(SUser::getOfficeStatus, OfficeStatusEnum.WORK)
//                .isNotNull(SUser::getDingId)
                .list()
                .stream().peek(item -> {
                    if(!showMobile){
                        item.setMobile(null);
                    }
                    item.setDepartment(ServiceUtil.instance.getDeptNameMap().get(item.getDeptId()));
                })
                .collect(Collectors.toMap(SUser::getId, SUser::transBasic));

    }


    public Map<Long, UserBasicInfoVo> basicInfoMapAll(Collection<?> userColl) {
        return lambdaQuery().select(SUser::getId, SUser::getNickname, SUser::getAvatar, SUser::getDingId, SUser::getDeptId, SUser::getDingUnionId, SUser::getParentId, SUser::getPosition, SUser::getBuParentId)
                .in(CollectionUtil.isNotEmpty(userColl), SUser::getId, userColl)
//                .eq(SUser::getSource, SystemGlobalConstant.SYSTEM_COM_SOURCE)
                .list()
                .stream().peek(item -> {
                    item.setDepartment(ServiceUtil.instance.getDeptNameMap().get(item.getDeptId()));
                })
                .collect(Collectors.toMap(SUser::getId, SUser::transBasic));
    }

    @Override
    public Map<String, Long> basicInfoMap() {
        return lambdaQuery()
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
//                .eq(SUser::getSource, SystemGlobalConstant.SYSTEM_COM_SOURCE)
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
//                .eq(SUser::getSource, SystemGlobalConstant.SYSTEM_COM_SOURCE)
                .eq(ObjectUtil.isNotNull(officeStatus), SUser::getOfficeStatus, officeStatus)
                .list()
                .stream().peek(item -> {
                    item.setDepartment(ServiceUtil.instance.getDeptNameMap().get(item.getDeptId()));
                })
                .collect(Collectors.toMap(SUser::getNickname, SUser::transBasic,(e1, e2) -> e1));
    }

    public List<SUser> queryOnlineNearUser(String currentMonth, String lastMonth){
        return userMapper.queryOnlineNearUser(currentMonth, lastMonth);
    }

    @Override
    public Map<String, Object> getUserPermissions(Long userId) {
        Map<String, Object> result = new HashMap<>();
        String loginId = userId.toString();

        // 系统名称映射
        Map<Long, String> systemNameMap = systemService.lambdaQuery().list().stream()
                .collect(Collectors.toMap(BSystem::getId, BSystem::getName));

        // 菜单权限（组装系统名称进层级）
        String menuKey = String.format(RedisGlobalConstant.HASH_SMC_SF_BASIC_USER_RESOURCE_CODE, loginId);
        Map<Object, Object> menuCache = redisService.hGetAll(menuKey);
        List<Map<String, Object>> menus = new ArrayList<>();
        if (CollectionUtil.isNotEmpty(menuCache)) {
            menuCache.forEach((sysId, json) -> {
                Map<String, Object> systemMenu = new HashMap<>();
                systemMenu.put("systemId", sysId);
                systemMenu.put("systemName", systemNameMap.getOrDefault(Long.valueOf(sysId.toString()), ""));
                systemMenu.put("resources", JacksonUtil.jsonToList(json.toString(), ResourceVo.class));
                menus.add(systemMenu);
            });
        }
        result.put("menus", menus);

        // 卫星权限（仅运管sat环境，satBasicFeignService不为null）
        if (SfCoreSystemGlobalConstant.SAT_KEY.equals(activeProfile)) {
            String satKey = String.format(SfCoreRedisGlobalConstant.HASH_SMC_SF_BASIC_USER_PERMISSION_SATELLITE, loginId);
            Map<Object, Object> satCache = redisService.hGetAll(satKey);
            Map<String, List<Long>> satellites = new HashMap<>();
            if (CollectionUtil.isNotEmpty(satCache)) {
                satCache.forEach((menuId, json) ->
                        satellites.put(String.valueOf(menuId), JacksonUtil.jsonToList(json.toString(), Long.class)));
            }
            result.put("satellites", satellites);
            result.put("satelliteNames", getSatelliteMap());
        }

        return result;
    }

}
