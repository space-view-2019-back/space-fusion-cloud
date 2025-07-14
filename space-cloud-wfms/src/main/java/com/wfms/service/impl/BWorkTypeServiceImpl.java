package com.wfms.service.impl;

import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.wfms.dao.mapper.BWorkTypeMapper;
import com.wfms.dto.work.WorkTypeDTO;
import com.wfms.entity.BWorkType;
import com.wfms.service.IBWorkTypeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author wh
 * @since 2024-02-27
 */
@Service
public class BWorkTypeServiceImpl extends ServiceImpl<BWorkTypeMapper, BWorkType> implements IBWorkTypeService {

    @Autowired
    private BWorkTypeMapper workTypeMapper;

    @Override
    public Integer calcSort(WorkTypeDTO dto) {
        Integer sort = workTypeMapper.calcSort(dto);
        return ObjectUtil.isNotNull(sort) ? sort + 1 : 1;
    }

    @Override
    public List<BWorkType> getModelProject(String modelProject) {
        return workTypeMapper.getModelProject(modelProject);
    }

    @Override
    public List<BWorkType> getShowType(Long userID, String modelProject) {
        return workTypeMapper.getShowType(userID, modelProject);
    }

    @Override
    public void updateLevelSort(BWorkType swapEntity, Integer oldSort, boolean hasTopNode, boolean moveUp) {
        workTypeMapper.updateLevelSort(swapEntity, oldSort, hasTopNode, moveUp);
    }

    @Override
    public List<BWorkType> getPathWorkType(Set<Long> workTimeIds) {
        return workTypeMapper.getPathWorkType(workTimeIds);
    }

    @Override
    public List<Long> queryDetailNodes(Long id) {
        return workTypeMapper.queryDetailNodes(id);
    }
}
