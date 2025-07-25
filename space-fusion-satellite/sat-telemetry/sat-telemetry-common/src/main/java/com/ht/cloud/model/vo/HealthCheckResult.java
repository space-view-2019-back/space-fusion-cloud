package com.ht.cloud.model.vo;

import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.model.entity.BParamData;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
public class HealthCheckResult {

    private BParamData paramData;

    private List<HealthCheckDetail> checkDtlList;

    public HealthCheckResult(BParamData paramData) {
        this.paramData = paramData;
        this.checkDtlList = new ArrayList<>();
    }

    public void addCheckDetail(HealthCheckDetail result) {
        if (ObjectUtil.isNotNull(result)) {
            this.checkDtlList.add(result);
        }
    }
}
