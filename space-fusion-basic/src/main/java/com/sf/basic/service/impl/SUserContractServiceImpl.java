package com.sf.basic.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.basic.model.dto.user.QueryUserContractDTO;
import com.sf.basic.model.entity.SUserContract;
import com.sf.basic.dao.mapper.SUserContractMapper;
import com.sf.basic.model.vo.user.UserContractPageVo;
import com.sf.basic.service.ISUserContractService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 合同档案 服务实现类
 * </p>
 *
 * @author Wh
 * @since 2025-06-25
 */
@Service
public class SUserContractServiceImpl extends ServiceImpl<SUserContractMapper, SUserContract> implements ISUserContractService {

    @Autowired
    private SUserContractMapper userContractMapper;

    @Override
    public Page<UserContractPageVo> listPage(QueryUserContractDTO dto) {
        return userContractMapper.listPage(dto);
    }
}
