package com.ht.cloud.service.impl;

import com.ht.cloud.model.entity.DCustomDict;
import com.ht.cloud.dao.mapper.DCustomDictMapper;
import com.ht.cloud.service.IDCustomDictService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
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
}
