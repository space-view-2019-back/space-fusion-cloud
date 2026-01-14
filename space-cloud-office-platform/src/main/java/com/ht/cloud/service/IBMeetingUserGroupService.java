package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.dto.meeting.QueryMeetingUserGroupDTO;
import com.ht.cloud.model.dto.meeting.SaveMeetingUserGroupDTO;
import com.ht.cloud.model.entity.BMeetingUserGroup;
import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.vo.meeting.MeetingUserGroupDetailVo;
import com.ht.cloud.model.vo.meeting.MeetingUserGroupVo;
import com.sf.core.model.bo.CommonResponse;

import java.util.List;

/**
 * <p>
 * 会议用户群组服务类
 * </p>
 *
 * @author Wh
 * @since 2026-01-14
 */
public interface IBMeetingUserGroupService extends IService<BMeetingUserGroup> {

    /**
     * 新增会议用户群组
     *
     * @param dto 新增DTO
     * @param loginUserId 当前登录用户ID
     * @return 处理结果
     */
    CommonResponse<?> addGroup(SaveMeetingUserGroupDTO dto, Long loginUserId);

    /**
     * 编辑会议用户群组
     *
     * @param dto 编辑DTO
     * @param loginUserId 当前登录用户ID
     * @return 处理结果
     */
    CommonResponse<?> editGroup(SaveMeetingUserGroupDTO dto, Long loginUserId);

    /**
     * 批量删除会议用户群组
     *
     * @param ids 群组ID列表
     * @param loginUserId 当前登录用户ID
     * @return 处理结果
     */
    CommonResponse<?> deleteGroup(List<Long> ids, Long loginUserId);

    /**
     * 查询会议用户群组详情
     *
     * @param id 群组ID
     * @return 详情信息
     */
    CommonResponse<MeetingUserGroupDetailVo> getGroupDetail(Long id);

    /**
     * 分页查询会议用户群组列表
     *
     * @param queryDto 查询条件
     * @return 分页结果
     */
    Page<MeetingUserGroupVo> listPageData(QueryMeetingUserGroupDTO queryDto);
}
