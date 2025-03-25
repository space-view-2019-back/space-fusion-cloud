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
     * 分组ID
     */
    @NotNull
    private Long groupId;

    /**
     * 组ID
     */
    @NotNull
    private Long teamId;

}
