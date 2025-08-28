package com.ht.cloud.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.dao.mapper.DEnumerateMapper;
import com.ht.cloud.model.entity.DEnumerate;
import com.ht.cloud.service.IDEnumerateService;
import org.springframework.stereotype.Service;

@Service
public class DEnumerateServiceImpl extends ServiceImpl<DEnumerateMapper, DEnumerate> implements IDEnumerateService {


    @Override
    public DEnumerate getByLabel(String label) {
        return this.lambdaQuery().eq(DEnumerate::getLabel, label).one();
    }

}
