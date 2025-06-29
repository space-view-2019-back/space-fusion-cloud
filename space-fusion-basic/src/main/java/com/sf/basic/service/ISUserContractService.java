package com.sf.basic.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.basic.model.dto.user.QueryUserContractDTO;
import com.sf.basic.model.entity.SUserContract;
import com.baomidou.mybatisplus.extension.service.IService;
import com.sf.basic.model.vo.user.UserContractPageVo;

/**
 * <p>
 * 合同档案 服务类
 * </p>
 *
 * @author Wh
 * @since 2025-06-25
 */
public interface ISUserContractService extends IService<SUserContract> {

    Page<UserContractPageVo> listPage(QueryUserContractDTO dto);
}
