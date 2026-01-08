package com.ht.cloud.service.impl;

import com.ht.cloud.constant.SatCustomDictGlobalConstant;
import com.ht.cloud.model.entity.DCustomDict;
import com.ht.cloud.dao.mapper.DCustomDictMapper;
import com.ht.cloud.service.IDCustomDictService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sf.core.utils.JacksonUtil;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author Wh
 * @since 2025-03-12
 */
@Service
public class DCustomDictServiceImpl extends ServiceImpl<DCustomDictMapper, DCustomDict> implements IDCustomDictService {

    /**
     * @param labelName
     * @return
     */
    @Override
    public String getValue(String labelName) {
        return this.lambdaQuery()
                .eq(DCustomDict::getLabel, labelName).one().getValue();
    }

    @Override
    public String getDemoURL(String demoName) {
        return    JacksonUtil.jsonToMap(getValue(SatCustomDictGlobalConstant.SATELLITE_DEMO_CONFIG),String.class,String.class).get(demoName);
    }

}
