package com.ht.cloud.model.dto.meeting;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.vo.meeting.MeetingUserGroupVo;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

/**
 * 查询会议用户群组DTO
 *
 * @author Claude
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class QueryMeetingUserGroupDTO extends Page<MeetingUserGroupVo> {

    /**
     * 群组名称（模糊查询）
     */
    private String groupName;

    /**
     * 用户id（当前登录用户，后端自动填充）
     */
    private Long userId;
}
