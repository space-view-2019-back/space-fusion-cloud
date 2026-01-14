package com.ht.cloud.dao.mapper;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.dto.meeting.QueryMeetingUserGroupDTO;
import com.ht.cloud.model.entity.BMeetingUserGroup;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ht.cloud.model.vo.meeting.MeetingUserGroupVo;
import org.apache.ibatis.annotations.Param;

/**
 * <p>
 * 会议用户群组 Mapper 接口
 * </p>
 *
 * @author Wh
 * @since 2026-01-14
 */
public interface BMeetingUserGroupMapper extends BaseMapper<BMeetingUserGroup> {

    /**
     * 分页查询会议用户群组
     *
     * @param page 分页参数
     * @param queryDto 查询条件
     * @return 分页结果
     */
    Page<MeetingUserGroupVo> listPageData(Page<MeetingUserGroupVo> page, @Param("queryDto") QueryMeetingUserGroupDTO queryDto);
}
