package com.ht.cloud.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.dao.mapper.BTemperatureMapper;
import com.ht.cloud.model.entity.BTemperature;
import com.ht.cloud.service.IBTemperatureService;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author JiachengLai
 * @since 2021-10-25
 */
@Service
public class BTemperatureServiceImpl extends ServiceImpl<BTemperatureMapper, BTemperature> implements IBTemperatureService {

}
