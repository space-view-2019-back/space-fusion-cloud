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
public class ManageTeamDTO{

    /**
     * 主键
     */
    private Long id;

    /**
     * 上级ID
     */
    @NotNull
    private Long parentId;

    /**
     * 项目的名称，必须唯一且不可为空
     */
    @NotBlank
    private String name;


    public BTeam tranEty(BTeam parentTeam) {
        return BTeam.makeTeam(id, name,parentTeam);
    }
}
