package com.ht.cloud.model.dto.satellite;

import jakarta.validation.constraints.NotEmpty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class QuerySatelliteListDTO {

    @NotEmpty
    private List<Long> dataIds;
}
