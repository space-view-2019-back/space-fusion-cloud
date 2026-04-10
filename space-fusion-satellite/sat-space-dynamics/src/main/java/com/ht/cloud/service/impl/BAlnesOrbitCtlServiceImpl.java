package com.ht.cloud.service.impl;

import cn.hutool.core.util.IdUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.dao.mapper.BAlnesOrbitCtlMapper;
import com.ht.cloud.model.dto.QueryOrbitalCtlCalcDTO;
import com.ht.cloud.model.entity.BAlnesOrbitCtl;
import com.ht.cloud.service.IBAlnesOrbitCtlService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * <p>
 *  服务实现类
 * </p>
 *
 * @author Wh
 * @since 2025-06-11
 */
@Service
public class BAlnesOrbitCtlServiceImpl extends ServiceImpl<BAlnesOrbitCtlMapper, BAlnesOrbitCtl> implements IBAlnesOrbitCtlService {

    @Autowired
    private BAlnesOrbitCtlMapper alnesOrbitCtlMapper;

    @Override
    public Page<BAlnesOrbitCtl> listPage(QueryOrbitalCtlCalcDTO orbitalCtlCalcDTO) {
        return alnesOrbitCtlMapper.listPage(orbitalCtlCalcDTO);
    }

    @Override
    public void saveMeaOrbitLogs(Long satelliteId, String message) {
        alnesOrbitCtlMapper.saveMeaOrbitLogs(IdUtil.getSnowflakeNextId(),satelliteId,message);
    }
}
