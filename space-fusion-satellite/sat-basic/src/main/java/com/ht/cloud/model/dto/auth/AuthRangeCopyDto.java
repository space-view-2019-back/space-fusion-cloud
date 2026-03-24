package com.ht.cloud.model.dto.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Data
public class AuthRangeCopyDto{

    /**
     * id
     */
    @NotNull
    private Long id;


    /**
     * 授权名称
     */
    @NotBlank
    private String authName;
    /**
     * 卫星ID
     */

    @NotEmpty
    protected List<Long> tarSatelliteIds;

}
