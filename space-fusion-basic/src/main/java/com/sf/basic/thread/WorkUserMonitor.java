package com.sf.basic.thread;

import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.extra.spring.SpringUtil;
import com.sf.basic.constant.SystemGlobalConstant;
import com.sf.basic.model.entity.BDept;
import com.sf.basic.model.entity.RUserDept;
import com.sf.basic.model.entity.SUser;
import com.sf.basic.model.enums.DeptShowTypeEnum;
import com.sf.basic.model.enums.UserStatusEnum;
import com.sf.basic.service.ISUserService;
import com.sf.basic.utils.MenuUtil;
import com.sf.basic.utils.ServiceUtil;
import com.sf.core.model.enums.OfficeStatusEnum;
import com.sf.core.utils.StrUtil;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;


@Slf4j
public class WorkUserMonitor extends Thread {
    @Override
    public void run() {
        log.info("===========监测离职人员=========");
        //最近2天，没有同步状态的
        List<SUser> unSyncUserList = SpringUtil.getBean(ISUserService.class).lambdaQuery()
                .eq(SUser::getSource, SystemGlobalConstant.SYSTEM_COM_SOURCE)
                .le(SUser::getSyncTime, LocalDateTime.now().minusDays(2)).list();
        if (CollectionUtil.isNotEmpty(unSyncUserList)) {
            StringBuilder stringBuilder = new StringBuilder("用户【");
            stringBuilder.append(StrUtil.join(",", unSyncUserList.stream().map(SUser::getNickname).toList()))
                    .append("】可能已离职，请检查");
            log.error("{}", stringBuilder);
            //!!!!!!! 后面要推送预警
            // DingTalkMessage dingTalkMsg = new DingTalkMessage(SystemGlobalConstant.SYS_SATELLITE_ID, stringBuilder.toString(), DingTalkLogEnum.DEPART_USER);
            // ServiceUtil.instance.rocketMQService.asyncSendOrderly(RocketMQGlobalConstant.TOPIC_DING_TALK_MSG.concat(String.valueOf(dingTalkMsg.getSatelliteId())), dingTalkMsg);
            //状态重设置
            unSyncUserList.forEach(item -> {
                item.setOfficeStatus(OfficeStatusEnum.CHECK_WORK);
                item.setStatus(UserStatusEnum.RISKY);
                StpUtil.logout(item.getId());
            });
            SpringUtil.getBean(ISUserService.class).updateBatchById(unSyncUserList);
        }
        //找到基础业务ID
        Map<Long, BDept> deptMap = ServiceUtil.instance.getDeptService().lambdaQuery()
                .eq(BDept::getParentId, MenuUtil.DEF_PARENT_ID)
                .eq(BDept::getShowType, DeptShowTypeEnum.BASIC)
                .orderByAsc(BDept::getSort).list().stream().collect(Collectors.toMap(BDept::getId, Function.identity()));
        Map<Long, List<BDept>> deptGroupMap =     ServiceUtil.instance.getDeptService().lambdaQuery().orderByAsc(BDept::getSort).list().stream().collect(Collectors.groupingBy(BDept::getParentId));
        ServiceUtil.instance.initDeptList(deptGroupMap, MenuUtil.DEF_PARENT_ID,null);
        List<RUserDept> userDeptList = new ArrayList<>();
        ServiceUtil.instance.getUserDeptService().lambdaQuery().list().stream()
            .collect(Collectors.groupingBy(RUserDept::getUserId)).forEach((userId, userDepts) -> {
            RUserDept userDept = userDepts.getFirst();
            if (userDepts.size() > 1) {
                BDept dept =  userDepts.stream().map(item -> ServiceUtil.instance.getDeptRootIdMap()
                                .get(item.getDeptId())).collect(Collectors.toSet()).stream()
                        .filter(deptMap::containsKey)
                        .map(deptMap::get) .min(Comparator.comparing(BDept::getSort)).get();
                userDept  = new RUserDept(userId,dept.getId());
            } else {
                Long upDeptId = ServiceUtil.instance.getDeptRootIdMap().get(userDept.getDeptId());
                userDept = new RUserDept(userId, upDeptId);
            }
            userDeptList.add(userDept);
        });
        ServiceUtil.instance.getUserService().updateDeptRootId(userDeptList);
        ServiceUtil.instance.initUserSelect();
    }
}
