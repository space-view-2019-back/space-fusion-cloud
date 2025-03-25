package com.sf.basic.model.dto.team;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class AssignTamMemberPermissionDTO extends AssignPermissionDTO {

    /**
     * 项目组id，对应b_team表
     */
    private Long teamId;

    /**
     * 用户id
     */
    private Long userId;

    /**
     * 分组ID
     */
    private Long groupId;

}
