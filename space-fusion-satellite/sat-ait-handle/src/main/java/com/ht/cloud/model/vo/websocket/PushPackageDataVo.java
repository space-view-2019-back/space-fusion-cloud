package com.ht.cloud.model.vo.websocket;

import com.ht.cloud.model.vo.redis.AitParamVO;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;


@Data
@NoArgsConstructor
public class PushPackageDataVo {

    /**
     * b_package表id，TAG
     */
    private String packageId;

    /**
     * 星上时间，TS
     */
    private String satelliteTime;


    /**
     * 包下面解析出来的数据
     */
    private List<PushParamDataVo> paramDataList = new ArrayList<>();

    public PushPackageDataVo(AitParamVO paramData) {
        this.packageId = paramData.packageId();
        this.satelliteTime = paramData.getGatherTime().substring(0, 19);
    }
    public void add(AitParamVO paramData) {
        paramDataList.add(new PushParamDataVo(paramData));
    }

}
