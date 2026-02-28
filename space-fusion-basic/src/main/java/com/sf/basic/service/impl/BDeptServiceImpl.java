package com.sf.basic.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sf.basic.constant.SystemGlobalConstant;
import com.sf.basic.dao.mapper.BDeptMapper;
import com.sf.basic.model.entity.BDept;
import com.sf.basic.model.entity.RUserDept;
import com.sf.basic.model.entity.SUser;
import com.sf.basic.service.IBDeptService;
import com.sf.basic.service.IRUserDeptService;
import com.sf.basic.service.ISUserService;
import com.sf.basic.utils.ServiceUtil;
import com.sf.core.model.enums.OfficeStatusEnum;
import com.sf.core.model.vo.user.SysUserDeptVO;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author JiaChengLai
 * @since 2024-10-15
 */
@Service
public class BDeptServiceImpl extends ServiceImpl<BDeptMapper, BDept> implements IBDeptService {

    @Autowired
    private BDeptMapper bDeptMapper;

    @Autowired
    private ISUserService userService;

    @Autowired
    private IRUserDeptService userDeptService;

    /**
     * @param updateDepts
     */
    @Override
    public void batchUpdateDept(List<BDept> updateDepts) {
        bDeptMapper.batchUpdateDept(updateDepts);
    }

    @Override
    public Map<Long, Long> hrDeptMap() {
        return lambdaQuery().isNotNull(BDept::getNodeId).list().stream().collect(Collectors.toMap(BDept::getNodeId, BDept::getId));
    }

    @Override
    public Map<Long, String> deptMap() {
        return  lambdaQuery().list().stream().collect(Collectors.toMap( BDept::getId,BDept::getDeptName));
    }

    @Override
    public Map<String, Long> deptNameMap() {
        return lambdaQuery().isNotNull(BDept::getNodeId).list().stream().collect(Collectors.toMap(BDept::getText, BDept::getId));
    }

    @Override
    public Map<Long, List<UserBasicInfoVo>> getDeptIdEmployeesInfo(List<Long> deptIds) {
        Map<Long, List<UserBasicInfoVo>> result = new HashMap<>();
        
        // 如果 deptIds 为空，则返回一个空的映射
        if (CollectionUtil.isEmpty(deptIds)) {
            return result;
        }
        
        // 获取所有部门列表
        List<BDept> allDepts = list();
        if (CollectionUtil.isEmpty(allDepts)) {
            return result;
        }
        
        // 构建父部门ID到子部门列表的映射
        Map<Long, List<BDept>> parentToChildren = allDepts.stream()
                .collect(Collectors.groupingBy(BDept::getParentId));

        // 存储每个部门ID对应的所有子部门ID（包括自身）
        Map<Long, Set<Long>> deptIdToAllSubIds = new HashMap<>();
        for (Long deptId : deptIds) {
            Set<Long> subDeptIds = new HashSet<>();
            getAllSubDeptIds(deptId, parentToChildren, subDeptIds);
            deptIdToAllSubIds.put(deptId, subDeptIds);
        }

        // 获取所有相关部门的ID（去重）
        Set<Long> allRelatedDeptIds = deptIdToAllSubIds.values().stream()
                .flatMap(Set::stream)
                .collect(Collectors.toSet());

        // 存放用户所有的部门信息
        Map<Long, List<Long>> userDeptPathMap = ServiceUtil.instance.getUserDeptPathMap();
        if (userDeptPathMap == null) {
            return result;
        }

        List<RUserDept> userDeptList = userDeptService.lambdaQuery()
                .in(RUserDept::getDeptId, allRelatedDeptIds)
                .list();
        
        if (CollectionUtil.isEmpty(userDeptList)) {
            return result;
        }

        // 获取用户id（去重）
        List<Long> userIds = userDeptList.stream()
                .map(RUserDept::getUserId)
                .distinct()
                .toList();

        // 查询这些部门下的所有员工
        List<SUser> users = userService.lambdaQuery()
                .in(SUser::getId, userIds)
                .eq(SUser::getSource, SystemGlobalConstant.SYSTEM_COM_SOURCE)
                .eq(SUser::getOfficeStatus, OfficeStatusEnum.WORK)
                .isNotNull(SUser::getDingId)
                .list();

        // 按原始部门ID分组员工
        for (Long deptId : deptIds) {
            Set<Long> subIds = deptIdToAllSubIds.get(deptId);
            List<UserBasicInfoVo> deptUsers = users.stream()
                    .filter(user -> {
                        List<Long> deptIdList = userDeptPathMap.get(user.getId());
                        // 检查用户是否有部门信息，以及是否与目标部门有交集
                        return CollectionUtil.isNotEmpty(deptIdList) && 
                               deptIdList.stream().anyMatch(subIds::contains);
                    })
                    .map(SUser::transBasic)
                    .collect(Collectors.toList());
            result.put(deptId, deptUsers);
        }

        return result;
    }


    /**
     * 递归获取指定部门的所有子部门ID（包括自身）
     *
     * @param deptId           当前部门ID
     * @param parentToChildren 父部门ID到子部门列表的映射
     * @param subDeptIds       存储结果的集合
     */
    private void getAllSubDeptIds(Long deptId, Map<Long, List<BDept>> parentToChildren, Set<Long> subDeptIds) {
        subDeptIds.add(deptId); // 添加自身
        // 递归添加子部门
        List<BDept> children = parentToChildren.get(deptId);
        if (CollectionUtil.isNotEmpty(children)) {
            for (BDept child : children) {
                getAllSubDeptIds(child.getId(), parentToChildren, subDeptIds);
            }
        }
    }
}
