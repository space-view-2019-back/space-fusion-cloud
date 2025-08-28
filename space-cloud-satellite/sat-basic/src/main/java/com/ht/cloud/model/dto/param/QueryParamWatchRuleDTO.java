package com.ht.cloud.model.dto.param;

import com.ht.cloud.model.dto.QuerySatelliteDTO;
import com.ht.cloud.model.entity.RUserSubscribeGroup;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
public class QueryParamWatchRuleDTO extends QuerySatelliteDTO {

    @NotEmpty
    private List<Long> paramIds;

}
