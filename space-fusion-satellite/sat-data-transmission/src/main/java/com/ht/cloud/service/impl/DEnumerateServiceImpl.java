package com.ht.cloud.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.dao.mapper.DEnumerateMapper;
import com.ht.cloud.model.entity.DEnumerate;
import com.ht.cloud.service.IDEnumerateService;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.stream.Collectors;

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
    Map<String, DEnumerate> labelDEnumCacheMap;

    @Override
    public String getValue(String labelName) {
        return this.lambdaQuery().eq(DEnumerate::getStatus, 1)
                .eq(DEnumerate::getLabel, labelName).one().getValue();
    }

    @Override
    public void initCacheMap() {
        labelDEnumCacheMap = this.lambdaQuery()
                .eq(DEnumerate::getStatus, 1)
                .list()
                .stream()
                .collect(Collectors.toMap(DEnumerate::getLabel, e -> e));
    }

    @Override
    public DEnumerate getByCache(String labelName) {
        if (labelDEnumCacheMap.containsKey(labelName)) {
            return labelDEnumCacheMap.get(labelName);
        }
       throw new InvalidParamException(String.format("字典中不存在label为[{%s}]的数据！", labelName));
    }

}
