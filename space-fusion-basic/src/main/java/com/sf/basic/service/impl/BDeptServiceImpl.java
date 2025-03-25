package com.sf.basic.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sf.basic.dao.mapper.BDeptMapper;
import com.sf.basic.model.entity.BDept;
import com.sf.basic.service.IBDeptService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author JiaChengLai
 * @since 2024-10-15
 */
@Service
public class BDeptServiceImpl extends ServiceImpl<BDeptMapper, BDept> implements IBDeptService {

    @Autowired
    private BDeptMapper bDeptMapper;

    /**
     * @param updateDepts
     */
    @Override
    public void batchUpdateDept(List<BDept> updateDepts) {
        bDeptMapper.batchUpdateDept(updateDepts);
    }
}
