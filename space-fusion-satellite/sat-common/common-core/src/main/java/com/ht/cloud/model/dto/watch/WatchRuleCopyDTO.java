package com.ht.cloud.model.dto.watch;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
public class WatchRuleCopyDTO {

    /**
     * 卫星ID
     */
    @NotNull
    private Long  satelliteId;

    /**
     * 卫星ID列表
     */
    @NotEmpty
    private List<Long>  satelliteIdList;

}