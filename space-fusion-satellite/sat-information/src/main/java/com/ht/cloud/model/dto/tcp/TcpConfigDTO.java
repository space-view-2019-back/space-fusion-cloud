package com.ht.cloud.model.dto.tcp;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.intellij.lang.annotations.Pattern;

@Schema(description = "TCP配置DTO")
@Data
public class TcpConfigDTO {
    /**
     * b_satellite的ID
     */
    @Schema(description = "卫星ID", required = true)
    @NotNull
    private Long satelliteId;

    /**
     * 卫星标识(16进制)
     */
    @Schema(description = "卫星标识(16进制，4-6位)", required = true, example = "0102")
    @NotBlank
    @Pattern(value = "([0-9A-F]{2}){2,3}")
    private String satelliteCode;

}
