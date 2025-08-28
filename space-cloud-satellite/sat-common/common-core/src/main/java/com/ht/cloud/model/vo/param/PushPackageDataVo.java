package com.ht.cloud.model.vo.param;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.ht.cloud.model.entity.BPackageData;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;


@Data
@NoArgsConstructor
public class PushPackageDataVo {

    /**
     * b_package表id，TAG
     */
    private Long packageId;

    /**
     * 星上时间，TS
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss.SSS")
    private Timestamp satelliteTime;

    /**
     * 入库时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss.SSS")
    private Timestamp insertTime;

    /**
     * 回放是才需要，用于回放指定圈次
     */
    private String playbackKey;

    /**
     * 包下面解析出来的数据
     */
    private List<PushParamDataVo> paramDataList = new ArrayList<>();
    ;

    public PushPackageDataVo(Long packageId, Timestamp satelliteTime, Timestamp insertTime) {
        this.packageId = packageId;
        this.satelliteTime = satelliteTime;
        this.insertTime = insertTime;
    }

    public static PushPackageDataVo transPushVo(BPackageData packageData) {
        PushPackageDataVo pushPackageDataVo = new PushPackageDataVo(packageData.getPackageId(), packageData.getSatelliteTime(), packageData.getInsertTime());
        pushPackageDataVo.setParamDataList(
                packageData.getParamDataList().stream().map(item -> new PushParamDataVo(item)).collect(Collectors.toList()));
        return pushPackageDataVo;
    }
}
