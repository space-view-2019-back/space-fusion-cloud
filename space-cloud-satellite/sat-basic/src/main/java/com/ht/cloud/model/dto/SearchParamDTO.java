package com.ht.cloud.model.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class SearchParamDTO extends QuerySatelliteDTO {

    @NotBlank
    private String paramInfo;

}
