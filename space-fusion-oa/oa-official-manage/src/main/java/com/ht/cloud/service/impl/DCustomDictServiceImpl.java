package com.ht.cloud.service.impl;

import com.ht.cloud.model.entity.DCustomDict;
import com.ht.cloud.dao.mapper.DCustomDictMapper;
import com.ht.cloud.service.IDCustomDictService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

/**
 * <p>
 *  服务实现类
 * </p>
 *
 * @author chenpeihua
 * @since 2025-03-26
 */
@Service
public class DCustomDictServiceImpl extends ServiceImpl<DCustomDictMapper, DCustomDict> implements IDCustomDictService {

    public String getValue(String labelName) {
        return this.lambdaQuery().eq(DCustomDict::getLabel, labelName).one().getValue();
    }

    @Override
    public void setValue(String labelName, String value) {
        DCustomDict dCustomDict = this.lambdaQuery().eq(DCustomDict::getLabel, labelName).one();
        if (dCustomDict == null) {
            dCustomDict = new DCustomDict();
            dCustomDict.setLabel(labelName);
            dCustomDict.setValue(value);
            this.save(dCustomDict);
        } else {
            dCustomDict.setValue(value);
            this.updateById(dCustomDict);
        }
    }

}
