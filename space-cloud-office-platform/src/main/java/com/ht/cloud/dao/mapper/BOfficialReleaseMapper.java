package com.ht.cloud.dao.mapper;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.entity.BOfficialRelease;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;

import java.util.List;

/**
 * <p>
 * Mapper 接口
 * </p>
 *
 * @author Wh
 * @since 2025-02-25
 */
public interface BOfficialReleaseMapper extends BaseMapper<BOfficialRelease> {

    List<BOfficialRelease> selectVoList();
}
