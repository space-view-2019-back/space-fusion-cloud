package com.ht.cloud.dao.mapper;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.ht.cloud.constant.AitCustomGlobalConstant;
import com.ht.cloud.model.entity.GSatelite;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;

/**
 * <p>
 *  Mapper 接口
 * </p>
 *
 * @author wh
 * @since 2025-11-10
 */
@DS(AitCustomGlobalConstant.AIT_GLOBAL)
public interface GSateliteMapper extends BaseMapper<GSatelite> {

}
