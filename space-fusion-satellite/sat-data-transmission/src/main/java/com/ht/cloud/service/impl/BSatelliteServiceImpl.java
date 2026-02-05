package com.ht.cloud.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.dao.mapper.BSatelliteMapper;
import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.service.IBSatelliteService;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author wh
 * @since 2022-03-29
 */
@Service
public class BSatelliteServiceImpl extends ServiceImpl<BSatelliteMapper, BSatellite> implements IBSatelliteService {

    @Override
    public List<BSatellite> getDataTransList() {

        /**
         *
         *   select * from b_satellite bs where bs.id in (
         * select satellite_id  from r_tcp_config
         * where tcp_id in (select id from b_provider_tcp where type = 3)
         * )
         * and EXISTS (select 1 from b_data_transmission_frame_config where satellite_id = bs.id)
         *
         */
        return List.of();
    }
}
