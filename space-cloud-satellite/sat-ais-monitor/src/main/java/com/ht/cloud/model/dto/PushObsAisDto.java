package com.ht.cloud.model.dto;

import com.ht.cloud.model.enums.AisSourceEnum;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PushObsAisDto {

    @NotBlank
    private String path;

    @NotNull
    private AisSourceEnum sourceType;

}
