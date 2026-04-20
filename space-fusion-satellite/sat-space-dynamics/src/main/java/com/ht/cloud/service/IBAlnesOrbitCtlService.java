package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.dto.QueryOrbitalCtlDTO;
import com.ht.cloud.model.entity.BAlnesOrbitCtl;

/**
 * <p>
 *  服务类
 * </p>
 *
 * @author Wh
 * @since 2025-06-11
 */
public interface IBAlnesOrbitCtlService extends IService<BAlnesOrbitCtl> {

    void saveMeaOrbitLogs(Long satelliteId, String message);

    void printCalcError(String msg, Long dataId);

    Page<BAlnesOrbitCtl> listPage(QueryOrbitalCtlDTO orbitalCtlCalcDTO);
}
