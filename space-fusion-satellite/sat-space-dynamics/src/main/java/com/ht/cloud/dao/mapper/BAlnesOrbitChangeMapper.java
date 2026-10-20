package com.ht.cloud.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.dto.QueryOrbitChangeDTO;
import com.ht.cloud.model.entity.BAlnesOrbitChange;

/**
 * <p>
 * 首圈轨道变化量（日）统计表 Mapper 接口
 * </p>
 *
 * @author Wh
 * @since 2026-10-19
 */
public interface BAlnesOrbitChangeMapper extends BaseMapper<BAlnesOrbitChange> {

    /**
     * 分页查询轨道变化量（日）
     *
     * @param queryOrbitChangeDTO 查询条件
     * @return 分页结果
     */
    Page<BAlnesOrbitChange> listPage(QueryOrbitChangeDTO queryOrbitChangeDTO);
}
