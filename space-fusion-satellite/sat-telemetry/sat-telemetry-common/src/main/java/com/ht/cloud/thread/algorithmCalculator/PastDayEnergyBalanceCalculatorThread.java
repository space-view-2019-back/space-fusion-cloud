package com.ht.cloud.thread.algorithmCalculator;

import cn.hutool.core.collection.CollUtil;
import com.ht.cloud.constant.SatRedisGlobalConstant;
import com.ht.cloud.constant.SatRocketMQGlobalConstant;
import com.ht.cloud.model.bo.WebSocketMessage;
import com.ht.cloud.model.dto.orekitCalc.EclipseCycleQueryDTO;
import com.ht.cloud.model.entity.*;
import com.ht.cloud.model.enums.TelemetryTypeEnum;
import com.ht.cloud.model.enums.TimeTypeEnum;
import com.ht.cloud.model.enums.WebSocketPushTypeEnum;
import com.ht.cloud.model.enums.algorithmCalc.AlgorithmTypeEnum;
import com.ht.cloud.model.vo.algorithmCalc.FindAlgorithmVo;
import com.ht.cloud.model.vo.orekitCalc.EclipseCycleResultVO;
import com.ht.cloud.model.vo.param.PushPackageDataVo;
import com.ht.cloud.model.vo.param.PushParamDataVo;
import com.ht.cloud.service.IBAlgorithmCalcRecordService;
import com.ht.cloud.service.IBParamDataService;
import com.ht.cloud.service.feign.SatSpaceDynamicsFeignService;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.service.IRedisService;
import com.sf.core.utils.DateUtil;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.SpringUtil;
import com.sf.mq.service.IRocketMQService;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Duration;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 过去24小时能量平衡分析器（自适应圈数+碎片数据处理）
 */
@Slf4j
public class PastDayEnergyBalanceCalculatorThread extends Thread {

    private final IBParamDataService paramDataService;
    private final IBAlgorithmCalcRecordService algorithmCalcRecordService;
    private final IRedisService redisService;
    private final Long satelliteId;
    private final FindAlgorithmVo findAlgorithmVo;


    private static final int SCALE = 4;

    public PastDayEnergyBalanceCalculatorThread(FindAlgorithmVo findAlgorithmVo, Long satelliteId) {
        this.findAlgorithmVo = findAlgorithmVo;
        this.satelliteId = satelliteId;
        this.paramDataService = SpringUtil.getBean(IBParamDataService.class);
        this.algorithmCalcRecordService = SpringUtil.getBean(IBAlgorithmCalcRecordService.class);
        this.redisService = SpringUtil.getBean(IRedisService.class);
    }

    @Override
    public void run() {
        // 1. 定义时间范围：过去24小时
        LocalDateTime endTime = LocalDateTime.now();
        LocalDateTime startTime = endTime.minusDays(1);

        SatSpaceDynamicsFeignService spaceDynamicsFeignService = SpringUtil.getBean(SatSpaceDynamicsFeignService.class);

        EclipseCycleQueryDTO queryDTO = new EclipseCycleQueryDTO();
        queryDTO.setSatelliteId(satelliteId);
        queryDTO.setStartTime(startTime);
        queryDTO.setEndTime(endTime);
        // periodCount 不设置（null），返回时间段内所有完整圈次

        CommonResponse<EclipseCycleResultVO> response = spaceDynamicsFeignService.calculateEclipseCycles(queryDTO);
        if (response == null || response.getInfo() == null) {
            log.error("获取轨道切片失败：空响应，卫星ID={}", satelliteId);
            return;
        }

        EclipseCycleResultVO eclipseCycleResultVO = response.getInfo();
        if (eclipseCycleResultVO == null || eclipseCycleResultVO.getOrbitSlices() == null) {
            log.error("获取轨道切片失败1：空响应，卫星ID={}", satelliteId);
            return;
        }
        List<EclipseCycleResultVO.OrbitSliceVO> orbitSlices = eclipseCycleResultVO.getOrbitSlices();
        if (CollUtil.isEmpty(orbitSlices)) {
            log.error("卫星ID={} 在 [{} ~ {}] 内未获取到轨道切片数据", satelliteId, startTime, endTime);
            return;
        }

        // 2. 利用 Orekit 划分该时间段内的轨道圈次 (5-16圈)
        // 假设 orekitService.splitOrbits(startTime, endTime) 返回每一圈的开始、结束、以及理论阳照时长
        List<OrbitInfo> orbitList = getOrbitSlicesFromOrekit(orbitSlices);

        // 3. 一次性抓取过去24小时所有相关遥测数据（减少数据库访问次数）
        List<RawSample> allSamples = fetchAllTelemetry(eclipseCycleResultVO.getEarliestEnterShadow(), eclipseCycleResultVO.getLatestExitShadow());

        List<BigDecimal> qSumResults = new ArrayList<>();
        BigDecimal globalAvgPvPower = calculateGlobalAvgPvPower(allSamples); // 全局平均发电功率，备份用

        // 4. 逐圈分析
        for (OrbitInfo orbit : orbitList) {
            // 过滤出属于本圈的样本
            List<RawSample> orbitSamples = allSamples.stream()
                    .filter(s -> !s.getTime().isBefore(orbit.getStart()) && s.getTime().isBefore(orbit.getEnd()))
                    .collect(Collectors.toList());

            BigDecimal qSum;
            if (CollUtil.isEmpty(orbitSamples)) {
                // 如果这圈完全没数据，根据全局平均值和理论时长进行估算
                qSum = estimateEnergyWithNoData(orbit, globalAvgPvPower);
                log.warn("圈次 {} 无数据，使用全局均值估算", orbit.getOrbitNo());
            } else {
                // 如果有数据（哪怕只有几条），执行特征值外推法
                qSum = calculateOrbitEnergyByInference(orbit, orbitSamples, globalAvgPvPower);
            }
            qSumResults.add(qSum);
        }

        // 5. 判定总能量平衡情况
        BigDecimal totalBalance = qSumResults.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        saveToDatabase(totalBalance, qSumResults);
    }

    /**
     * 基于“特征功率 x 理论时长”的推演算法
     */
    private BigDecimal calculateOrbitEnergyByInference(OrbitInfo orbit, List<RawSample> samples, BigDecimal fallbackPvPower) {
        // A. 计算本圈阳照区平均发电功率
        List<RawSample> sunlitSamples = samples.stream()
                .filter(s -> "0".equals(s.getTag()) || "0-阳照区".equals(s.getTag()))
                .collect(Collectors.toList());

        BigDecimal avgPvP;
        if (CollUtil.isNotEmpty(sunlitSamples)) {
            avgPvP = sunlitSamples.stream()
                    .map(s -> s.getVBus().multiply(s.getIPV()))
                    .reduce(BigDecimal.ZERO, BigDecimal::add)
                    .divide(new BigDecimal(sunlitSamples.size()), SCALE, RoundingMode.HALF_UP);
        } else {
            avgPvP = fallbackPvPower; // 如果本圈测控没抓到阳照，用全局均值
        }

        // B. 计算本圈平均负载功率
        BigDecimal avgLoadP = samples.stream()
                .map(s -> s.getVBus().multiply(s.getILoad()))
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(new BigDecimal(samples.size()), SCALE, RoundingMode.HALF_UP);

        // C. 计算本圈电池净充放电功率 (P = V_bat * (I_bus - I_load))
        BigDecimal avgBatP = samples.stream()
                .map(s -> s.getVBat().multiply(s.getIBus().subtract(s.getILoad())))
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(new BigDecimal(samples.size()), SCALE, RoundingMode.HALF_UP);

        // D. 还原为全圈能量：功率 * 理论秒数 / 3600
        BigDecimal qPv = avgPvP.multiply(new BigDecimal(orbit.getTheoreticalSunlitSeconds())).divide(new BigDecimal(3600), SCALE, RoundingMode.HALF_UP);
        BigDecimal qLoad = avgLoadP.multiply(new BigDecimal(orbit.getTotalSeconds())).divide(new BigDecimal(3600), SCALE, RoundingMode.HALF_UP);
        BigDecimal qBat = avgBatP.multiply(new BigDecimal(orbit.getTotalSeconds())).divide(new BigDecimal(3600), SCALE, RoundingMode.HALF_UP);

        return qPv.subtract(qLoad).subtract(qBat);
    }

    private BigDecimal estimateEnergyWithNoData(OrbitInfo orbit, BigDecimal fallbackPvPower) {
        // 完全没数据时，假设负载为常值（如200W），发电用全局均值
        BigDecimal qPv = fallbackPvPower.multiply(new BigDecimal(orbit.getTheoreticalSunlitSeconds())).divide(new BigDecimal(3600), SCALE, RoundingMode.HALF_UP);
        BigDecimal qLoad = new BigDecimal("200").multiply(new BigDecimal(orbit.getTotalSeconds())).divide(new BigDecimal(3600), SCALE, RoundingMode.HALF_UP);
        return qPv.subtract(qLoad);
    }

    private BigDecimal calculateGlobalAvgPvPower(List<RawSample> allSamples) {
        List<RawSample> sunlit = allSamples.stream()
                .filter(s -> "0".equals(s.getTag()) || "0-阳照区".equals(s.getTag()))
                .collect(Collectors.toList());
        if (sunlit.isEmpty()) return new BigDecimal("500"); // 极端情况缺省值
        return sunlit.stream()
                .map(s -> s.getVBus().multiply(s.getIPV()))
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(new BigDecimal(sunlit.size()), SCALE, RoundingMode.HALF_UP);
    }

    // --- 模拟/辅助方法 ---

    private List<OrbitInfo> getOrbitSlicesFromOrekit(List<EclipseCycleResultVO.OrbitSliceVO> orbitSlices) {


        return orbitSlices.stream()
                .map(slice -> new OrbitInfo(
                        slice.getOrbitNo(),
                        slice.getStart(),
                        slice.getEnd(),
                        slice.getTheoreticalSunlitSeconds()))
                .collect(Collectors.toList());
    }

    private List<RawSample> fetchAllTelemetry(LocalDateTime start, LocalDateTime end) {
        List<ParamMappingItem> mappings = ParamMappingReflectUtil.parseMapping(findAlgorithmVo.getParamMapping());
        Long[] paramIds = ParamMappingReflectUtil.resolveParamIds(mappings, satelliteId);

        List<BParamData> paramDatas = paramDataService.queryFromPackage(
                paramIds,
                TimeTypeEnum.SATELLITE_TIME,
                new TelemetryTypeEnum[]{TelemetryTypeEnum.REALTIME},
                false,
                start, end);

        // 按卫星时间分组，同一时刻的多个参数构成一条采样记录
        Map<String, List<BParamData>> paramDatasMap = paramDatas.stream()
                .collect(Collectors.groupingBy(item -> DateUtil.formatByDefault(item.getSatelliteTime())));

        List<RawSample> samples = new ArrayList<>();
        paramDatasMap.forEach((satelliteTimeStr, paramDataList) -> {
            RawSample sample = new RawSample();
            if (ParamMappingReflectUtil.fillParamObject(sample, paramDataList, mappings)) {
                sample.setTime(paramDataList.get(0).getSatelliteTime().toLocalDateTime());
                samples.add(sample);
            }
        });

        // 按采样时间升序排序，确保逐圈过滤顺序正确
        samples.sort(Comparator.comparing(RawSample::getTime));
        return samples;
    }

    private void saveToDatabase(BigDecimal total, List<BigDecimal> details) {
        BAlgorithmCalcRecord record = new BAlgorithmCalcRecord();
        record.setAlgorithmId(findAlgorithmVo.getAlgorithmId());
        record.setSatelliteId(satelliteId);
        record.setCalcResult(total.compareTo(BigDecimal.ZERO) >= 0 ? BigDecimal.ZERO : BigDecimal.ONE);
        record.setCalcProcessData(JacksonUtil.toJsonString(details));
        record.setCreateTime(LocalDateTime.now());
        record.setAlgorithmType(findAlgorithmVo.getAlgorithmType());
        record.setCalcDate(LocalDate.now());
        record.setAlgorithmSatelliteId(findAlgorithmVo.getAlgorithmSatelliteId());
        algorithmCalcRecordService.save(record);
        // 缓存给实时
//        redisService.set(String.format(SatRedisGlobalConstant.STRING_SMC_ALGORITHM_CALC, findAlgorithmVo.getAlgorithmType().name()), record.getCalcResult());
//        Map<String,String> map = new HashMap<>();
        BParamData paramData = new BParamData();
        paramData.setParamId(findAlgorithmVo.getAlgorithmSatelliteId());
        paramData.setRawValue(String.valueOf(record.getCalcResult()));
        String algorithmResultDesc = findAlgorithmVo.getAlgorithmResultDesc();
        // paramMapping 判断不为空并且包含|，按照竖线分割，按照0-平衡（不亏电）|3-不平衡（亏电）|5-xxx获取参数值
        Map<String, String> mappingMap = SAlgorithm.parseParamMappingOptions(algorithmResultDesc);
        String paramValueDetail = Objects.nonNull(mappingMap) ? mappingMap.get(String.valueOf(record.getCalcResult())) : String.valueOf(record.getCalcResult());
        paramData.setParamValueDetail(paramValueDetail);
        paramData.setPackageId(AlgorithmTypeEnum.getPackageId());
        paramData.setInsertTime(DateUtil.toTimestamp(record.getCreateTime()));
//        map.put(String.valueOf(findAlgorithmVo.getAlgorithmSatelliteId()),JacksonUtil.toJsonString(paramData));
//        redisService.hSetAll(SatRedisGlobalConstant.HASH_SMC_ALGORITHM_CALC_PARAM, map);
        redisService.hSet(SatRedisGlobalConstant.HASH_SMC_ALGORITHM_CALC_PARAM, String.valueOf(findAlgorithmVo.getAlgorithmSatelliteId()), JacksonUtil.toJsonString(paramData));

        // 给订阅者推送消息
        AlgorithmPushMessageUtil.pushTopic(paramData, this.findAlgorithmVo);
    }



    @Data
    @AllArgsConstructor
    public static class OrbitInfo {
        private int orbitNo;
        private LocalDateTime start;
        private LocalDateTime end;
        private long theoreticalSunlitSeconds; // Orekit 算出该圈晒太阳时长
        public long getTotalSeconds() {
            return Duration.between(start, end).getSeconds();
        }
    }

    @Data
    public static class RawSample {
        private BigDecimal iPV;    // NS0003
        private BigDecimal vBus;   // NS0002
        private BigDecimal iBus;   // NS0004
        private BigDecimal iLoad;  // NS0005
        private BigDecimal vBat;   // NS0001
        private String tag;        // ZA0003
        private LocalDateTime time;
    }
}
