package com.ht.cloud.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.dao.mapper.DEnumerateMapper;
import com.ht.cloud.service.IDEnumerateService;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author JiachengLai
 * @since 2021-07-22
 */
@Service
public class DEnumerateServiceImpl extends ServiceImpl<DEnumerateMapper, DEnumerate> implements IDEnumerateService {

    @Override
    public String getValue(String labelName) {
        return this.lambdaQuery().eq(DEnumerate::getStatus, 1)
                .eq(DEnumerate::getLabel, labelName).one().getValue();
    }

}
