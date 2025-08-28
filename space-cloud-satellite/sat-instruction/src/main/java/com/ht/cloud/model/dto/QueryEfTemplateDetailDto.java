package com.ht.cloud.model.dto;

import com.ht.cloud.model.enums.InstructionTemplateType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Set;

@Data
@NoArgsConstructor
public class QueryEfTemplateDetailDto {

    @NotBlank
    @Pattern(regexp = "[0-9A-Z]{4,6}")
    private String satelliteIdentify;

    private Set<Long> templateIdSet;

    private InstructionTemplateType type;

    public QueryEfTemplateDetailDto(Set<Long> templateIdSet) {
        this.templateIdSet = templateIdSet;
    }
}