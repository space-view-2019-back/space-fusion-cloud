package com.ht.cloud.model.bo;


import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class CxwPushDetailConfig {

    @NotNull
    private Long satelliteId;

    @NotBlank
    private String satName;

    @NotNull
    private Integer day;

    @NotNull
    private Integer count;

    private boolean enable;


}
