package com.sf.basic.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import com.sf.basic.model.entity.RUserDept;
import com.sf.basic.dao.mapper.RUserDeptMapper;
import com.sf.basic.service.IRUserDeptService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sf.core.model.vo.user.SysUserDeptVO;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * <p>
 *  服务实现类
 * </p>
 *
 * @author Wh
 * @since 2025-08-14
 */
@Service
public class RUserDeptServiceImpl extends ServiceImpl<RUserDeptMapper, RUserDept> implements IRUserDeptService {

    @Override
    public List<SysUserDeptVO> getUserListDept(List<Long> userIdList) {
        if(CollectionUtil.isEmpty(userIdList)){
            return new ArrayList<>();
        }
        return baseMapper.getUserListDept(userIdList);
    }
}
