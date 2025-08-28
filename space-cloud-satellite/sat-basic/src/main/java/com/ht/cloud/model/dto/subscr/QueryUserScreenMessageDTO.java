package com.ht.cloud.model.dto.subscr;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class QueryUserScreenMessageDTO {

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private LocalDateTime startTime;

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private LocalDateTime endTime;

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private Long userId;

    private String satelliteName;

}
