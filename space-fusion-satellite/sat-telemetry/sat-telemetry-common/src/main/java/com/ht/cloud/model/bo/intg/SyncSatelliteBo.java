package com.ht.cloud.model.bo.intg;

import com.ht.cloud.model.enums.SyncTypeEnum;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Data
public class SyncSatelliteBo {
    /**
     * 卫星英文名（双方保持一致）
     */
    @NotBlank
    private String satelliteName;

    /**
     * 需要同步的遥测包
     */
    @NotEmpty
    private List<SyncPackageBo> packageList;

    /**
     * 是否需要同步星下遥测包
     */
    @NotNull
    private SyncTypeEnum syncType;

    @NotBlank
    private String aesKey = "";

}
