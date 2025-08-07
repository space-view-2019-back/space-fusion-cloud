package com.sf.basic.model.dto.team;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class QueryTeamMemberDTO {

    /**
     * 组ID,为空的花则为第一层项目组
     */
    private Long teamId;

    /**
     * 系统ID
     */
    @NotNull
    private Long systemId;

}
