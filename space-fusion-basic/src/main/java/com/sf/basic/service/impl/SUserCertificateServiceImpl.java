package com.sf.basic.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.basic.model.dto.user.QueryUserCertificateDTO;
import com.sf.basic.model.entity.SUserCertificate;
import com.sf.basic.dao.mapper.SUserCertificateMapper;
import com.sf.basic.model.vo.user.UserCertificatePageVo;
import com.sf.basic.service.IBDeptService;
import com.sf.basic.service.ISUserCertificateService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/**
 * <p>
 * 员工证书档案表 服务实现类
 * </p>
 *
 * @author Wh
 * @since 2025-06-25
 */
@Service
public class SUserCertificateServiceImpl extends ServiceImpl<SUserCertificateMapper, SUserCertificate> implements ISUserCertificateService {

    @Autowired
    private IBDeptService deptService;

    @Autowired
    private SUserCertificateMapper userCertificateMapper;

    @Override
    public Page<UserCertificatePageVo> listPage(QueryUserCertificateDTO dto) {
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
        return userCertificateMapper.listPage(dto);
    }
}
