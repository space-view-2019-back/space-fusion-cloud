package com.sf.basic.service.impl;


import com.sf.basic.dao.mapper.DSysDictMapper;
import com.sf.basic.model.entity.DSysDict;
import com.sf.basic.service.IDSysDictService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author wh
 * @since 2025-03-10
 */
@Service
public class DSysDictServiceImpl extends ServiceImpl<DSysDictMapper, DSysDict> implements IDSysDictService {

    /**
     * @param labelName
     * @return
     */
    @Override
    public String getValue(String labelName) {
        return this.lambdaQuery().eq(DSysDict::getLabel, labelName).one().getValue();
    }

}
