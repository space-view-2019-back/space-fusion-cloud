package com.sf.basic.dao.mapper;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.basic.model.dto.user.QueryUserCertificateDTO;
import com.sf.basic.model.dto.user.QueryUserContractDTO;
import com.sf.basic.model.entity.SUserContract;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sf.basic.model.vo.user.UserCertificatePageVo;
import com.sf.basic.model.vo.user.UserContractPageVo;

/**
 * <p>
 * 合同档案 Mapper 接口
 * </p>
 *
 * @author Wh
 * @since 2025-06-25
 */
public interface SUserContractMapper extends BaseMapper<SUserContract> {
    Page<UserContractPageVo> listPage(QueryUserContractDTO dto);
}
