package com.ht.cloud.model.vo.frame;

import cn.hutool.core.date.DatePattern;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ht.cloud.model.entity.BFrameData;
import com.ht.cloud.model.enums.TelemetryTypeEnum;
import com.ht.cloud.utils.ByteUtil;
import lombok.Data;

import java.sql.Timestamp;
import java.util.List;


@Data
public class ShowFrameVo {

    /**
     * 原帧数据
     */
    private Integer seq;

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

    /**
     * 正确帧
     */
    private TelemetryTypeEnum telemetryType;

    private String frameData;

    private String decryptData;


    private List<ShowFramePackageVo> packageVoList;

    public ShowFrameVo(Long satelliteId, Timestamp satelliteTime, Timestamp insertTime, TelemetryTypeEnum telemetryType, byte[] data1, byte[] data2) {
        this.satelliteId = satelliteId;
        this.satelliteTime = satelliteTime;
        this.insertTime = insertTime;
        this.telemetryType = telemetryType;
        this.frameData = ByteUtil.toHex(data1);
        if (null != data2) {
            this.decryptData = ByteUtil.toHex(data2);
        }
    }


    public static ShowFrameVo makeVo(BFrameData frameData) {
        ShowFrameVo showFrameVo = new ShowFrameVo(frameData.getSatelliteId(), frameData.getSatelliteTime(), frameData.getInsertTime(), frameData.getTypeEnum(), frameData.getData(), frameData.getDecryptData());
        showFrameVo.setSeq(frameData.getSeq());
        return showFrameVo;
    }

}
