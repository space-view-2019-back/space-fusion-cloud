package com.ht.cloud.model.bo.unitTotal;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;


@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UnitPlanRangeDetailVo implements Serializable {

    /*大于 */
    @Builder.Default
    private int gt = -1;

    /*小于 */
    @Builder.Default
    private int lt = -1;

}
