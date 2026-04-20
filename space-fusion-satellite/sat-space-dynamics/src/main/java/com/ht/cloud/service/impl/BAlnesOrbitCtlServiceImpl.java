package com.ht.cloud.service.impl;

import cn.hutool.core.util.IdUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.dao.mapper.BAlnesOrbitCtlMapper;
import com.ht.cloud.model.dto.QueryOrbitalCtlDTO;
import com.ht.cloud.model.entity.BAlnesOrbitCtl;
import com.ht.cloud.service.IBAlnesOrbitCtlService;
import com.sf.core.utils.SpringUtil;
import lombok.extern.slf4j.Slf4j;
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
@Slf4j
@Service
public class BAlnesOrbitCtlServiceImpl extends ServiceImpl<BAlnesOrbitCtlMapper, BAlnesOrbitCtl> implements IBAlnesOrbitCtlService {

    @Autowired
    private BAlnesOrbitCtlMapper alnesOrbitCtlMapper;

    @Override
    public void saveMeaOrbitLogs(Long satelliteId, String message) {
        alnesOrbitCtlMapper.saveMeaOrbitLogs(IdUtil.getSnowflakeNextId(),satelliteId,message);
    }

    @Override
    public void printCalcError(String msg, Long dataId) {
        log.error(msg);
        SpringUtil.getBean(IBAlnesOrbitCtlService.class).lambdaUpdate()
                .eq(BAlnesOrbitCtl::getId, dataId)
                .set(BAlnesOrbitCtl::getStatus, BAlnesOrbitCtl.failStatus())
                .set(BAlnesOrbitCtl::getDescription, msg)
                .update();
    }

    @Override
    public Page<BAlnesOrbitCtl> listPage(QueryOrbitalCtlDTO orbitalCtlCalcDTO) {
        return alnesOrbitCtlMapper.listPage(orbitalCtlCalcDTO);
    }
}
