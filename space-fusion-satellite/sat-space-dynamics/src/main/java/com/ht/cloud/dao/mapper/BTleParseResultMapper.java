package com.ht.cloud.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ht.cloud.model.dto.orbit.QueryMeanOrbitElementDTO;
import com.ht.cloud.model.entity.BTleParseResult;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * <p>
 *  Mapper 接口
 * </p>
 *
 * @author Wh
 * @since 2025-04-27
 */
public interface BTleParseResultMapper extends BaseMapper<BTleParseResult> {

    void updateRelativeInfo(@Param("dataList") List<BTleParseResult> virtualTleParseResult);

    List<BTleParseResult> findLatestParseResult(QueryMeanOrbitElementDTO queryMeanOrbitElementDTO);
}
