package com.sf.basic.model.dto.team;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class AssignTeamPermissionInfoDTO extends AssignPermissionInfoDTO {

    /**
     *  项目组ID
     */
    private Long teamId;
}
