package com.ht.cloud.model.bo;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class FfpConfigEntity {

    /**
     * 扫描路径
     */
    @NotBlank
    private String source;
    /**
     * 备份路径
     */
    @NotBlank
    private String target;
}
