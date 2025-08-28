package com.ht.cloud.model.dto;

import jakarta.validation.constraints.NotEmpty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class BatchRemoveDTO extends QuerySatelliteDTO {

    @NotEmpty
    private List<Long> dataIds;
}
