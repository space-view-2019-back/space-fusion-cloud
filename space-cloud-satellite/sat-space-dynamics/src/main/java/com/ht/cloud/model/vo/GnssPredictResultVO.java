package com.ht.cloud.model.vo;

import com.ht.cloud.model.bo.SatelliteState;
import com.ht.cloud.model.bo.gnss.GnssPvtData;
import com.ht.cloud.model.bo.gnss.SatelliteStateError;
import com.ht.cloud.model.entity.BTle;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.time.LocalDateTime;
import java.util.List;

/**
 * @program: sat-manager-cloud
 * @description: GNSS预报结果
 * @author: JiachengLai
 * @create: 2024-04-11
 **/
@Data
public class GnssPredictResultVO {

    /**
     * 算法输入的GNSSDataList
     */
    private List<GnssPvtData> inputGnssPvtDataList;

    /**
     * 算法输入的GNSS信息
     */
    private InputGnssDataInfo inputGnssDataInfo;

    /**
     * 算法输入的TLE数据
     */
    private BTle tle;

    /**
     * 算法输出的预测结果
     */
    private List<PredictSatelliteState> predictSatelliteStates;

    /**
     * 推演数据回测与向后推导指定时间与现有GNSS数据进行比对结果
     */
    List<PredictSatelliteStateError> predictSatelliteStateErrors;

    public void setInputGnssPvtDataList(List<GnssPvtData> inputGnssDataList) {
        this.inputGnssPvtDataList = inputGnssDataList;

        InputGnssDataInfo inputGnssDataInfo = new InputGnssDataInfo();
        int total = inputGnssDataList.size();
        inputGnssDataInfo.setStartTime(inputGnssDataList.get(0).getSatelliteTime());
        inputGnssDataInfo.setEndTime(inputGnssDataList.get(total - 1).getSatelliteTime());
        inputGnssDataInfo.setTotal((long) total);
        long right = inputGnssDataList.stream().filter(GnssPvtData::getDataCompliantFlag).count();
        inputGnssDataInfo.setRight(right);
        inputGnssDataInfo.setError(total - right);
        this.inputGnssDataInfo = inputGnssDataInfo;
    }

    /**
     * 表示输入的GNSS数据的统计信息。
     * <p>
     * 该类用于存储GNSS数据的时间范围及相关的统计信息，
     * 包括数据总数、正确数据的数量以及错误数据的数量。
     * </p>
     */
    @Data
    public static class InputGnssDataInfo {
        private LocalDateTime startTime;
        private LocalDateTime endTime;
        private Long total;
        private Long right;
        private Long error;
    }

    /**
     * 表示通过不同算法预测的卫星状态信息。
     * <p>
     * 该类包含在特定时间点下，使用Kalman滤波算法、TLE算法和实际测量数据得到的卫星状态。
     * </p>
     */
    @Data
    @Accessors(chain = true)
    @EqualsAndHashCode(callSuper = false)
    public static class PredictSatelliteState {
        /**
         * 预报时间点（UTC+8）
         */
        private LocalDateTime time;

        /**
         * Kalman滤波算法预测出的卫星状态
         */
        private SatelliteState kalmanSatelliteState;

        /**
         * TLE预测出的卫星状态
         */
        private SatelliteState tleSatelliteState;

        /**
         * 实际的卫星状态
         */
        private SatelliteState actualSatelliteState;
    }

    /**
     * 用于比较通过不同方法（如Kalman算法和TLE算法）预测的卫星状态的差异。
     * 该类包含了在同一时刻（UTC+8）下，分别通过Kalman算法和TLE算法预测出的卫星状态，
     * 并提供了对比这些预测结果的功能。
     */
    @Data
    @Accessors(chain = true)
    @EqualsAndHashCode(callSuper = false)
    public static class PredictSatelliteStateError {
        /**
         * 预报时间点（UTC+8）
         */
        private LocalDateTime time;

        /**
         * 使用Kalman算法预测出的卫星状态。
         */
        private SatelliteStateError kalmanSatelliteStateError;

        /**
         * 使用TLE算法预测出的卫星状态。
         */
        private SatelliteStateError tleSatelliteStateError;
    }
}
