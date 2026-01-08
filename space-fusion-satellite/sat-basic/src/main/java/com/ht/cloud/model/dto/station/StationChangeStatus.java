package com.ht.cloud.model.dto.station;

import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

@Data
public class StationChangeStatus {

    @NotEmpty
    private List<Long> dataIds;

    private boolean enabled;

}
