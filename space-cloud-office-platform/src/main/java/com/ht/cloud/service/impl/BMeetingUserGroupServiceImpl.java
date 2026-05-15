package com.ht.cloud.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollectionUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.dto.meeting.QueryMeetingUserGroupDTO;
import com.ht.cloud.model.dto.meeting.SaveMeetingUserGroupDTO;
import com.ht.cloud.model.entity.BMeetingUserGroup;
import com.ht.cloud.dao.mapper.BMeetingUserGroupMapper;
import com.ht.cloud.model.vo.meeting.MeetingUserGroupDetailVo;
import com.ht.cloud.model.vo.meeting.MeetingUserGroupVo;
import com.ht.cloud.service.IBMeetingUserGroupService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.utils.JacksonUtil;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * <p>
 * 会议用户群组服务实现类
 * </p>
 *
 * @author Wh
 * @since 2026-01-14
 */
@Service
public class BMeetingUserGroupServiceImpl extends ServiceImpl<BMeetingUserGroupMapper, BMeetingUserGroup> implements IBMeetingUserGroupService {

    @Override
    public CommonResponse<?> addGroup(SaveMeetingUserGroupDTO dto, Long loginUserId) {
        // 构建实体对象
        BMeetingUserGroup entity = new BMeetingUserGroup();
        entity.setGroupName(dto.getGroupName());
        entity.setGroupUserIds(dto.getGroupUserIds());
        entity.setViewType(dto.getViewType());
        entity.setUserId(loginUserId);
        entity.setCreateBy(loginUserId);
        entity.setCreateAt(LocalDateTime.now());

        // 保存
        try {
            boolean success = this.save(entity);
            if (success) {
                return CommonResponse.success("新增成功");
            }
        }  catch (DuplicateKeyException e){
            throw new InvalidParamException("保存失败，请确保用户当前组名和其他组名不冲突！", e);
        } catch (DataIntegrityViolationException e) {
            throw new InvalidParamException("保存失败，请确保用户当前组名和其他组名不冲突！", e);
        } catch (Exception e) {
            throw new InvalidParamException("保存会议异常，请联系管理员！", e);
        }
        return CommonResponse.error("新增失败");
    }

    @Override
    public CommonResponse<?> editGroup(SaveMeetingUserGroupDTO dto, Long loginUserId) {
        if (Objects.isNull(dto.getId())) {
            return CommonResponse.validateError("id不能为空");
        }

        // 查询原记录
        BMeetingUserGroup entity = this.getById(dto.getId());
        if (Objects.isNull(entity)) {
            return CommonResponse.error("记录不存在");
        }

        // 校验权限：只能编辑自己创建的群组
        if (!entity.getUserId().equals(loginUserId)) {
            return CommonResponse.error("无权限编辑此群组");
        }

        // 更新字段
        entity.setGroupName(dto.getGroupName());
        entity.setGroupUserIds(dto.getGroupUserIds());
        entity.setViewType(dto.getViewType());
        entity.setUpdateBy(loginUserId);
        entity.setUpdateAt(LocalDateTime.now());

        // 保存
        try {
            boolean success = this.updateById(entity);
            if (success) {
                return CommonResponse.success("编辑成功");
            }
        }  catch (DuplicateKeyException e){
            throw new InvalidParamException("保存失败，请确保用户当前组名和其他组名不冲突！", e);
        } catch (DataIntegrityViolationException e) {
            throw new InvalidParamException("保存失败，请确保用户当前组名和其他组名不冲突！", e);
        } catch (Exception e) {
            throw new InvalidParamException("保存会议异常，请联系管理员！", e);
        }
        return CommonResponse.error("编辑失败");
    }

    @Override
    public CommonResponse<?> deleteGroup(List<Long> ids, Long loginUserId) {
        if (Objects.isNull(ids) || ids.isEmpty()) {
            return CommonResponse.validateError("请选择要删除的群组");
        }

        // 查询所有待删除的记录
        List<BMeetingUserGroup> entities = this.lambdaQuery()
                .in(BMeetingUserGroup::getId, ids)
                .list();

        if (entities.isEmpty()) {
            return CommonResponse.error("未找到要删除的记录");
        }

        // 校验权限：只能删除自己创建的群组
        List<Long> invalidIds = new ArrayList<>();
        for (BMeetingUserGroup entity : entities) {
            if (!entity.getUserId().equals(loginUserId)) {
                invalidIds.add(entity.getId());
            }
        }

        if (!invalidIds.isEmpty()) {
            return CommonResponse.error("部分群组无权限删除，ID: " + invalidIds);
        }

        // 批量删除
        boolean success = this.removeByIds(ids);
        if (success) {
            return CommonResponse.success("删除成功");
        }
        return CommonResponse.error("删除失败");
    }

    @Override
    public CommonResponse<MeetingUserGroupDetailVo> getGroupDetail(Long id) {
        if (Objects.isNull(id)) {
            return CommonResponse.validateError("id不能为空");
        }

        BMeetingUserGroup entity = this.getById(id);
        if (Objects.isNull(entity)) {
            return CommonResponse.error("记录不存在");
        }

        // 转换为VO
        MeetingUserGroupDetailVo vo = new MeetingUserGroupDetailVo();
        BeanUtil.copyProperties(entity, vo);

        return CommonResponse.success(vo);
    }

    @Override
    public Page<MeetingUserGroupVo> listPageData(QueryMeetingUserGroupDTO queryDto) {
        
        // 调用Mapper的分页查询方法
        Page<MeetingUserGroupVo> meetingUserGroupVoPage = baseMapper.listPageData(queryDto);
        List<MeetingUserGroupVo> records = meetingUserGroupVoPage.getRecords();
        if(CollectionUtil.isEmpty(records)){
            return meetingUserGroupVoPage;
        }
        records.forEach(vo -> vo.setGroupUserIdList(JacksonUtil.jsonToList(vo.getGroupUserIds(), Long.class)));
        return meetingUserGroupVoPage;
    }
}
