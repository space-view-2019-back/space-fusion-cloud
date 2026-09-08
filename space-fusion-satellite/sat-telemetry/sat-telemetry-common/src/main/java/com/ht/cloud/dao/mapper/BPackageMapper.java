package com.ht.cloud.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ht.cloud.model.entity.BPackage;

/**
 * <p>
 * Mapper 接口
 * </p>
 *
 * @author JiachengLai
 * @since 2021-03-24
 */
public interface BPackageMapper extends BaseMapper<BPackage> {

    String getCustomPkgConfig();
}
