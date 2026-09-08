package com.ht.cloud.model.dto.param;

import com.ht.cloud.model.dto.QuerySatelliteDTO;
import com.ht.cloud.model.entity.RUserSubscribeGroup;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@Schema(description = "按参数查询判读规则请求参数")
public class QueryParamWatchRuleDTO extends QuerySatelliteDTO {

    @NotEmpty
    @Schema(description = "参数ID集合", requiredMode = Schema.RequiredMode.REQUIRED)
    private List<Long> paramIds;

}
