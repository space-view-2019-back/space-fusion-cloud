package com.ht.cloud.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.dao.mapper.BHighSpeedHistoryMapper;
import com.ht.cloud.model.dto.QueryHighInsAppDto;
import com.ht.cloud.model.entity.BHighSpeedHistory;
import com.ht.cloud.service.IBHighSpeedHistoryService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author wh
 * @since 2024-06-27
 */
@Service
public class BHighSpeedHistoryServiceImpl extends ServiceImpl<BHighSpeedHistoryMapper, BHighSpeedHistory> implements IBHighSpeedHistoryService {

    @Autowired
    private BHighSpeedHistoryMapper highSpeedHistoryMapper;

    @Override
    public Page<BHighSpeedHistory> listPage(QueryHighInsAppDto queryDto) {
        return highSpeedHistoryMapper.listPage(queryDto);
    }
}
