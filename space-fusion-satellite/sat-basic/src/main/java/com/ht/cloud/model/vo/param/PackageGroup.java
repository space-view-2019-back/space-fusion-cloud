package com.ht.cloud.model.vo.param;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.ht.cloud.model.entity.BParam;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.*;

@Data
@NoArgsConstructor
public class PackageGroup {

    private String pkgCode;               // 包编码
    private boolean pkg;               // 包编码
    private Map<Long, Long> pkgId;          // 卫星ID # 包ID
    private List<PackageParamGroup> paramList;        // 参数列表

    @JsonIgnore
    private Map<String, PackageParamGroup> packageParamGroupMap;
    private Map<String, List<Long>> customParamMap;

    public PackageGroup(String pkgCode) {
       this(pkgCode, true);
    }
    public PackageGroup(String pkgCode,boolean pkg) {
        this.pkgCode = pkgCode;
        this.pkg = pkg;
        this.pkgId = new HashMap<>();
        this.paramList = new ArrayList<>();
        this.packageParamGroupMap = new LinkedHashMap<>();
        this.customParamMap = new LinkedHashMap<>();
    }

    public void  addPackageParam(BParam param) {
        if(!packageParamGroupMap.containsKey(param.showCode())) {
            PackageParamGroup packageParamGroup = new PackageParamGroup(param.getParaCode(),param.getParaName());
            paramList.add(packageParamGroup);
            packageParamGroupMap.put(param.showCode(), packageParamGroup);
        }
        packageParamGroupMap.get(param.showCode()).addPackageParam(param);

    }
}
