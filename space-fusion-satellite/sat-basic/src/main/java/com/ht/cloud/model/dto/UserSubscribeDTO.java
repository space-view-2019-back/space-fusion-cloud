package com.ht.cloud.model.dto;

import com.ht.cloud.model.entity.RUserSubscribeGroup;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
public class UserSubscribeDTO {

    @NotNull
    private Long satelliteId;

    @NotNull
    private Long paramId;

    private List<RUserSubscribeGroup> groupInfo;

}
