package com.ht.cloud.model.dto.auth;

import com.ht.cloud.model.dto.QuerySatelliteDTO;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class MoveAuthRangeDto extends QuerySatelliteDTO {

    /**
     * id
     */
    @NotNull
    private Long id;

}
