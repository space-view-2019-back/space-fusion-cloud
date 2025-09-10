package com.ht.cloud.service.impl;

import com.ht.cloud.model.dto.QueryModelPage;
import com.ht.cloud.model.entity.BModel;
import com.ht.cloud.dao.mapper.BModelMapper;
import com.ht.cloud.service.IBModelService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * <p>
 *  服务实现类
 * </p>
 *
 * @author Wh
 * @since 2025-07-14
 */
@Service
public class BModelServiceImpl extends ServiceImpl<BModelMapper, BModel> implements IBModelService {

    @Autowired
    private BModelMapper bModelMapper;

    @Override
    public List<BModel> listPage(QueryModelPage query) {
        return bModelMapper.listPage(query);
    }

    @Override
    public Map<String, Long> modelCodeMap() {
        return lambdaQuery().select(BModel::getCode,BModel::getId).list().stream().collect(Collectors.toMap(BModel::getCode,BModel::getId));
    }
}
