package com.ht.cloud.model.vo;

import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class TmInsertInsVo {


    @NotNull
    private Long satelliteId;

    @NotNull
    private Long providerId;

    @NotNull
    private InsertInsCustomBlockVo blockVo;

}
