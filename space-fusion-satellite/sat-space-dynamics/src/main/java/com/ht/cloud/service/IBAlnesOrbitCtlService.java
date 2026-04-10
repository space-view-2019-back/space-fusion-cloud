package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.dto.QueryOrbitalCtlCalcDTO;
import com.ht.cloud.model.entity.BAlnesOrbitCtl;
import jakarta.validation.Valid;

/**
 * <p>
 *  服务类
 * </p>
 *
 * @author Wh
 * @since 2025-06-11
 */
public interface IBAlnesOrbitCtlService extends IService<BAlnesOrbitCtl> {

    Page<BAlnesOrbitCtl> listPage(@Valid QueryOrbitalCtlCalcDTO orbitalCtlCalcDTO);

    void saveMeaOrbitLogs(Long satelliteId, String message);
}
