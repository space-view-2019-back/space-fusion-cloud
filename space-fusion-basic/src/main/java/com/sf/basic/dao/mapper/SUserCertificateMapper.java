package com.sf.basic.dao.mapper;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.basic.model.dto.user.QueryUserAwardDTO;
import com.sf.basic.model.dto.user.QueryUserCertificateDTO;
import com.sf.basic.model.entity.SUserCertificate;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sf.basic.model.vo.user.UserAwardPageVo;
import com.sf.basic.model.vo.user.UserCertificatePageVo;

/**
 * <p>
 * 员工证书档案表 Mapper 接口
 * </p>
 *
 * @author Wh
 * @since 2025-06-25
 */
public interface SUserCertificateMapper extends BaseMapper<SUserCertificate> {
    Page<UserCertificatePageVo> listPage(QueryUserCertificateDTO dto);
}
