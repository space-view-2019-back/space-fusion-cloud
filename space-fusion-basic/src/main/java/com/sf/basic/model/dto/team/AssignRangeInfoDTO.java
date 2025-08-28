package com.sf.basic.model.dto.team;

import jakarta.validation.constraints.NotEmpty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 授权范围
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AssignRangeInfoDTO {

    /**
     * 数据ID user=true 就是用户id, user=false 就是部门id
     */
    @NotEmpty
    private List<Long> dataIds;

    /**
     * 是否为用户成员
     */
    private boolean user;

}