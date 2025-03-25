package com.sf.basic.model.dto.team;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class UpdateMemberTagDTO {

    /**
     * 项目组成员ID
     */
    @NotNull
    private Long id;

    /**
     * 项目组成员标签
     */
    private String tags;
}
