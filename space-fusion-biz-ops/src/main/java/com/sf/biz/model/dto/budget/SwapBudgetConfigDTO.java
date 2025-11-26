package com.sf.biz.model.dto.budget;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;


@Data
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class SwapBudgetConfigDTO {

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
