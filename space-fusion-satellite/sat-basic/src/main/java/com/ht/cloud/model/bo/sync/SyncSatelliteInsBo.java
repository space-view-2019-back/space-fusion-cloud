package com.ht.cloud.model.bo.sync;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
public class SyncSatelliteInsBo {
    /**
     * 卫星英文名（双方保持一致）
     */
    @NotBlank
    private String satelliteName;

    /**
     * 需要同步的遥测包
     */
    @NotEmpty
    private List<SyncInsGroupBo> insGroupList;

    @NotBlank
    private String aesKey = "";

}
