package com.sf.schedule.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.sf.schedule.model.entity.BDynamicFormGroup;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * <p>
 * 动态表单分组字典表 服务类
 * </p>
 *
 * @author Wh
 * @since 2025-09-15
 */
public interface IBDynamicFormGroupService extends IService<BDynamicFormGroup> {

    /**
     * 分页查询分组列表
     *
     * @param pageNum 页码
     * @param pageSize 页大小
     * @param groupName 分组名称（模糊查询）
     * @return 分页结果
     */
    IPage<BDynamicFormGroup> queryGroupPage(Integer pageNum, Integer pageSize, String groupName);

}
