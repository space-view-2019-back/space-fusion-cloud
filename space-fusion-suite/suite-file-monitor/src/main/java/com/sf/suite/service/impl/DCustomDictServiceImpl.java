package com.sf.suite.service.impl;

import com.ht.cloud.model.entity.DCustomDict;
import com.sf.suite.dao.mapper.DCustomDictMapper;
import com.sf.suite.service.IDCustomDictService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

/**
 * <p>
 *  服务实现类
 * </p>
 *
 * @author Wh
 * @since 2025-09-12
 */
@Service
public class DCustomDictServiceImpl extends ServiceImpl<DCustomDictMapper, DCustomDict> implements IDCustomDictService {

    @Override
    public String getValue(String labelName) {
        return this.lambdaQuery().eq(DCustomDict::getLabel, labelName).one().getValue();
    }
}
