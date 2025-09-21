package com.wfms.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.wfms.enums.EnumTypeEnum;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotNull;

@Data
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class QueryEnumTO {

    /**
     * 类型必
     */
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @NotNull(message = "类型必填")
    private EnumTypeEnum type;

}
