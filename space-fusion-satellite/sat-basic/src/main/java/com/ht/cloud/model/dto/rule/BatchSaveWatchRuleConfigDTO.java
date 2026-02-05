package com.ht.cloud.model.dto.rule;

import com.ht.cloud.model.dto.QuerySatelliteDTO;
import jakarta.validation.constraints.NotEmpty;
import lombok.*;

import java.util.List;

@EqualsAndHashCode(callSuper = true)
@Data
@NoArgsConstructor
@AllArgsConstructor
public class BatchSaveWatchRuleConfigDTO extends QuerySatelliteDTO {

    @NotEmpty
    private List<SaveWatchRuleConfigDTO> watchRuleConfigs;

}
