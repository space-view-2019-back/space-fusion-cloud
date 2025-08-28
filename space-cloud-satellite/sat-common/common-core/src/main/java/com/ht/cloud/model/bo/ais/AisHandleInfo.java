package com.ht.cloud.model.bo.ais;

import com.ht.cloud.model.enums.AisSourceEnum;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class AisHandleInfo {

    private AisExtractConfig aisExtractConfig;

    private String dataPath;

    private AisSourceEnum sourceType;

    /**
     * 在 通知到AIS解析的时候传
     */
    private Long historyId;

    public AisHandleInfo(AisExtractConfig aisExtractConfig, String dataPath, AisSourceEnum sourceType) {
        this.aisExtractConfig = aisExtractConfig;
        this.dataPath = dataPath;
        this.sourceType = sourceType;
    }

    public static AisHandleInfo makeObs(AisExtractConfig aisExtractConfig, String dataPath, AisSourceEnum sourceType) {
        return new AisHandleInfo(aisExtractConfig, dataPath, sourceType);
    }

    public static AisHandleInfo makeLocal(AisExtractConfig aisExtractConfig, String dataPath) {
        return new AisHandleInfo(aisExtractConfig, dataPath, AisSourceEnum.DATA_FIX);
    }

}
