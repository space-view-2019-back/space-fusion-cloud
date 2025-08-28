package com.ht.cloud.model.vo.param;

import com.ht.cloud.model.entity.BPackage;
import com.ht.cloud.model.entity.BParam;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class SearchParamVo {

    /**
     * 包信息
     */
    private String packageInfo;

    /**
     * 包ID
     */
    private Long packageId;

    /**
     * 参数信息
     */
    private String paramInfo;

    /**
     * 参数ID
     */
    private Long paramId;

    public SearchParamVo(BPackage bPackage, BParam param) {
        this.packageInfo = bPackage.showCode();
        this.packageId = bPackage.getId();
        this.paramInfo = param.showCode();
        this.paramId = param.getId();
    }

}
