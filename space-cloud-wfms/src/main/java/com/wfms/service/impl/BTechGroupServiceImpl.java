package com.wfms.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import com.wfms.dao.mapper.BTechGroupMapper;
import com.wfms.dto.techGroup.QueryTechGroupDTO;
import com.wfms.dto.techGroup.SaveTechGroupDTO;
import com.wfms.entity.BTechGroup;
import com.wfms.entity.BUserTechGroup;
import com.wfms.service.IBTechGroupService;
import com.wfms.service.IBUserTechGroupService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * <p>
 *  服务实现类
 * </p>
 *
 * @author Wh
 * @since 2026-03-13
 */
@Service
public class BTechGroupServiceImpl extends ServiceImpl<BTechGroupMapper, BTechGroup> implements IBTechGroupService {

    @Autowired
    private IBUserTechGroupService userTechGroupService;

    @Override
    public Page<BTechGroup> getListPage(QueryTechGroupDTO query) {
        return lambdaQuery()
                .like(StrUtil.isNotBlank(query.getTechGroup()), BTechGroup::getTechGroup, query.getTechGroup())
                .eq(BTechGroup::getDeleteFlag, Boolean.FALSE)
                .orderByDesc(BTechGroup::getCreateTime)
                .page(new Page<>(query.getCurrent(), query.getSize()));
    }

    @Override
    public List<BTechGroup> getAllList() {
        return lambdaQuery()
                .eq(BTechGroup::getDeleteFlag, Boolean.FALSE)
                .orderByAsc(BTechGroup::getTechGroup)
                .list();
    }

    @Override
    public BTechGroup saveOrUpdateTechGroup(SaveTechGroupDTO dto) {
        if (StrUtil.isBlank(dto.getTechGroup())) {
            throw new InvalidParamException("专业组名称不能为空");
        }
        Long curUserId = SpaceFusionStpUtil.getLoginId();
        LocalDateTime now = LocalDateTime.now();
        BTechGroup entity;
        if (ObjectUtil.isNotNull(dto.getId())) {
            entity = getValidById(dto.getId());
            if (ObjectUtil.isNull(entity)) {
                throw new InvalidParamException(dto.getId() + " ID错误");
            }
            entity.setTechGroup(dto.getTechGroup())
                    .setUpdateUserId(curUserId)
                    .setUpdateTime(now);
        } else {
            entity = new BTechGroup();
            entity.setTechGroup(dto.getTechGroup())
                    .setCreateUserId(curUserId)
                    .setCreateTime(now)
                    .setUpdateUserId(curUserId)
                    .setUpdateTime(now)
                    .setDeleteFlag(Boolean.FALSE);
        }
        saveOrUpdate(entity);
        return entity;
    }

    @Override
    public void removeTechGroup(Long id) {
        BTechGroup entity = getValidById(id);
        if (ObjectUtil.isNull(entity)) {
            throw new InvalidParamException(id + " ID错误");
        }

        // 查询是否存在被关联
        List<BUserTechGroup> userTechGroupList = userTechGroupService.lambdaQuery()
                .eq(BUserTechGroup::getTechGroupId, id).eq(BUserTechGroup::getDeleteFlag, Boolean.FALSE).list();
        if(CollectionUtil.isNotEmpty(userTechGroupList)){
            throw new InvalidParamException("该专业组下有用户关联，请先解除关联关系");
        }

        Long curUserId = SpaceFusionStpUtil.getLoginId();
        LocalDateTime now = LocalDateTime.now();
        lambdaUpdate()
                .eq(BTechGroup::getId, id)
                .set(BTechGroup::getDeleteFlag, Boolean.TRUE)
                .set(BTechGroup::getUpdateUserId, curUserId)
                .set(BTechGroup::getUpdateTime, now)
                .update();
    }

    @Override
    public void batchRemoveTechGroup(List<Long> ids) {
        Long curUserId = SpaceFusionStpUtil.getLoginId();
        LocalDateTime now = LocalDateTime.now();
        lambdaUpdate()
                .in(BTechGroup::getId, ids)
                .eq(BTechGroup::getDeleteFlag, Boolean.FALSE)
                .set(BTechGroup::getDeleteFlag, Boolean.TRUE)
                .set(BTechGroup::getUpdateUserId, curUserId)
                .set(BTechGroup::getUpdateTime, now)
                .update();
    }

    @Override
    public BTechGroup getValidById(Long id) {
        return lambdaQuery()
                .eq(BTechGroup::getId, id)
                .eq(BTechGroup::getDeleteFlag, Boolean.FALSE)
                .one();
    }

    @Override
    public BTechGroup getOrCreateByName(String techGroupName) {
        BTechGroup existing = lambdaQuery()
                .eq(BTechGroup::getTechGroup, techGroupName)
                .eq(BTechGroup::getDeleteFlag, Boolean.FALSE)
                .one();
        if (ObjectUtil.isNotNull(existing)) {
            return existing;
        }
        Long curUserId = SpaceFusionStpUtil.getLoginId();
        LocalDateTime now = LocalDateTime.now();
        BTechGroup newGroup = new BTechGroup();
        newGroup.setTechGroup(techGroupName)
                .setCreateUserId(curUserId)
                .setCreateTime(now)
                .setUpdateUserId(curUserId)
                .setUpdateTime(now)
                .setDeleteFlag(Boolean.FALSE);
        save(newGroup);
        return newGroup;
    }
}
