package com.sf.basic.model.dto.team;

import jakarta.validation.constraints.NotEmpty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class AssignTamMemberPermissionInfoDTO extends AssignPermissionInfoDTO {


    /**
     * 项目组用户id
     */
    @NotEmpty
    private List<Long> teamMemberIds;

}
