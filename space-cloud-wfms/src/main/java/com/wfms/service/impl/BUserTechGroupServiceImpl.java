package com.wfms.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import com.wfms.dao.mapper.BUserTechGroupMapper;
import com.wfms.dto.userTechGroup.BatchDeleteDTO;
import com.wfms.dto.userTechGroup.BatchUpdateTechGroupDTO;
import com.wfms.dto.userTechGroup.QueryUserTechGroupDTO;
import com.wfms.dto.userTechGroup.SaveUserTechGroupDTO;
import com.wfms.entity.BUserTechGroup;
import com.wfms.service.IBUserTechGroupService;
import com.wfms.vo.userTechGroup.UserTechGroupVo;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * <p>
 * 用户专业组配置表 服务实现类
 * </p>
 *
 * @author Wh
 * @since 2026-02-26
 */
@Service
public class BUserTechGroupServiceImpl extends ServiceImpl<BUserTechGroupMapper, BUserTechGroup> implements IBUserTechGroupService {

    @Override
    public Page<UserTechGroupVo> getListPage(QueryUserTechGroupDTO query) {
        Page<BUserTechGroup> page = lambdaQuery()
                .eq(ObjectUtil.isNotNull(query.getUserId()), BUserTechGroup::getUserId, query.getUserId())
                .like(ObjectUtil.isNotEmpty(query.getTechGroup()), BUserTechGroup::getTechGroup, query.getTechGroup())
                .eq(BUserTechGroup::getDeleteFlag, false)
                .orderByDesc(BUserTechGroup::getCreateTime)
                .page(new Page<>(query.getCurrent(), query.getSize()));

        Page<UserTechGroupVo> voPage = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        List<UserTechGroupVo> voList = page.getRecords().stream().map(item -> {
            UserTechGroupVo vo = new UserTechGroupVo();
            BeanUtil.copyProperties(item, vo);
            return vo;
        }).collect(Collectors.toList());
        voPage.setRecords(voList);
        return voPage;
    }

    @Override
    public UserTechGroupVo saveOrUpdateUserTechGroup(SaveUserTechGroupDTO dto) {
        Long curUserId = SpaceFusionStpUtil.getLoginId();
        LocalDateTime now = LocalDateTime.now();
        BUserTechGroup entity;

        if (ObjectUtil.isNotNull(dto.getId())) {
            entity = getById(dto.getId());
            if (ObjectUtil.isEmpty(entity)) {
                throw new InvalidParamException(dto.getId() + "ID错误");
            }
            entity.setUserId(dto.getUserId())
                    .setTechGroup(dto.getTechGroup())
                    .setUpdateUserId(curUserId)
                    .setUpdateTime(now);
        } else {
            entity = new BUserTechGroup();
            entity.setUserId(dto.getUserId())
                    .setTechGroup(dto.getTechGroup())
                    .setCreateUserId(curUserId)
                    .setCreateTime(now)
                    .setUpdateUserId(curUserId)
                    .setUpdateTime(now)
                    .setDeleteFlag(false);
        }

        boolean saveOrUpdate = saveOrUpdate(entity);
        if (!saveOrUpdate) {
            throw new InvalidParamException("保存失败");
        }

        UserTechGroupVo vo = new UserTechGroupVo();
        BeanUtil.copyProperties(entity, vo);
        return vo;
    }

    @Override
    public void batchUpdateTechGroup(BatchUpdateTechGroupDTO dto) {
        Long curUserId = SpaceFusionStpUtil.getLoginId();
        LocalDateTime now = LocalDateTime.now();
        boolean update = lambdaUpdate()
                .in(BUserTechGroup::getId, dto.getIds())
                .eq(BUserTechGroup::getDeleteFlag, false)
                .set(BUserTechGroup::getTechGroup, dto.getTechGroup())
                .set(BUserTechGroup::getUpdateUserId, curUserId)
                .set(BUserTechGroup::getUpdateTime, now)
                .update();
        if (!update) {
            throw new InvalidParamException("修改失败");
        }
    }

    @Override
    public void removeUserTechGroup(Long id) {
        Long curUserId = SpaceFusionStpUtil.getLoginId();
        LocalDateTime now = LocalDateTime.now();
        boolean delete = lambdaUpdate()
                .eq(BUserTechGroup::getId, id)
                .set(BUserTechGroup::getDeleteFlag, true)
                .set(BUserTechGroup::getUpdateUserId, curUserId)
                .set(BUserTechGroup::getUpdateTime, now)
                .update();
        if (!delete) {
            throw new InvalidParamException("删除失败");
        }
    }

    @Override
    public void batchRemoveUserTechGroup(BatchDeleteDTO dto) {
        Long curUserId = SpaceFusionStpUtil.getLoginId();
        LocalDateTime now = LocalDateTime.now();
        boolean delete = lambdaUpdate()
                .in(BUserTechGroup::getId, dto.getIds())
                .set(BUserTechGroup::getDeleteFlag, true)
                .set(BUserTechGroup::getUpdateUserId, curUserId)
                .set(BUserTechGroup::getUpdateTime, now)
                .update();
        if (!delete) {
            throw new InvalidParamException("删除失败");
        }
    }
}
