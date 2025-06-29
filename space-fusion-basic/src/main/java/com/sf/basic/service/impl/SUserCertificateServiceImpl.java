package com.sf.basic.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.basic.model.dto.user.QueryUserCertificateDTO;
import com.sf.basic.model.entity.SUserCertificate;
import com.sf.basic.dao.mapper.SUserCertificateMapper;
import com.sf.basic.model.vo.user.UserCertificatePageVo;
import com.sf.basic.service.ISUserCertificateService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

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
    private SUserCertificateMapper userCertificateMapper;

    @Override
    public Page<UserCertificatePageVo> listPage(QueryUserCertificateDTO dto) {
        return userCertificateMapper.listPage(dto);
    }
}
