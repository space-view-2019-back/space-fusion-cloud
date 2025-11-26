package com.ht.cloud.model.vo.param;

import com.ht.cloud.model.entity.BParam;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.HashMap;
import java.util.Map;

@Data
@NoArgsConstructor
public class PackageParamGroup {

    private String pc;                   // 参数代码
    private String pn;                   // 参数名称
    private Map<Long, Long> paramIdMap; // 卫星ID # 参数ID

    public PackageParamGroup(String pc, String pn) {
        this.pc = pc;
        this.pn = pn;
        this.paramIdMap = new HashMap<>();
    }

    public void  addPackageParam(BParam param) {
        paramIdMap.put(param.getSatelliteId(),param.getId());
    }
}
