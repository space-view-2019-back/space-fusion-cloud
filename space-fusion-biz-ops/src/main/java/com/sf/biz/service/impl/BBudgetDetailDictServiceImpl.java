package com.sf.biz.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sf.biz.dao.mapper.BBudgetDetailDictMapper;
import com.sf.biz.model.entity.BBudgetDetailDict;
import com.sf.biz.service.IBBudgetDetailDictService;
import com.sf.core.model.vo.VueSelectVO;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * <p>
 * 常用明细字典 服务实现类
 * </p>
 *
 * @author Wh
 * @since 2026-11-18
 */
@Service
public class BBudgetDetailDictServiceImpl extends ServiceImpl<BBudgetDetailDictMapper, BBudgetDetailDict>
        implements IBBudgetDetailDictService {

    private static final int DEFAULT_LIMIT = 20;

    @Override
    public void accumulate(Long budgetTemplateId, Long configId, Collection<String> detailNames, Long userId) {
        if (CollectionUtil.isEmpty(detailNames)) {
            return;
        }
        Set<String> names = new LinkedHashSet<>();
        detailNames.stream()
                .filter(StrUtil::isNotBlank)
                .map(StrUtil::trim)
                .forEach(names::add);
        if (names.isEmpty()) {
            return;
        }
        List<BBudgetDetailDict> exists = lambdaQuery()
                .eq(BBudgetDetailDict::getBudgetTemplateId, budgetTemplateId)
                .eq(BBudgetDetailDict::getConfigId, configId)
                .in(BBudgetDetailDict::getDetailName, names)
                .list();
        Set<String> existNames = new LinkedHashSet<>();
        for (BBudgetDetailDict dict : exists) {
            existNames.add(dict.getDetailName());
            dict.setUseCount((dict.getUseCount() == null ? 0 : dict.getUseCount()) + 1);
            dict.setLastUsedAt(LocalDateTime.now());
            dict.setUpdatedBy(userId);
            dict.setUpdatedAt(LocalDateTime.now());
            updateById(dict);
        }
        for (String name : names) {
            if (existNames.contains(name)) {
                continue;
            }
            BBudgetDetailDict dict = new BBudgetDetailDict();
            dict.setBudgetTemplateId(budgetTemplateId);
            dict.setConfigId(configId);
            dict.setDetailName(name);
            dict.setUseCount(1);
            dict.setLastUsedAt(LocalDateTime.now());
            dict.pushCreatedInfo(userId);
            save(dict);
        }
    }

    @Override
    public List<VueSelectVO> options(Long budgetTemplateId, Long configId, String keyword, Integer limit) {
        int size = limit == null || limit <= 0 ? DEFAULT_LIMIT : limit;
        return lambdaQuery()
                .eq(budgetTemplateId != null, BBudgetDetailDict::getBudgetTemplateId, budgetTemplateId)
                .eq(configId != null, BBudgetDetailDict::getConfigId, configId)
                .like(StrUtil.isNotBlank(keyword), BBudgetDetailDict::getDetailName, keyword)
                .orderByDesc(BBudgetDetailDict::getUseCount)
                .orderByDesc(BBudgetDetailDict::getLastUsedAt)
                .last("limit " + size)
                .list()
                .stream()
                .map(item -> VueSelectVO.makeVo(item.getDetailName(), item.getDetailName()))
                .toList();
    }

}
