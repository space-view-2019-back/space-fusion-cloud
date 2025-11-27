package com.sf.schedule.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.schedule.model.entity.BDynamicFormGroup;
import com.sf.schedule.dao.mapper.BDynamicFormGroupMapper;
import com.sf.schedule.service.IBDynamicFormGroupService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * <p>
 * 动态表单分组字典表 服务实现类
 * </p>
 *
 * @author Wh
 * @since 2025-09-15
 */
@Service
public class BDynamicFormGroupServiceImpl extends ServiceImpl<BDynamicFormGroupMapper, BDynamicFormGroup> implements IBDynamicFormGroupService {

    @Override
    public IPage<BDynamicFormGroup> queryGroupPage(Integer pageNum, Integer pageSize, String groupName) {
        Page<BDynamicFormGroup> page = new Page<>(pageNum, pageSize);
        
        return lambdaQuery()
                .eq(BDynamicFormGroup::getDelFlag, 0)
                .like(StringUtils.hasText(groupName), BDynamicFormGroup::getGroupName, groupName)
                .orderByAsc(BDynamicFormGroup::getCreateTime)
                .page(page);
    }

}
