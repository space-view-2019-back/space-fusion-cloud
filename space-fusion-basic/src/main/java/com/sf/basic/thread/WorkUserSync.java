package com.sf.basic.thread;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.extra.spring.SpringUtil;
import com.dingtalk.api.response.OapiV2DepartmentGetResponse;
import com.dingtalk.api.response.OapiV2DepartmentListsubResponse;
import com.dingtalk.api.response.OapiV2UserListResponse;
import com.sf.basic.constant.SystemGlobalConstant;
import com.sf.basic.model.entity.BDept;
import com.sf.basic.model.entity.RUserDept;
import com.sf.basic.model.entity.SUser;
import com.sf.basic.service.IBDeptService;
import com.sf.basic.service.IRUserDeptService;
import com.sf.basic.service.ISUserService;
import com.sf.basic.service.feign.SpaceFusionOfficePlatformFeignService;
import com.sf.basic.utils.DingDingUtil;
import com.sf.basic.utils.MenuUtil;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.model.dto.rag.AddNewRagAssistantDTO;
import com.sf.core.model.enums.OfficeStatusEnum;
import com.sf.core.utils.StrUtil;
import com.sf.core.utils.ThreadUtil;
import com.taobao.api.ApiException;
import lombok.extern.slf4j.Slf4j;

import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import java.util.stream.Collectors;


@Slf4j
public class WorkUserSync extends Thread {

    @Override
    public void run() {
        ISUserService userService = SpringUtil.getBean(ISUserService.class);
        IBDeptService deptService = SpringUtil.getBean(IBDeptService.class);
        IRUserDeptService userDeptService = SpringUtil.getBean(IRUserDeptService.class);
        SpaceFusionOfficePlatformFeignService spaceFusionOfficePlatformFeignService = SpringUtil.getBean(SpaceFusionOfficePlatformFeignService.class);

        List<SUser> allUserList = userService.lambdaQuery()
                .eq(SUser::getSource, SystemGlobalConstant.SYSTEM_COM_SOURCE)
                .isNotNull(SUser::getDingId).list();

        Map<String, SUser> userDingMap = allUserList.stream().filter(item -> StrUtil.isNotBlank(item.getDingId())).collect(Collectors.toMap(SUser::getDingId, Function.identity()));

        List<SUser> addUsers = new ArrayList<>(), updateUsers = new ArrayList<>();
        List<BDept> addDepts = new ArrayList<>(), updateDepts = new ArrayList<>();

        List<BDept> allDeptList = deptService.lambdaQuery().list();
        Set<Long> userDeptSet = allDeptList.stream().map(BDept::getId).collect(Collectors.toSet());

        List<RUserDept> addUserDeptList = new ArrayList<>();

        try {
            AtomicInteger sort = new AtomicInteger(0);
            List<OapiV2DepartmentListsubResponse.DeptBaseResponse> deptBaseResponseList = DingDingUtil.dingUtil.departmentListSub();
            deptBaseResponseList.stream().forEach(deptInfo -> {
                try {
                    addDept(deptInfo.getDeptId(), null, userDeptSet, addDepts, updateDepts, MenuUtil.DEF_PARENT_ID, sort.incrementAndGet());
                    log.info("查询{}#{}部门 用户", deptInfo.getName(), deptInfo.getDeptId());
                    List<OapiV2UserListResponse.ListUserResponse> userResponseList = DingDingUtil.dingUtil.getDeptUserList(deptInfo.getDeptId());
                    addDingUser(userResponseList, userDingMap, addUsers, updateUsers, deptInfo.getDeptId());
                    initSubDept(deptInfo.getDeptId(), userDingMap, addUsers, updateUsers, userDeptSet, addDepts, updateDepts);
                } catch (ApiException e) {
                    log.error("查询 {} 部门列表失败》》", deptInfo.getName(), e);
                }
            });
            if (CollectionUtil.isNotEmpty(addUsers)) {
                userService.saveBatch(addUsers);
                addUsers.forEach(user -> {
                    addUserDeptList.addAll(user.transDeptEty());
                });
                try {
                    // addUsers转换成List map
                    List<AddNewRagAssistantDTO> list = addUsers.stream().map(item -> {
                        AddNewRagAssistantDTO addNewRagAssistantDTO = new AddNewRagAssistantDTO();
                        addNewRagAssistantDTO.setName(item.getNickname());
                        addNewRagAssistantDTO.setUserId(item.getId());
                        return addNewRagAssistantDTO;
                    }).collect(Collectors.toList());
                    // 调用远程接口新增助手
                    spaceFusionOfficePlatformFeignService.addNewRagAssistantList(list);
                } catch (Exception e) {
                    log.error("调用远程接口新增助手失败", e);
                }
                log.info("用户同步完毕，共计添加{}人", addUsers.size());
            }
            if (CollectionUtil.isNotEmpty(updateUsers)) {
                userService.batchUpdateUser(updateUsers);
                updateUsers.forEach(user -> {
                    addUserDeptList.addAll(user.transDeptEty());
                });
                log.info("更新同步完毕，共计更新{}人", updateUsers.size());
            }
            if (CollectionUtil.isNotEmpty(addDepts)) {
                deptService.saveBatch(addDepts);
                log.info("架构同步完毕，共计添加{}个", addDepts.size());
            }
            if (CollectionUtil.isNotEmpty(updateDepts)) {
                deptService.batchUpdateDept(updateDepts);
                log.info("架构同步完毕，共计更新{}个", updateDepts.size());
            }

            userDeptService.lambdaUpdate().eq(RUserDept::getCustom,Boolean.FALSE).remove();
            userDeptService.saveBatch(addUserDeptList);

            //延时十秒，进行用户的状态检查
            ThreadUtil.sleep(10*1000);
            VirtualThreadExecutorSingleton.getInstance().execute(new WorkUserMonitor());
        } catch (Exception e) {
            log.error("查询部门列表失败》》", e);
        }
    }

    private void addDingUser(List<OapiV2UserListResponse.ListUserResponse> userResponseList, Map<String, SUser> userDingMap,
                             List<SUser> addUsers, List<SUser> updateUsers, Long deptId) {
        if (CollectionUtil.isNotEmpty(userResponseList)) {
            userResponseList.forEach(userInfo -> {
                SUser cacheUser = userDingMap.get(userInfo.getUserid());
                SUser transUser = new SUser(userInfo.getName(), userInfo.getAvatar(), userInfo.getMobile(), userInfo.getTitle(),
                        userInfo.getUserid(),userInfo.getUnionid(), deptId);

                if (ObjectUtil.isNull(cacheUser)) {
                    transUser.setId(IdUtil.getSnowflakeNextId());
                    addUsers.add(transUser);
                    log.info("添加用户 {}", transUser.getNickname());
                    userDingMap.put(transUser.getDingId(), transUser);
                } else {
                    transUser.setId(cacheUser.getId());
                    if (CollectionUtil.isEmpty(cacheUser.getDeptIdList())) {
                        log.info("更新用户 {}", transUser.getNickname());
                        userDingMap.put(transUser.getDingId(), transUser);
                        updateUsers.add(transUser);
                    } else {
                        log.info("增加更新用户【{}】的部门: {} ", transUser.getNickname(),deptId);
                        cacheUser.getDeptIdList().add(deptId);
                    }
                }
            });
        }
    }

    private void addDept(Long deptId, OapiV2DepartmentGetResponse.DeptGetResponse deptInfo, Set<Long> userDeptSet,
                         List<BDept> addDepts, List<BDept> updateDepts, Long parentId, Integer sort) throws ApiException {
        if (ObjectUtil.isNotNull(deptId)) {
            deptInfo = DingDingUtil.dingUtil.getDeptInfo(deptId);
        }
        BDept bDept = new BDept(deptInfo.getDeptId(), deptInfo.getName(), parentId);
        bDept.setSort(sort);
        if (!userDeptSet.contains(bDept.getId())) {
            userDeptSet.add(bDept.getId());
            addDepts.add(bDept);
        } else {
            log.info("更新部门 {} 的基础信息", bDept.getDeptName());
            updateDepts.add(bDept);
        }
    }


    private void initSubDept(Long deptId
            , Map<String, SUser> userDingMap, List<SUser> addUsers, List<SUser> updateUsers
            , Set<Long> userDeptSet, List<BDept> addDepts, List<BDept> updateDepts) throws ApiException {
        List<Long> deptBaseResponseList = DingDingUtil.dingUtil.departmentListSubLevel(deptId);
        log.info("查询 {}子部门 {} ", deptId, deptBaseResponseList);
        if (CollectionUtil.isNotEmpty(deptBaseResponseList)) {
            AtomicInteger sort = new AtomicInteger(0);
            deptBaseResponseList.forEach(subDeptId -> {
                try {
                    OapiV2DepartmentGetResponse.DeptGetResponse deptInfo = DingDingUtil.dingUtil.getDeptInfo(subDeptId);
                    addDept(null, deptInfo, userDeptSet, addDepts, updateDepts, deptId, sort.incrementAndGet());
                    log.info("查询 {}#{}子部门下的用户", deptInfo.getName(), subDeptId);
                    List<OapiV2UserListResponse.ListUserResponse> userResponseList = DingDingUtil.dingUtil.getDeptUserList(subDeptId);
                    addDingUser(userResponseList, userDingMap, addUsers, updateUsers, deptInfo.getDeptId());
                    initSubDept(subDeptId, userDingMap, addUsers, updateUsers, userDeptSet, addDepts, updateDepts);
                } catch (ApiException e) {
                    log.error("查询 {} 部门列表失败》》", subDeptId, e);
                }
            });
        }
    }
}
