package com.sf.basic.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import com.sf.basic.model.entity.BSystem;
import com.sf.basic.dao.mapper.BSystemMapper;
import com.sf.basic.model.vo.system.SystemVo;
import com.sf.basic.service.IBSystemService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sf.core.model.vo.system.SystemApiVo;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author wh
 * @since 2025-02-20
 */
@Service
public class BSystemServiceImpl extends ServiceImpl<BSystemMapper, BSystem> implements IBSystemService {


    @Autowired
    private BSystemMapper systemMapper;

    /**
     * @param systems
     * @return
     */
    @Override
    public List<SystemVo> assignList(Set<Long> systems,boolean pubFlag) {
        if (!SpaceFusionStpUtil.isCommonUser()) {
            systems = null;
        }else if (CollectionUtil.isEmpty(systems)) {
            return new ArrayList<>();
        }
        return systemMapper.assignList(systems,pubFlag);
    }


    @Override
    public List<BSystem> queryAll() {

        return systemMapper.queryAll();
    }

    @Override
    public List<SystemVo> adminList(Set<String> adminSystemSet) {
        return systemMapper.adminList(adminSystemSet);
    }

}
