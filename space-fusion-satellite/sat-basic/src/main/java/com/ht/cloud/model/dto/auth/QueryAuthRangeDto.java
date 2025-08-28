package com.ht.cloud.model.dto.auth;

import com.ht.cloud.model.dto.QuerySatelliteDTO;
import com.ht.cloud.model.enums.AuthTypeEnum;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class QueryAuthRangeDto extends QuerySatelliteDTO {

    /**
     * 授权类型
     */
    @NotNull
    private AuthTypeEnum authType;

}
