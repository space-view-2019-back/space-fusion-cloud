package com.ht.cloud.model.dto.ld;

import com.ht.cloud.enums.LevelDictTypeEnum;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;


@Data
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class SwapLevelDictDTO {

    /**
     * 前置ID
     */
    private Long topId;

    /**
     * 交换ID
     */
    @NotNull(message = "交换ID")
    private Long swapId;

}
