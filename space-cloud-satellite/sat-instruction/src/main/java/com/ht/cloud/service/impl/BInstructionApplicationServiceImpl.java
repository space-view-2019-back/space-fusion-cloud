package com.ht.cloud.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.dao.mapper.BInstructionApplicationMapper;
import com.ht.cloud.model.dto.QueryInsAppDto;
import com.ht.cloud.model.entity.BInstructionApplication;
import com.ht.cloud.service.IBInstructionApplicationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author wh
 * @since 2024-05-24
 */
@Service
public class BInstructionApplicationServiceImpl extends ServiceImpl<BInstructionApplicationMapper, BInstructionApplication> implements IBInstructionApplicationService {

    @Autowired
    private BInstructionApplicationMapper instructionApplicationMapper;

    @Override
    public Page<BInstructionApplication> listPage(QueryInsAppDto queryInsAppDto) {
        return instructionApplicationMapper.listPage(queryInsAppDto);
    }
}
