package com.ht.cloud.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ht.cloud.model.dto.station.QueryStationFunctionDTO;
import com.ht.cloud.model.entity.BProvider;
import com.ht.cloud.model.vo.screen.ScreenProviderVo;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * <p>
 * Mapper 接口
 * </p>
 *
 * @author wh
 * @since 2021-06-21
 */
public interface BProviderMapper extends BaseMapper<BProvider> {

    List<ScreenProviderVo> getAuthProvider(QueryStationFunctionDTO queryStationFunctionDTO);
}
