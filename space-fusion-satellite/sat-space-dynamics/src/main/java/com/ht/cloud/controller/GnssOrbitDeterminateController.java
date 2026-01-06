package com.ht.cloud.controller;

import com.ht.cloud.model.bo.SatelliteState;
import com.ht.cloud.model.bo.gnss.GnssPvtData;
import com.ht.cloud.model.bo.gnss.SatelliteStateError;
import com.ht.cloud.model.dto.GnssPredictDTO;
import com.ht.cloud.model.dto.ParamDataQueryConditionDTO;
import com.ht.cloud.model.entity.BParam;
import com.ht.cloud.model.entity.BTle;
import com.ht.cloud.model.enums.TelemetryTypeEnum;
import com.ht.cloud.model.enums.TimeTypeEnum;
import com.ht.cloud.model.vo.GnssPredictResultVO;
import com.ht.cloud.service.IBParamService;
import com.ht.cloud.service.IBTleService;
import com.ht.cloud.service.feign.ISatTelemetryConsumerFeignService;
import com.ht.cloud.utils.date.AbsoluteDateUtil;
import com.ht.cloud.utils.gnss.KalmanSatelliteStatePredictor;
import com.ht.cloud.utils.orbit.OrbitUtil;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.utils.DateUtil;
import com.sf.core.utils.ThreadUtil;
import com.sf.core.utils.TimerUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.math3.stat.descriptive.DescriptiveStatistics;
import org.orekit.time.AbsoluteDate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.IntStream;


/**
 * GNSS定轨
 */
@Tag(name = "gnssOrbitDeterminateController", description = "GNSS定轨相关的接口，用于预测指定时间的卫星状态")
@SatPermission(apiDesc = "GNSS定轨", satellite = true)
@Slf4j
@RestController
@RequestMapping("/gnssOrbitDeterminate")
public class GnssOrbitDeterminateController {
    @Autowired
    private IBParamService paramService;

    @Autowired
    private ISatTelemetryConsumerFeignService satTelemetryConsumerFeignService;

    @Autowired
    private IBTleService tleService;

    /**
     * 预测指定时间的卫星状态
     */
    @Operation(summary = "预测卫星状态", description = "使用GNSS数据和卡尔曼滤波算法预测指定时间的卫星状态，并与TLE预测结果进行对比")
    @SatPermission(apiDesc = "预测指定时间的卫星状态", satellite = true)
    @PostMapping("/predictSatelliteState")
    public CommonResponse<?> predictSatelliteState(@RequestBody GnssPredictDTO gnssPredictDTO) {
        TimerUtil.timer("GNSS定轨接口调用");
        // 查询GNSS参数
        Long satelliteId = gnssPredictDTO.getSatelliteId();
        List<BParam> params = this.paramService.lambdaQuery()
                .eq(BParam::getSatelliteId, satelliteId)
                .in(BParam::getParaName, "绝对定位时间整秒", "卫星位置X方向", "卫星位置Y方向", "卫星位置Z方向", "卫星速度X方向", "卫星速度Y方向", "卫星速度Z方向", "D14：定位状态", "D15：定位、时间来源", "D11～D8：北斗可用星数", "D7～D4：GPS可用星数")
                .list();
        if (params.isEmpty()) {
            return CommonResponse.error("卫星不存在GNSS信息！");
        }

        // 查询GNSS历史遥测
        LocalDateTime t0 = gnssPredictDTO.getT0();
        Integer inputGnssDataMinutes = gnssPredictDTO.getInputGnssDataMinutes();
        LocalDateTime satelliteTime = satTelemetryConsumerFeignService.queryLatestSatelliteTime(satelliteId, new TelemetryTypeEnum[]{TelemetryTypeEnum.CAN_MIXED}, DateUtil.formatByDefault(t0)).getInfo();
        List<GnssPvtData> gnssPvtDataList = GnssPvtData.loadGnssPvtData(params, queryGnssDataList(satelliteId, params, satelliteTime, inputGnssDataMinutes));
        if (gnssPvtDataList.isEmpty()) {
            return CommonResponse.error(String.format("不存在指定条件的GNSS数据！卫星[%s]，类型[%s]，时间[%s]，向前查询时间分钟[%s]",
                    satelliteId, TelemetryTypeEnum.CAN_REALTIME, DateUtil.formatByDefault(satelliteTime), inputGnssDataMinutes));
        }

        // GNSS数据预处理
        gnssPvtDataList = gnssPvtDataList.stream()
                .sorted(Comparator.comparing(GnssPvtData::getSatelliteTime))
                .toList();
        gnssPvtDataList = GnssPvtData.cleanAndValidate(gnssPvtDataList);
        List<GnssPvtData> compliantGnssDataList = gnssPvtDataList.stream().filter(GnssPvtData::getDataCompliantFlag).toList();

        // 初始化卡尔曼滤波预测器
        KalmanSatelliteStatePredictor kalmanSatelliteStatePredictor = new KalmanSatelliteStatePredictor(compliantGnssDataList);
        // BatchLSEstimatorSatelliteStatePredictor batchLSEstimatorSatelliteStatePredictor = new BatchLSEstimatorSatelliteStatePredictor(compliantGnssDataList);
        // ImprovedKalmanSatelliteStatePredictor improvedPredictor = new ImprovedKalmanSatelliteStatePredictor(compliantGnssDataList);

        // 获取离预测时间最近的两行数
        BTle tle = this.tleService.lambdaQuery()
                .eq(BTle::getSatelliteId, satelliteId)
                .lt(BTle::getTleTime, t0)
                .orderByDesc(BTle::getTleTime)
                .last("limit 1")
                .list()
                .get(0);


        // 预测指定时间的卫星状态
        LocalDateTime t0Utc = DateUtil.beijingTimeToUtcTime(t0);
        Integer predictMinutes = gnssPredictDTO.getPredictMinutes();
        int totalPredictions = predictMinutes * 60;
        GnssPredictResultVO.PredictSatelliteState[] predictSatelliteStateArray = new GnssPredictResultVO.PredictSatelliteState[totalPredictions];
        AtomicInteger predictionCounter = new AtomicInteger(0);
        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            CountDownLatch predictLatch = new CountDownLatch(totalPredictions);
            IntStream.range(0, totalPredictions)
                    .forEach(i -> executor.execute(() -> {
                        LocalDateTime currentUtcTime = t0Utc.plusSeconds(i);
                        AbsoluteDate targetDate = AbsoluteDateUtil.utcToAbsoluteDate(currentUtcTime);
                        // 使用卡尔曼滤波算法预测
                        SatelliteState kalmanPredictSatelliteState = kalmanSatelliteStatePredictor.predict(targetDate);
                        // 使用TLE进行预测
                        SatelliteState tlePredictSatelliteState = OrbitUtil.forecastSatelliteStateByTle(tle, targetDate);
                        // SatelliteState tlePredictSatelliteState = improvedPredictor.predict(targetDate);

                        // 存储预测的状态矢量
                        GnssPredictResultVO.PredictSatelliteState predictSatelliteState = new GnssPredictResultVO.PredictSatelliteState();
                        predictSatelliteState.setTime(currentUtcTime.plusHours(8));
                        predictSatelliteState.setKalmanSatelliteState(kalmanPredictSatelliteState);
                        predictSatelliteState.setTleSatelliteState(tlePredictSatelliteState);

                        // 将结果存储在正确的索引位置
                        predictSatelliteStateArray[i] = predictSatelliteState;

                        // 列出当前预测进度与百分比
                        predictionCounter.incrementAndGet();
                        int progress = predictionCounter.get() * 100 / totalPredictions;
                        log.info("当前进度{}/{},预测进度：{}%", predictionCounter.get(), totalPredictions, progress);

                        // 计数器减一
                        predictLatch.countDown();
                    }));
            ThreadUtil.safeAwait(predictLatch);
        }
        // 将数组转换为列表，保持顺序
        List<GnssPredictResultVO.PredictSatelliteState> predictSatelliteStateList = Arrays.asList(predictSatelliteStateArray);

        /* 推演数据回测与向后推导指定时间与现有GNSS数据进行比对 */
        // 查询satelliteTime-inputGnssDataMinutes 到 t0+forecastMinutes之间的Gnss数据
        LocalDateTime start = satelliteTime.minusMinutes(inputGnssDataMinutes);
        ParamDataQueryConditionDTO conditionDTO = ParamDataQueryConditionDTO.builder()
                .satelliteId(satelliteId)
                .paramIds(params.stream().map(BParam::getId).toArray(Long[]::new))
                .paramTypes(new TelemetryTypeEnum[]{TelemetryTypeEnum.CAN_REALTIME, TelemetryTypeEnum.REALTIME})
                .timeType(TimeTypeEnum.SATELLITE_TIME)
                .searchTimeRange(new LocalDateTime[]{start, t0.plusMinutes(predictMinutes)})
                .build();
        List<Map<String, Object>> gnssParamDataMap = this.satTelemetryConsumerFeignService.queryForTable(conditionDTO)
                .getInfo();

        // GNSS数据预处理
        List<GnssPvtData> compareGnssDataList = GnssPvtData.loadGnssPvtData(params, gnssParamDataMap);
        compareGnssDataList = compareGnssDataList.stream()
                .sorted(Comparator.comparing(GnssPvtData::getSatelliteTime))
                .toList();
        compareGnssDataList = GnssPvtData.cleanAndValidate(compareGnssDataList);
        compareGnssDataList = compareGnssDataList.stream().filter(GnssPvtData::getDataCompliantFlag).toList();

        // 推演数据回测
        int totalComparisons = compareGnssDataList.size();
        AtomicInteger compareCounter = new AtomicInteger(0);
        GnssPredictResultVO.PredictSatelliteStateError[] predictSatelliteStateErrorArray = new GnssPredictResultVO.PredictSatelliteStateError[totalComparisons];

        DescriptiveStatistics batchLSEstimatorMaxTotalPositionStatistics = new DescriptiveStatistics();
        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            CountDownLatch compareLatch = new CountDownLatch(compareGnssDataList.size());
            List<GnssPvtData> finalCompareGnssDataList = compareGnssDataList;
            IntStream.range(0, totalComparisons)
                    .forEach(i -> executor.execute(() -> {
                        GnssPvtData compareGnssData = finalCompareGnssDataList.get(i);
                        LocalDateTime gnssTime = compareGnssData.getGnssTime();
                        AbsoluteDate absoluteDate = AbsoluteDateUtil.utc8ToAbsoluteDate(gnssTime);

                        // 使用自定义算法进行预测
                        // SatelliteState batchLSEstimatorPredictSatelliteState = batchLSEstimatorSatelliteStatePredictor.predict(absoluteDate);
                        SatelliteState kalmanPredictSatelliteState = kalmanSatelliteStatePredictor.predict(absoluteDate);
                        SatelliteStateError kalmanSatelliteStateError = new SatelliteStateError(kalmanPredictSatelliteState, compareGnssData);
                        // 记录位置误差信息（仅记录t0之后的预测数据）
                        if (gnssTime.isAfter(t0)) {
                            batchLSEstimatorMaxTotalPositionStatistics.addValue(kalmanSatelliteStateError.getPositionTotalError());
                        }

                        // 使用TLE进行预测
                        SatelliteState tlePredictSatelliteState = OrbitUtil.forecastSatelliteStateByTle(tle, absoluteDate);
                        // SatelliteState tlePredictSatelliteState = improvedPredictor.predict(absoluteDate);
                        SatelliteStateError tleSatelliteStateError = new SatelliteStateError(tlePredictSatelliteState, compareGnssData);

                        // 存储预测的状态矢量
                        GnssPredictResultVO.PredictSatelliteStateError predictSatelliteStateDifference = new GnssPredictResultVO.PredictSatelliteStateError();
                        predictSatelliteStateDifference.setTime(gnssTime);
                        predictSatelliteStateDifference.setKalmanSatelliteStateError(kalmanSatelliteStateError);
                        predictSatelliteStateDifference.setTleSatelliteStateError(tleSatelliteStateError);

                        // 将结果存储在正确的索引位置
                        predictSatelliteStateErrorArray[i] = predictSatelliteStateDifference;

                        // 列出当前预测进度与百分比
                        compareCounter.incrementAndGet();
                        int progress = compareCounter.get() * 100 / totalComparisons;
                        log.info("当前进度{}/{},比对进度：{}%", compareCounter.get(), totalComparisons, progress);

                        // 计数器减一
                        compareLatch.countDown();
                    }));
            ThreadUtil.safeAwait(compareLatch);
        }

        // 计算最大、最小、平均位置误差
        log.info("GNSS定轨预测最小位置误差: {} m", batchLSEstimatorMaxTotalPositionStatistics.getMin());
        log.info("GNSS定轨预测最大位置误差: {} m", batchLSEstimatorMaxTotalPositionStatistics.getMax());
        log.info("GNSS定轨预测平均位置误差: {} m", batchLSEstimatorMaxTotalPositionStatistics.getMean());

        // 将数组转换为列表，保持顺序
        List<GnssPredictResultVO.PredictSatelliteStateError> predictSatelliteStateErrors = Arrays.asList(predictSatelliteStateErrorArray);

        /* 返回预报信息 */
        GnssPredictResultVO gnssPredictResultVO = new GnssPredictResultVO();
        gnssPredictResultVO.setTle(tle);
        gnssPredictResultVO.setInputGnssPvtDataList(gnssPvtDataList);
        gnssPredictResultVO.setPredictSatelliteStates(predictSatelliteStateList);
        gnssPredictResultVO.setPredictSatelliteStateErrors(predictSatelliteStateErrors);

        TimerUtil.timer("GNSS定轨接口调用", true);
        return CommonResponse.success(gnssPredictResultVO);
    }

    /**
     * 查询GNSS数据
     */
    private List<Map<String, Object>> queryGnssDataList(Long satelliteId, List<BParam> params, LocalDateTime t0, Integer inputGnssDataMinutes) {
        LocalDateTime start = t0.minusMinutes(inputGnssDataMinutes);
        ParamDataQueryConditionDTO conditionDTO = ParamDataQueryConditionDTO.builder()
                .satelliteId(satelliteId)
                .paramIds(params.stream().map(BParam::getId).toArray(Long[]::new))
                .paramTypes(new TelemetryTypeEnum[]{TelemetryTypeEnum.CAN_REALTIME})
                .timeType(TimeTypeEnum.SATELLITE_TIME)
                .searchTimeRange(new LocalDateTime[]{start, t0})
                .build();

        return this.satTelemetryConsumerFeignService.queryForTable(conditionDTO).getInfo();
    }
}
