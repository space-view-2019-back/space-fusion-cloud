package com.sf.basic.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.basic.model.dto.user.QueryUserCertificateDTO;
import com.sf.basic.model.entity.SUserCertificate;
import com.baomidou.mybatisplus.extension.service.IService;
import com.sf.basic.model.vo.user.UserCertificatePageVo;

/**
 * <p>
 * 员工证书档案表 服务类
 * </p>
 *
 * @author Wh
 * @since 2025-06-25
 */
public interface ISUserCertificateService extends IService<SUserCertificate> {

    Page<UserCertificatePageVo> listPage(QueryUserCertificateDTO dto);
}
