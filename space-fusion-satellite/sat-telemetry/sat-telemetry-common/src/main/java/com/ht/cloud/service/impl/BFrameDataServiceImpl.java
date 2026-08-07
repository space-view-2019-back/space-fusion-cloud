package com.ht.cloud.service.impl;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.dao.mapper.BFrameDataMapper;
import com.ht.cloud.model.entity.BFrameData;
import com.ht.cloud.service.IBFrameDataService;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author JiachengLai
 * @since 2023-06-07
 */
@Service
@DS("pgTlmAnomaly")
public class BFrameDataServiceImpl extends ServiceImpl<BFrameDataMapper, BFrameData> implements IBFrameDataService {

}
