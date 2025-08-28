package com.ht.cloud.model.vo.param;

import com.ht.cloud.model.entity.BParam;
import com.ht.cloud.model.entity.BParamData;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
public class PackageParamVo {

    /**
     * 参数代号
     */
    private String paraCode;

    /**
     * 参数名
     */
    private String paraName;


    /**
     * 源码值
     */
    private String rawValue;

    /**
     * 工程值
     */
    private String paramValue;

    /**
     * 下标列表
     */
    private List<Integer> idxList;

    public PackageParamVo(String paraCode, String paraName, String rawValue, String paramValue, List<Integer> idxList) {
        this.paraCode = paraCode;
        this.paraName = paraName;
        this.rawValue = rawValue;
        this.paramValue = paramValue;
        this.idxList = idxList;
    }

    public static PackageParamVo makeVo(BParam param, BParamData paramData, List<Integer> idxList) {
        return new PackageParamVo(param.getParaCode(), param.getParaName(), paramData.getRawValue(), paramData.getParamValueDetail(), idxList);
    }
}
