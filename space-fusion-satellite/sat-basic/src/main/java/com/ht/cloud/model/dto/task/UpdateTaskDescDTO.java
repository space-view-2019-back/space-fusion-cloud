package com.ht.cloud.model.dto.task;

import com.ht.cloud.model.dto.QuerySatelliteDTO;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class UpdateTaskDescDTO extends QuerySatelliteDTO {

    /**
     * 项目组成员ID
     */
    @NotNull
    private Long id;

    /**
     * 项目组成员标签
     */
    private String desc;
}
