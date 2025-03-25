package com.sf.basic.model.dto.team;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class QueryMemberListDTO {
    /**
     * 卫星ID
     */

    @NotNull
    private Long satelliteId;

    /**
     * 系统ID
     */
    @NotNull
    private Long systemId;
}
