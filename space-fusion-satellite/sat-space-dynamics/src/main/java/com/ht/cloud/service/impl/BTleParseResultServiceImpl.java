package com.ht.cloud.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.dao.mapper.BTleParseResultMapper;
import com.ht.cloud.model.dto.orbit.QueryMeanOrbitElementDTO;
import com.ht.cloud.model.entity.BTleParseResult;
import com.ht.cloud.service.IBTleParseResultService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * <p>
 *  服务实现类
 * </p>
 *
 * @author Wh
 * @since 2025-04-27
 */
@Service
public class BTleParseResultServiceImpl extends ServiceImpl<BTleParseResultMapper, BTleParseResult> implements IBTleParseResultService {

    @Autowired
    private BTleParseResultMapper bTleParseResultMapper;

    @Override
    public void updateRelativeInfo(List<BTleParseResult> virtualTleParseResult) {
        bTleParseResultMapper.updateRelativeInfo(virtualTleParseResult);
    }

    @Override
    public List<BTleParseResult> findLatestParseResult(QueryMeanOrbitElementDTO queryMeanOrbitElementDTO) {
        return bTleParseResultMapper.findLatestParseResult(queryMeanOrbitElementDTO);
    }

}
