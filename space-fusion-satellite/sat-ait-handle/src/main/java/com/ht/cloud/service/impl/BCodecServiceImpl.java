package com.ht.cloud.service.impl;

import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.model.entity.BCodec;
import com.ht.cloud.dao.mapper.BCodecMapper;
import com.ht.cloud.service.IBCodecService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.util.ServiceUtil;
import com.sf.core.constant.SfCoreSystemGlobalConstant;
import org.springframework.stereotype.Service;

/**
 * <p>
 *  服务实现类
 * </p>
 *
 * @author wh
 * @since 2026-04-24
 */
@Service
public class BCodecServiceImpl extends ServiceImpl<BCodecMapper, BCodec> implements IBCodecService {

    @Override
    public void initFrameByteOffset(String satelliteId) {
        BCodec codec = lambdaQuery().eq(BCodec::getParentGuid, Long.valueOf(satelliteId)).eq(BCodec::getCodecKey, "TM_NUMPOS")
                .one();
        ServiceUtil.instance.getSatelliteFrameCodeMap().put(codec.getParentGuid(), codec);
    }

}
