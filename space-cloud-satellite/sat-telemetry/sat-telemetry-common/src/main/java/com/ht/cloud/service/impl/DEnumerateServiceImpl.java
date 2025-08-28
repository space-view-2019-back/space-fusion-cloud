package com.ht.cloud.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.dao.mapper.DEnumerateMapper;
import com.ht.cloud.model.entity.DEnumerate;
import com.ht.cloud.service.IDEnumerateService;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author wh
 * @since 2021-06-08
 */
@Service
public class DEnumerateServiceImpl extends ServiceImpl<DEnumerateMapper, DEnumerate> implements IDEnumerateService {

    @Override
    public DEnumerate getByLabel(String label) {
        List<DEnumerate> list = this.lambdaQuery()
                .eq(DEnumerate::getLabel, label)
                .eq(DEnumerate::getStatus, 1)
                .list();
        if (CollectionUtil.isEmpty(list)) {
            return null;
        }
        return list.get(0);
    }
}
