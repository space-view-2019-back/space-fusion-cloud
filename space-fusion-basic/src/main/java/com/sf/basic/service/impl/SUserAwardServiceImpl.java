package com.sf.basic.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.basic.model.dto.user.QueryUserAwardDTO;
import com.sf.basic.model.entity.SUser;
import com.sf.basic.model.entity.SUserAward;
import com.sf.basic.dao.mapper.SUserAwardMapper;
import com.sf.basic.model.vo.user.UserAwardPageVo;
import com.sf.basic.service.IBDeptService;
import com.sf.basic.service.ISUserAwardService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sf.basic.service.ISUserService;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/**
 * <p>
 * 荣誉奖励档案表 服务实现类
 * </p>
 *
 * @author Wh
 * @since 2025-06-25
 */
@Service
public class SUserAwardServiceImpl extends ServiceImpl<SUserAwardMapper, SUserAward> implements ISUserAwardService {

    @Autowired
    private ISUserService userService;

    @Autowired
    private IBDeptService deptService;

    @Autowired
    private SUserAwardMapper userAwardMapper;

    @Override
    public Page<UserAwardPageVo> listPage(QueryUserAwardDTO dto) {
        List<Long> deptIdList = dto.getDeptIdList();
        if(CollectionUtil.isNotEmpty(deptIdList)){
            Map<Long, List<UserBasicInfoVo>> deptIdEmployeesInfo = deptService.getDeptIdEmployeesInfo(deptIdList);
            if(CollectionUtil.isEmpty(deptIdEmployeesInfo)){
                return Page.of(dto.getCurrent(), dto.getSize());
            }
            // 根据deptIdEmployeesInfo Map获取所有用户id
            List<Long> userIdList = deptIdEmployeesInfo.values().stream().flatMap(List::stream).map(UserBasicInfoVo::getId).distinct().toList();
            dto.setUserIdList(userIdList);
        }
        return userAwardMapper.listPage(dto);
    }
}
