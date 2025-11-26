package com.ht.cloud.model.vo.param;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.ht.cloud.model.entity.BParam;
import com.ht.cloud.util.ServiceUtil;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.*;

@Data
@NoArgsConstructor
public class PackageGroup {

    private String pkgCode;               // 包编码
    private Map<Long, String> pkgId;          // 卫星ID # 包ID
    private List<PackageParamGroup> paramList;        // 参数列表

    @JsonIgnore
    private Map<String, PackageParamGroup> packageParamGroupMap;

    public PackageGroup(String pkgCode) {
        this.pkgCode = pkgCode;
        this.pkgId = new HashMap<>();
        this.paramList = new ArrayList<>();
        this.packageParamGroupMap = new LinkedHashMap<>();
    }

    public void  addPackageParam(BParam param,String pkgCode) {
        if(!packageParamGroupMap.containsKey(param.showCode())) {
            PackageParamGroup packageParamGroup = new PackageParamGroup(param.getParaCode(),param.getParaName());
            paramList.add(packageParamGroup);
            packageParamGroupMap.put(param.showCode(), packageParamGroup);
        }
        packageParamGroupMap.get(param.showCode()).addPackageParam(param,pkgCode);

    }
}
