package com.ht.cloud.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.model.dto.rag.QueryBRagDatasetFileAccessApplyUserDTO;
import com.ht.cloud.model.dto.rag.SaveBRagDatasetFileAccessApplyUserDTO;
import com.ht.cloud.model.entity.BRagDatasetFileAccessApplyUser;
import com.ht.cloud.dao.mapper.BRagDatasetFileAccessApplyUserMapper;
import com.ht.cloud.model.vo.rag.BRagDatasetFileAccessApplyUserVo;
import com.ht.cloud.service.IBRagDatasetFileAccessApplyUserService;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * <p>
 * 知识库文件可访问性审批部门负责人表 服务实现类
 * </p>
 *
 * @author Wh
 * @since 2026-04-09
 */
@Service
public class BRagDatasetFileAccessApplyUserServiceImpl extends ServiceImpl<BRagDatasetFileAccessApplyUserMapper, BRagDatasetFileAccessApplyUser> implements IBRagDatasetFileAccessApplyUserService {

    @Override
    public Page<BRagDatasetFileAccessApplyUserVo> getListPage(QueryBRagDatasetFileAccessApplyUserDTO query) {
        Page<BRagDatasetFileAccessApplyUser> page = lambdaQuery()
                .eq(ObjectUtil.isNotNull(query.getDeptId()), BRagDatasetFileAccessApplyUser::getDeptId, query.getDeptId())
                .orderByDesc(BRagDatasetFileAccessApplyUser::getCreateTime)
                .page(new Page<>(query.getCurrent(), query.getSize()));

        // 转换为VO
        Page<BRagDatasetFileAccessApplyUserVo> voPage = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        List<BRagDatasetFileAccessApplyUserVo> voList = page.getRecords().stream()
                .map(BRagDatasetFileAccessApplyUserVo::convertFromEntity)
                .collect(Collectors.toList());
        voPage.setRecords(voList);
        return voPage;
    }

    @Override
    public BRagDatasetFileAccessApplyUser saveOrUpdateRagDatasetFileAccessApplyUser(SaveBRagDatasetFileAccessApplyUserDTO dto) {
        Long curUserId = SpaceFusionStpUtil.getLoginId();
        LocalDateTime now = LocalDateTime.now();

        // 校验deptId唯一性（同一个deptId在数据库中唯一）
        long deptCount = lambdaQuery()
                .eq(BRagDatasetFileAccessApplyUser::getDeptId, dto.getDeptId())
                .ne(ObjectUtil.isNotNull(dto.getId()), BRagDatasetFileAccessApplyUser::getId, dto.getId())
                .count();
        if (deptCount > 0) {
            throw new InvalidParamException("部门ID「" + dto.getDeptId() + "」已存在配置，不允许重复");
        }

        // 转换userList为JSON字符串存储
        String userIds = convertUserListToJson(dto.getUserList());

        BRagDatasetFileAccessApplyUser entity;
        if (ObjectUtil.isNotNull(dto.getId())) {
            // 修改
            entity = getById(dto.getId());
            if (ObjectUtil.isNull(entity)) {
                throw new InvalidParamException(dto.getId() + " ID错误");
            }
            entity.setUserIds(userIds)
                    .setDeptId(dto.getDeptId())
                    .setUpdateUserId(curUserId)
                    .setUpdateTime(now);
        } else {
            // 新增
            entity = new BRagDatasetFileAccessApplyUser();
            entity.setUserIds(userIds)
                    .setDeptId(dto.getDeptId())
                    .setCreateUserId(curUserId)
                    .setCreateTime(now)
                    .setUpdateUserId(curUserId)
                    .setUpdateTime(now);
        }
        saveOrUpdate(entity);
        return entity;
    }

    @Override
    public void removeRagDatasetFileAccessApplyUser(Long id) {
        BRagDatasetFileAccessApplyUser entity = getById(id);
        if (ObjectUtil.isNull(entity)) {
            throw new InvalidParamException(id + " ID错误");
        }
        removeById(id);
    }

    @Override
    public void batchRemoveRagDatasetFileAccessApplyUser(List<Long> ids) {
        if (CollectionUtil.isEmpty(ids)) {
            throw new InvalidParamException("ID列表不能为空");
        }
        removeByIds(ids);
    }

    /**
     * 将List<Long>转换为JSON字符串存储
     *
     * @param userList 用户ID列表
     * @return JSON字符串
     */
    private String convertUserListToJson(List<Long> userList) {
        if (CollectionUtil.isNotEmpty(userList)) {
            // 转换成String List
            return JacksonUtil.toJsonString(userList.stream()
                    .map(String::valueOf)
                    .collect(Collectors.toList()));
        } else {
            return JacksonUtil.toJsonString(new ArrayList<>());
        }
    }
}