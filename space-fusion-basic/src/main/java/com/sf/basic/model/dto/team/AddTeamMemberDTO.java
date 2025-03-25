package com.sf.basic.model.dto.team;

import com.sf.basic.model.entity.RTeamMember;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.stream.Collectors;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class AddTeamMemberDTO extends AssignPermissionDTO {

    /**
     * 项目组id，对应b_team表
     */
    private Long teamId;

    /**
     * 用户id列表
     */
    private List<Long> userList;

    /**
     * 分组ID
     */
    private Long groupId;

    public List<RTeamMember> tranEty(Long loginId) {
        return userList.stream().map(item -> new RTeamMember(teamId, item, loginId, groupId)).collect(Collectors.toList());
    }
}
