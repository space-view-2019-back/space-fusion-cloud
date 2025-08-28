package com.ht.cloud.model.vo.packages;

import cn.hutool.core.date.DatePattern;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ht.cloud.model.entity.BPackageData;
import com.ht.cloud.model.vo.frame.ShowFramePackageVo;
import lombok.Data;

import java.sql.Timestamp;


@Data
public class ShowPackageVo {

    /**
     * 卫星名称
     */
    private Long satelliteId;

    /**
     * 入库时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN, timezone = "GMT+8")
    private Timestamp satelliteTime;

    /**
     * 星上时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN, timezone = "GMT+8")
    private Timestamp insertTime;


    private ShowFramePackageVo packageVo;

    public ShowPackageVo(Long satelliteId, BPackageData frameData) {
        this.satelliteId = satelliteId;
        this.satelliteTime = frameData.getSatelliteTime();
        this.insertTime = frameData.getInsertTime();
        this.packageVo = ShowFramePackageVo.makeVo(frameData);
    }

    public static ShowPackageVo makeVo(BPackageData frameData) {
        return new ShowPackageVo(frameData.getBPackage().getSatelliteId(), frameData);
    }

}
