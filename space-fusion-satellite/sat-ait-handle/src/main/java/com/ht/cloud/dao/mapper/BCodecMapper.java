package com.ht.cloud.dao.mapper;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.ht.cloud.constant.AitCustomGlobalConstant;
import com.ht.cloud.model.entity.BCodec;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;

/**
 * <p>
 *  Mapper 接口
 * </p>
 *
 * @author wh
 * @since 2026-04-24
 */
@DS(AitCustomGlobalConstant.AIT_GLOBAL)
public interface BCodecMapper extends BaseMapper<BCodec> {

}
