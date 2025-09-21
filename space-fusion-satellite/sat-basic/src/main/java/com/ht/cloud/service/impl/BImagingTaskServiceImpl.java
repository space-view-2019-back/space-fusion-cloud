package com.ht.cloud.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.dao.mapper.BImagingTaskMapper;
import com.ht.cloud.model.entity.BImagingTask;
import com.ht.cloud.service.IBImagingTaskService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author JiachengLai
 * @since 2021-09-16
 */
@Service
public class BImagingTaskServiceImpl extends ServiceImpl<BImagingTaskMapper, BImagingTask> implements IBImagingTaskService {

    @Autowired
    private BImagingTaskMapper imagingTaskMapper;

    @Override
    public IPage<BImagingTask> listPaging(Page<BImagingTask> page, LambdaQueryWrapper<BImagingTask> wrapper) {
        return this.imagingTaskMapper.listPaging(page, wrapper);
    }

    @Override
    public Boolean updateCompletely(BImagingTask task) {
        this.removeById(task.getId());
        return this.save(task);
    }
}
