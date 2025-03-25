package com.ht.cloud.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.dto.process.QueryProcessDTO;
import com.ht.cloud.model.entity.BProcess;
import com.ht.cloud.dao.mapper.BProcessMapper;
import com.ht.cloud.service.IBProcessService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author Wh
 * @since 2025-02-25
 */
@Service
public class BProcessServiceImpl extends ServiceImpl<BProcessMapper, BProcess> implements IBProcessService {

    @Autowired
    private BProcessMapper bProcessMapper;

    /**
     * @param queryDto
     * @return
     */
    @Override
    public Page<BProcess> listPage(QueryProcessDTO queryDto) {
        return bProcessMapper.listPage(queryDto);
    }
}
