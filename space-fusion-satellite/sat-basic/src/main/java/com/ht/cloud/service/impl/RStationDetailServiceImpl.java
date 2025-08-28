package com.ht.cloud.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.dao.mapper.RStationDetailMapper;
import com.ht.cloud.model.entity.RStationDetail;
import com.ht.cloud.service.IBStationService;
import com.ht.cloud.service.IRStationDetailService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.stream.Collectors;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author JiachengLai
 * @since 2021-04-25
 */
@Service
public class RStationDetailServiceImpl extends ServiceImpl<RStationDetailMapper, RStationDetail> implements IRStationDetailService {

    @Autowired
    private RStationDetailMapper rStationDetailMapper;


    /**
     * @param dataId
     * @return
     */
    @Override
    public boolean needUpdateParent(Long dataId) {
        RStationDetail stationDetail = getById(dataId);
        return lambdaQuery().eq(RStationDetail::getStationId, stationDetail.getStationId()).list().stream().collect(Collectors.groupingBy(RStationDetail::getStatus))
                .keySet().size() == 1;

    }
}
