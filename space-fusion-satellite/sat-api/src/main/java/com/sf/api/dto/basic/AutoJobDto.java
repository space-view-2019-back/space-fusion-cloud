package com.sf.api.dto.basic;

import lombok.*;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(callSuper = false)
public class AutoJobDto {

    private Long curUserId;

    private List<Long> telemetryIds;

    @Builder.Default
    private boolean remove = false;
}
