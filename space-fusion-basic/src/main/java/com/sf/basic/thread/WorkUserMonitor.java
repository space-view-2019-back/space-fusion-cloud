package com.sf.basic.thread;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.extra.spring.SpringUtil;
import com.dingtalk.api.response.OapiV2DepartmentListsubResponse;
import com.dingtalk.api.response.OapiV2UserListResponse;
import com.sf.basic.model.entity.SUser;
import com.sf.basic.service.ISUserService;
import com.sf.basic.utils.DingDingUtil;
import com.taobao.api.ApiException;
import lombok.extern.slf4j.Slf4j;

import java.util.*;
import java.util.stream.Collectors;


@Slf4j
public class WorkUserMonitor extends Thread {
    @Override
    public void run() {
        log.info("===========监测离职人员=========");
        Map<String, SUser> sysUserMap = SpringUtil.getBean(ISUserService.class).lambdaQuery().select(SUser::getNickname, SUser::getMobile).eq(SUser::getSource, "公司内部").list().stream().collect(Collectors.toMap(SUser::getMobile, e -> e));
        log.info("开始同步钉钉用户");
        Set<String> dingUserSet = new HashSet<>();
        try {
            List<OapiV2DepartmentListsubResponse.DeptBaseResponse> deptBaseResponseList = DingDingUtil.dingUtil.departmentListSub();
            deptBaseResponseList.stream().filter(item -> !item.getName().equals("党政工团")).forEach(deptInfo -> {
                try {
                    log.info("查询{}#{}部门 用户", deptInfo.getName(), deptInfo.getDeptId());
                    List<OapiV2UserListResponse.ListUserResponse> userResponseList = DingDingUtil.dingUtil.getDeptUserList(deptInfo.getDeptId());
                    if (CollectionUtil.isNotEmpty(userResponseList)) {
                        userResponseList.forEach(userInfo -> {
                            dingUserSet.add(userInfo.getMobile());
                        });
                    }
                    initSubDept(deptInfo.getDeptId(), dingUserSet);
                } catch (ApiException e) {
                    log.error("查询 {} 部门列表失败》》", deptInfo.getName(), e);
                }
            });
        } catch (Exception e) {
            log.error("查询部门列表失败》》", e);
        }
        Set<String> sysUserSet = new HashSet<>(sysUserMap.keySet());
        // 找出在运管系统，但是不止钉钉里面的用户，这些用户可能就是已经离职了
        Collection<String> hasErrorList = CollectionUtil.subtract(sysUserSet, dingUserSet);
        if (CollectionUtil.isNotEmpty(hasErrorList)) {
            StringBuilder stringBuilder = new StringBuilder("用户【");
            hasErrorList.forEach(userMobile -> {
                stringBuilder.append(sysUserMap.get(userMobile).getNickname()).append(",");
            });
            stringBuilder.append("】可能已离职，请检查");
            log.error("{}", stringBuilder);

            //!!!!!!!
            // DingTalkMessage dingTalkMsg = new DingTalkMessage(SystemGlobalConstant.SYS_SATELLITE_ID, stringBuilder.toString(), DingTalkLogEnum.DEPART_USER);
            // ServiceUtil.instance.rocketMQService.asyncSendOrderly(RocketMQGlobalConstant.TOPIC_DING_TALK_MSG.concat(String.valueOf(dingTalkMsg.getSatelliteId())), dingTalkMsg);
        }
    }

    private void initSubDept(Long deptId, Set<String> dingUserSet) throws ApiException {
        List<Long> deptBaseResponseList = DingDingUtil.dingUtil.departmentListSubLevel(deptId);
        log.info("查询 {}子部门 {} ", deptId, deptBaseResponseList);
        if (CollectionUtil.isNotEmpty(deptBaseResponseList)) {
            deptBaseResponseList.forEach(subDeptId -> {
                try {
                    Long deptInfo = DingDingUtil.dingUtil.getDeptInfo(subDeptId).getDeptId();
                    log.info("查询 {}#{}子部门下的用户", deptInfo, subDeptId);
                    List<OapiV2UserListResponse.ListUserResponse> userResponseList = DingDingUtil.dingUtil.getDeptUserList(subDeptId);
                    if (CollectionUtil.isNotEmpty(userResponseList)) {
                        userResponseList.forEach(userInfo -> {
                            dingUserSet.add(userInfo.getMobile());
                        });
                    }
                    initSubDept(subDeptId, dingUserSet);
                } catch (ApiException e) {
                    log.error("查询 {} 部门列表失败》》", subDeptId, e);
                }
            });
        }
    }
}
