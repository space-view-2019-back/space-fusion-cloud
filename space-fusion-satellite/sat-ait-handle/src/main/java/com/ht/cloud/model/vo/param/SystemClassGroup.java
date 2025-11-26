package com.ht.cloud.model.vo.param;

import cn.hutool.core.util.ObjectUtil;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.ht.cloud.model.entity.BParaClass;
import com.ht.cloud.model.entity.BParam;
import com.ht.cloud.model.entity.BSysClass;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.*;

@Data
@NoArgsConstructor
public class SystemClassGroup {

    private String sysCode;               // 系统代号

    private List<PackageGroup> packageGroups;        // 参数列表

    @JsonIgnore
    private Map<String, PackageGroup> packageGroupMap;

    public SystemClassGroup(String sysCode) {
        this.sysCode = sysCode;
        this.packageGroups = new ArrayList<>();
        this.packageGroupMap = new HashMap<>();
    }

    public PackageGroup  addPackage(BParaClass param) {
        PackageGroup cacheGroup = packageGroupMap.get(param.showCode());
        if(ObjectUtil.isNull(cacheGroup)) {
            PackageGroup packageParamGroup = new PackageGroup(param.showCode());
            packageGroups.add(packageParamGroup);
            packageGroupMap.put(param.showCode(), packageParamGroup);
            return packageParamGroup;
        }
        return cacheGroup;
    }
}


