package com.sf.basic.service.impl;

import cn.dev33.satoken.session.SaSession;
import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.toolkit.CollectionUtils;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sf.basic.constant.RedisGlobalConstant;
import com.sf.basic.constant.SystemGlobalConstant;
import com.sf.core.model.bo.permission.UserPermissionBO;
import com.sf.basic.model.entity.RTeamPermission;
import com.sf.basic.model.entity.SResource;
import com.sf.basic.model.entity.SUser;
import com.sf.core.model.enums.PermissionTypeEnum;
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
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.model.bo.user.LoginUserInfo;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import com.sf.core.service.IRedisService;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.StrUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;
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

    @Override
    public List<SUser> queryList(QueryUserDTO query) {
        return userMapper.queryList(query);
    }

    @Override
    public List<String> getSourceList() {
        return userMapper.getUserSourceList();
    }


    private LoginUserInfo userInfo(SUser user) {
        LoginUserInfo  loginUserInfo = new  LoginUserInfo(user.getId(), user.getNickname(), ServiceUtil.instance.getDeptNameMap().get(ServiceUtil.instance.getDeptKeyMap().get(user.getDeptId()).getFirst()), user.getPosition(), user.getRole());
        loginUserInfo.setAvatar(user.getAvatar());
        return  loginUserInfo;
    }

    @Override
    public void refreshPermission(SUser loginUser) {
        log.info("刷新用户权限 {}",loginUser.getNickname());
        LoginUserInfo userInfo = userInfo(loginUser);
        /* 找出所有的用户分配资源菜单 */
        List<SResource> resourceList = resourceService.lambdaQuery().eq(SResource::getStatus, Boolean.TRUE)
                .orderByAsc(SResource::getSort).list();

        // 存放所有API权限
        Set<String> apiPermissionList = new HashSet<>();
        // 存放各系统的路由地址
        Map<Long, List<ResourceVo>> systemRouterMap = new HashMap<>();

        Map<Long, List<SResource>> resGroupMap = resourceList.stream().collect(Collectors.groupingBy(SResource::getParentId));

        // 读取所有API地址
        Map<Object, Object> redisPermissionMap = redisService.hGetAll(SfCoreRedisGlobalConstant.HASH_SMC_SF_CORE_PERMISSION_RESOURCE_API);


        Map<String, Object> redisSatelliteMap = new HashMap<>();
        if (userInfo.isCommonUser()) {
            Map<Long, List<RTeamPermission>> resourcePermissionGroup = userMapper.userResourcePermissionList(userInfo.getUserId()).stream().collect(Collectors.groupingBy(RTeamPermission::getReferenceId));
            // 生成路由树
            createCommonRouters(userInfo, systemRouterMap, MenuUtil.DEF_PARENT_ID, null, resGroupMap, resourcePermissionGroup, apiPermissionList, redisPermissionMap, redisSatelliteMap);

            VirtualThreadExecutorSingleton.getInstance().execute(() -> {
                Map<PermissionTypeEnum, List<UserPermissionBO>> userPermissionGroup = userMapper.userPermissionList(userInfo.getUserId()).stream()
                        .collect(Collectors.groupingBy(UserPermissionBO::groupType));
                if (CollectionUtils.isNotEmpty(userPermissionGroup)) {
                    // 构建参数权限信息
                    cacheExtPermission(userInfo, userPermissionGroup, PermissionTypeEnum.PARAM, RedisGlobalConstant.HASH_SMC_SF_BASIC_USER_PARAM);
                    // 构建指令权限信息
                    cacheExtPermission(userInfo, userPermissionGroup, PermissionTypeEnum.INSTRUCTION, RedisGlobalConstant.HASH_SMC_SF_BASIC_USER_PARAM);
                }
            });
        } else {
            // Map<Long, String> satelliteMap = basicFeignService.satelliteNameMapping(SatBasicSatellitesDTO.ofEmpty()).getInfo();
            Map<Long, String> satelliteMap = new HashMap<>();
            // 生成路由树
            createAdminRouters(userInfo, systemRouterMap, MenuUtil.DEF_PARENT_ID, null, resGroupMap, apiPermissionList, satelliteMap, redisPermissionMap);
        }
        String loginId = userInfo.getUserId().toString();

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

        /* 更新session */
        SaSession session = StpUtil.getSessionByLoginId(userInfo.getUserId(), true);
        session.set("userInfo", userInfo);
    }

    private void cacheExtPermission(LoginUserInfo userInfo, Map<PermissionTypeEnum, List<UserPermissionBO>> userPermissionGroup, PermissionTypeEnum permissionTypeEnum, String permissionKey) {
        permissionKey += userInfo.getUserId();
        Map<Long, List<UserPermissionBO>> satParamGroup = userPermissionGroup.get(permissionTypeEnum).stream().collect(Collectors.groupingBy(UserPermissionBO::getSatelliteId));
        Map<String, String> satPermissionMap = new HashMap<>();
        satParamGroup.forEach((sat, list) -> {
            satPermissionMap.put(sat.toString(), JacksonUtil.toJsonString(list));
        });
        redisService.hSetAll(permissionKey, satPermissionMap);
    }


    private void createCommonRouters(LoginUserInfo userInfo
            , Map<Long, List<ResourceVo>> systemRouterMap
            , Long parenId
            , ResourceVo dirVo,
                                     Map<Long, List<SResource>> resGroupMap
            , Map<Long, List<RTeamPermission>> resourcePermissionGroup,
                                     Set<String> apiPermissionList,
                                     Map<Object, Object> redisPermssionMap,
                                     Map<String, Object> redisSatelliteMap) {
        resGroupMap.getOrDefault(parenId, new ArrayList<>()).stream().sorted(Comparator.comparing(SResource::getSort))
                .filter(item -> resourcePermissionGroup.containsKey(item.getId())).forEach(resInfo -> {
                    switch (resInfo.getType()) {
                        case MENU -> {
                            userInfo.getSystems().add(resInfo.getSystemId());
                            ResourceVo resVo = ResourceVo.makeMenu(resInfo);
                            dirVo.getResources().add(resVo);
                            createCommonRouters(userInfo, systemRouterMap, resInfo.getId(), resVo, resGroupMap, resourcePermissionGroup, apiPermissionList, redisPermssionMap, redisSatelliteMap);
                        }
                        case DIRECTORY -> {
                            ResourceVo resVo = ResourceVo.makeDir(resInfo);
                            systemRouterMap.putIfAbsent(resInfo.getSystemId(), new ArrayList<>());
                            systemRouterMap.get(resInfo.getSystemId()).add(resVo);
                            createCommonRouters(userInfo, systemRouterMap, resInfo.getId(), resVo, resGroupMap, resourcePermissionGroup, apiPermissionList, redisPermssionMap, redisSatelliteMap);
                        }
                        case BUTTON -> {
                            switch (resInfo.getRelatedType()) {
                                case UN_RELATE -> {
                                    dirVo.getButtons().put(resInfo.getPermissionCode(), resInfo.getName());
                                    JacksonUtil.jsonToList(resInfo.getPath(), String.class).forEach(apiPath -> {
                                        apiPermissionList.add(apiPath);
                                    });
                                }
                                case SATELLITE -> {
                                    resourcePermissionGroup.get(resInfo.getId()).stream().filter(item -> ObjectUtil.isNotNull(item.getSatelliteId())).forEach(memPer -> {
                                        dirVo.getButtons().put(resInfo.transPermissionCode(memPer.getSatelliteId()), resInfo.getName());
                                    });
                                    if (StrUtil.isNotBlank(resInfo.getPath())) {
                                        JacksonUtil.jsonToList(resInfo.getPath(), String.class).forEach(apiPath -> {
                                            Boolean joinSat = (Boolean) redisPermssionMap.get(apiPath);
                                            if (ObjectUtil.isNull(joinSat)) {
                                                log.error(resInfo.getName() + " 》》 异常API地址：" + apiPath);
                                                return;
                                            }
                                            if (joinSat) {
                                                resourcePermissionGroup.get(resInfo.getId()).forEach(memPer -> {
                                                    apiPermissionList.add(String.format("%s/%s", apiPath, memPer.getSatelliteId()));
                                                });
                                                if (SystemGlobalConstant.WEB_PAGE_ACCESS.equals(resInfo.getName())) {
                                                    redisSatelliteMap.put(dirVo.getId().toString(), JacksonUtil.toJsonString(resourcePermissionGroup.get(resInfo.getId()).stream().map(RTeamPermission::getSatelliteId).collect(Collectors.toList())));
                                                }
                                            }
                                            apiPermissionList.add(apiPath);
                                        });
                                    }
                                }
                            }
                        }
                    }
                });
    }

    private void createAdminRouters(LoginUserInfo userInfo, Map<Long, List<ResourceVo>> systemRouterMap, Long parenId, ResourceVo dirVo, Map<Long, List<SResource>> resGroupMap
            , Set<String> apiPermissionList, Map<Long, String> satelliteMap, Map<Object, Object> redisPermissionMap) {
        resGroupMap.getOrDefault(parenId, new ArrayList<>()).stream().sorted(Comparator.comparing(SResource::getSort)).forEach(resInfo -> {
            switch (resInfo.getType()) {
                case MENU -> {
                    userInfo.getSystems().add(resInfo.getSystemId());
                    ResourceVo resVo = ResourceVo.makeMenu(resInfo);
                    dirVo.getResources().add(resVo);
                    createAdminRouters(userInfo, systemRouterMap, resInfo.getId(), resVo, resGroupMap, apiPermissionList, satelliteMap, redisPermissionMap);
                }
                case DIRECTORY -> {
                    ResourceVo resVo = ResourceVo.makeDir(resInfo);
                    systemRouterMap.putIfAbsent(resInfo.getSystemId(), new ArrayList<>());
                    systemRouterMap.get(resInfo.getSystemId()).add(resVo);
                    createAdminRouters(userInfo, systemRouterMap, resInfo.getId(), resVo, resGroupMap, apiPermissionList, satelliteMap, redisPermissionMap);
                }
                case BUTTON -> {
                    switch (resInfo.getRelatedType()) {
                        case UN_RELATE -> dirVo.getButtons().put(resInfo.getPermissionCode(), resInfo.getName());
                        case SATELLITE -> satelliteMap.forEach((satId, satInfo) -> {
                            dirVo.getButtons().put(resInfo.transPermissionCode(satId), resInfo.getName());
                        });
                    }
                    if (StrUtil.isNotBlank(resInfo.getPath())) {
                        JacksonUtil.jsonToList(resInfo.getPath(), String.class).forEach(apiPath -> {
                            Boolean joinSat = (Boolean) redisPermissionMap.get(apiPath);
                            if (ObjectUtil.isNull(joinSat)) {
                                log.error(resInfo.getName() + " 》》 异常API地址：" + apiPath);
                                return;
                            }
                            if (joinSat) {
                                satelliteMap.forEach((satId, satInfo) -> {
                                    apiPermissionList.add(String.format("%s/%s", apiPath, satId));
                                });
                            }
                            apiPermissionList.add(apiPath);
                        });
                    }
                }
            }
        });
    }



    @Override
    public Map<Long, UserBasicInfoVo> basicInfoMap(Collection<?> userColl) {
        return lambdaQuery().select(SUser::getId, SUser::getNickname, SUser::getAvatar, SUser::getDingId, SUser::getDeptId, SUser::getDingUnionId, SUser::getParentId, SUser::getPosition, SUser::getBuParentId, SUser::getTechGroup)
                .in(CollectionUtil.isNotEmpty(userColl), SUser::getId, userColl)
                .isNotNull(SUser::getDingId)
                .list()
                .stream().peek(item -> {
                    List<Long> rootDeptIdList = ServiceUtil.instance.getDeptKeyMap().get(item.getDeptId());
                    if(CollectionUtil.isNotEmpty(rootDeptIdList)){
                        item.setRootDeptId(ServiceUtil.instance.getDeptKeyMap().get(item.getDeptId()).getFirst());
                    } else {
                        item.setRootDeptId(0L);
                    }
                    item.setDepartment(ServiceUtil.instance.getDeptNameMap().get(item.getRootDeptId()));
                })
                .collect(Collectors.toMap(SUser::getId, SUser::transBasic));
    }


    public Map<Long, UserBasicInfoVo> basicInfoMapAll(Collection<?> userColl) {
        return lambdaQuery().select(SUser::getId, SUser::getNickname, SUser::getAvatar, SUser::getDingId, SUser::getDeptId, SUser::getDingUnionId, SUser::getParentId, SUser::getPosition, SUser::getBuParentId, SUser::getTechGroup)
                .in(CollectionUtil.isNotEmpty(userColl), SUser::getId, userColl)
                .list()
                .stream().peek(item -> {
                    List<Long> rootDeptIdList = ServiceUtil.instance.getDeptKeyMap().get(item.getDeptId());
                    if(CollectionUtil.isNotEmpty(rootDeptIdList)){
                        item.setRootDeptId(ServiceUtil.instance.getDeptKeyMap().get(item.getDeptId()).getFirst());
                    } else {
                        item.setRootDeptId(0L);
                    }
                    item.setDepartment(ServiceUtil.instance.getDeptNameMap().get(item.getRootDeptId()));
                })
                .collect(Collectors.toMap(SUser::getId, SUser::transBasic));
    }

    @Override
    public Map<String, Long> basicInfoMap() {
        return lambdaQuery()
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
                .list()
                .stream()
                .map(SUser::transBasic).toList();
    }

}
