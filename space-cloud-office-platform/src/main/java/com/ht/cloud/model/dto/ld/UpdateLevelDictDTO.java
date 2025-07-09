package com.ht.cloud.model.dto.ld;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class UpdateLevelDictDTO {

    /**
     * ID
     */
    @NotNull
    private Long id;

    /**
     * 名称
     */
    @NotBlank
    private String name;

    /**
     * 描述
     */
    private String description;
}
