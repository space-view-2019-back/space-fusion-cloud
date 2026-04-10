package com.ht.cloud.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.dto.QueryOrbitalCtlCalcDTO;
import com.ht.cloud.model.entity.BAlnesOrbitCtl;
import org.apache.ibatis.annotations.Param;

/**
 * <p>
 *  Mapper 接口
 * </p>
 *
 * @author Wh
 * @since 2025-06-11
 */
public interface BAlnesOrbitCtlMapper extends BaseMapper<BAlnesOrbitCtl> {

    Page<BAlnesOrbitCtl> listPage(QueryOrbitalCtlCalcDTO orbitalCtlCalcDTO);

    void saveMeaOrbitLogs(@Param("id") long id, @Param("satelliteId") Long satelliteId, @Param("message") String message);
}
