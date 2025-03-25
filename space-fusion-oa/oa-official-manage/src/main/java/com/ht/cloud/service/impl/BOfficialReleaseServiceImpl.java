package com.ht.cloud.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.dao.mapper.BOfficialReleaseMapper;
import com.ht.cloud.model.entity.BOfficialRelease;
import com.ht.cloud.service.IBOfficialReleaseService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author Wh
 * @since 2025-02-25
 */
@Service
public class BOfficialReleaseServiceImpl extends ServiceImpl<BOfficialReleaseMapper, BOfficialRelease> implements IBOfficialReleaseService {

    @Autowired
    private BOfficialReleaseMapper bofficialReleaseMapper;


    /**
     * @return
     */
    @Override
    public List<BOfficialRelease> selectVoList() {
        return bofficialReleaseMapper.selectVoList();
    }
}
