package com.wfms.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.wfms.dto.techGroup.QueryTechGroupDTO;
import com.wfms.dto.techGroup.SaveTechGroupDTO;
import com.wfms.entity.BTechGroup;

import java.util.List;

/**
 * <p>
 *  服务类
 * </p>
 *
 * @author Wh
 * @since 2026-03-13
 */
public interface IBTechGroupService extends IService<BTechGroup> {

    /**
     * 分页查询（仅返回未删除记录）
     */
    Page<BTechGroup> getListPage(QueryTechGroupDTO query);

    /**
     * 获取所有未删除的专业组（用于下拉列表等）
     */
    List<BTechGroup> getAllList();

    /**
     * 新增/修改专业组
     */
    BTechGroup saveOrUpdateTechGroup(SaveTechGroupDTO dto);

    /**
     * 逻辑删除单条
     */
    void removeTechGroup(Long id);

    /**
     * 批量逻辑删除
     */
    void batchRemoveTechGroup(List<Long> ids);

    /**
     * 根据ID查询未删除的专业组（不存在或已删除则返回 null）
     */
    BTechGroup getValidById(Long id);

    /**
     * 根据专业组名称获取未删除记录，不存在时自动新建并返回
     */
    BTechGroup getOrCreateByName(String techGroupName);
}
