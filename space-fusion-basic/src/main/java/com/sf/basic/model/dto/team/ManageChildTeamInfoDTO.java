package com.sf.basic.model.dto.team;

import com.sf.basic.model.entity.BTeam;
import com.sf.core.utils.JacksonUtil;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ManageChildTeamInfoDTO extends AssignPermissionInfoDTO {

    /**
     * 主键
     */
    private Long id;


    /**
     * 上级ID
     */
    private Long parentId;

    /**
     * 项目的名称，必须唯一且不可为空
     */
    @NotBlank
    private String name;

    /**
     * 组管理员
     */
    @NotEmpty
    private List<Long> leaderList;

    public BTeam tranEty() {
        return BTeam.makeChildTeam(id, parentId, name, JacksonUtil.toJsonString(leaderList));
    }
}
