package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.dto.orbit.QueryMeanOrbitElementDTO;
import com.ht.cloud.model.entity.BTleParseResult;

import java.util.List;

/**
 * <p>
 *  服务类
 * </p>
 *
 * @author Wh
 * @since 2025-04-27
 */
public interface IBTleParseResultService extends IService<BTleParseResult> {

    void updateRelativeInfo(List<BTleParseResult> virtualTleParseResult);

    List<BTleParseResult> findLatestParseResult(QueryMeanOrbitElementDTO queryMeanOrbitElementDTO);
}
