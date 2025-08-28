package com.ht.cloud.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.dao.mapper.BHtqgkclParamMapper;
import com.ht.cloud.model.dto.htqgkcl.QueryHtqgkclParamDto;
import com.ht.cloud.model.entity.BHtqgkclParam;
import com.ht.cloud.service.IBHtqgkclParamService;
import com.sf.core.utils.StrUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author wh
 * @since 2024-06-21
 */
@Service
public class BHtqgkclParamServiceImpl extends ServiceImpl<BHtqgkclParamMapper, BHtqgkclParam> implements IBHtqgkclParamService {

    @Autowired
    private BHtqgkclParamMapper htqgkclParamMapper;

    @Override
    public Page<BHtqgkclParam> listPage(QueryHtqgkclParamDto dto) {
        dto.setFileName(StrUtil.isNotBlank(dto.getFileName()) ? dto.getFileName() : null);
        return htqgkclParamMapper.listPage(dto);
    }
}
