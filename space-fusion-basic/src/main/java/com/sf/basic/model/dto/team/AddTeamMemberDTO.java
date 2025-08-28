package com.sf.basic.model.dto.team;

import com.sf.basic.model.entity.BTeam;
import com.sf.basic.model.entity.RTeamMember;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.stream.Collectors;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class AddTeamMemberDTO{

    /**
     * 项目组id，对应b_team表
     */
    @NotNull
    private Long teamId;

    /**
     *  授权信息
     */
    @NotNull
    private AssignRangeInfoDTO assignRangeInfo;

    public List<RTeamMember> tranEty(Long loginId, BTeam team) {
        return  assignRangeInfo.getDataIds().stream().map(refId -> new RTeamMember(team, refId, loginId, assignRangeInfo.isUser())).collect(Collectors.toList());
    }
}
