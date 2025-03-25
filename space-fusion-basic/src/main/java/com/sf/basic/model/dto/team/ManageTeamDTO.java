package com.sf.basic.model.dto.team;

import com.sf.basic.model.entity.BTeam;
import com.sf.core.utils.JacksonUtil;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ManageTeamDTO extends AssignPermissionDTO {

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
     * 项目关联的卫星ID，使用JSON格式存储多个卫星ID，对应b_satellite表
     */
    // @NotEmpty
    private List<Long> satelliteList;

    /**
     * 组管理员
     */
    @NotEmpty
    private List<Long> leaderList;

    /**
     * 系统ID
     */
    @NotNull
    private Long systemId;

    public BTeam tranEty() {
        BTeam team = BTeam.makeTeam(id, name, JacksonUtil.toJsonString(satelliteList), JacksonUtil.toJsonString(leaderList));
        team.setSystemId(systemId);
        return team;
    }
}
