package com.ht.cloud.model.dto.tcp;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.intellij.lang.annotations.Pattern;


@Data
public class TcpConfigDTO {
    /**
     * b_satellite的ID
     */
    @NotNull
    private Long satelliteId;

    /**
     * 卫星标识(16进制)
     */
    @NotBlank
    @Pattern(value = "([0-9A-F]{2}){2,3}")
    private String satelliteCode;

}
