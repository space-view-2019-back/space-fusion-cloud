package com.ht.cloud.model.dto.rule;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TransExpDto {

    private Long satelliteId;

    @NotBlank(message = "表达式必填")
    private String exp;

}
