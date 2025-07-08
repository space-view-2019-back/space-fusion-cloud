package com.ht.cloud.service.impl;

import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.dao.mapper.BLevelDictMapper;
import com.ht.cloud.enums.LevelDictTypeEnum;
import com.ht.cloud.model.dto.ld.SaveLevelDictDTO;
import com.ht.cloud.model.entity.BLevelDict;
import com.ht.cloud.service.IBLevelDictService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * <p>
 *  服务实现类
 * </p>
 *
 * @author Wh
 * @since 2025-06-05
 */
@Service
public class BLevelDictServiceImpl extends ServiceImpl<BLevelDictMapper, BLevelDict> implements IBLevelDictService {

    @Autowired
    private BLevelDictMapper levelDictMapper;

    @Override
    public Integer calcSort(SaveLevelDictDTO dto) {
        Integer sort = levelDictMapper.calcSort(dto);
        return ObjectUtil.isNotNull(sort) ? sort + 1 : 1;
    }

    @Override
    public List<Long> queryDetailNodes(Long id) {
        return levelDictMapper.queryDetailNodes(id);
    }

    @Override
    public Set<Long> allDictId(LevelDictTypeEnum dictType) {
        return lambdaQuery().eq(BLevelDict::getDictType,dictType).select(BLevelDict::getId).list().stream().map(BLevelDict::getId).collect(Collectors.toSet());
    }

    @Override
    public Map<String, Long> dictMap(LevelDictTypeEnum dictType,boolean dsKey) {
        if(dsKey){
            return lambdaQuery().eq(BLevelDict::getDictType,dictType).list().stream().collect(Collectors.toMap(BLevelDict::getDescription,BLevelDict::getId,(e1,e2)->e1));
        }
        return lambdaQuery().eq(BLevelDict::getDictType,dictType).list().stream().collect(Collectors.toMap(BLevelDict::getName,BLevelDict::getId,(e1,e2)->e1));
    }

    @Override
    public void updateLevelSort(BLevelDict swapEntity, Integer oldSort, boolean hasTopNode, boolean moveUp) {
        levelDictMapper.updateLevelSort(swapEntity, oldSort, hasTopNode, moveUp);
    }

}
