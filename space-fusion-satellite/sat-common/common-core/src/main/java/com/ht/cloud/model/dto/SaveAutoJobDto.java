package com.ht.cloud.model.dto;

import com.ht.cloud.model.entity.BTelemetryPlan;
import lombok.*;

import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(callSuper = false)
public class SaveAutoJobDto {

    private Long curUserId;

    private Map<Long, List<BTelemetryPlan>> planDataMap;

    @Builder.Default
    private boolean remove = false;
}
