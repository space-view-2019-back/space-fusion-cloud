package com.ht.cloud.model.dto.ins;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class BatchRemoveInsDTO {


    @NotNull(message = "卫星ID不能为空")
    private Long satelliteId;

    /**
     * 指令内容
     */
    @NotEmpty(message = "指令Id不能为空")
    private List<Long> dataList;

}
