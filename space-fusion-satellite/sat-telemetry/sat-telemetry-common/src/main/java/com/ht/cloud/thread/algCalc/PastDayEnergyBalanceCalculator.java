package com.ht.cloud.thread.algCalc;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.model.bo.algCalc.ParamMappingReflectUtil;
import com.ht.cloud.model.dto.algorithmCalc.AlgorithmCalcDTO;
import com.ht.cloud.model.dto.orekitCalc.EclipseCycleQueryDTO;
import com.ht.cloud.model.enums.TelemetryTypeEnum;
import com.ht.cloud.model.vo.orekitCalc.EclipseCycleResultVO;
import com.sf.api.feign.SatSpaceDynamicsFeignService;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.utils.SpringUtil;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.Duration;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 能量平衡判定(平均法)
 * 过去24小时能量平衡分析器（自适应圈数+碎片数据处理）
 */
@Slf4j
public class PastDayEnergyBalanceCalculator extends ArgCalcBase {

    public PastDayEnergyBalanceCalculator(AlgorithmCalcDTO calcDTO){
        super(calcDTO);
    }

    @Override
    protected void runArgCalc() {
        // 1. 定义时间范围：过去24小时
        if(ObjectUtil.isEmpty(getParamStartTime())){
            LocalDateTime endTime = LocalDateTime.now();
            LocalDateTime startTime = endTime.minusDays(1);
            setParamTime(startTime,endTime);
        }
        SatSpaceDynamicsFeignService spaceDynamicsFeignService = SpringUtil.getBean(SatSpaceDynamicsFeignService.class);
        EclipseCycleQueryDTO queryDTO = new EclipseCycleQueryDTO();
        queryDTO.setSatelliteId(getAlgorithmVo().getSatelliteId());
        queryDTO.setStartTime(getParamStartTime());
        queryDTO.setEndTime(getParamEndTime());
        // periodCount 不设置（null），返回时间段内所有完整圈次
        CommonResponse<EclipseCycleResultVO> response = spaceDynamicsFeignService.calculateEclipseCycles(queryDTO);
        if(!response.isStatus()){
            String errorMsg = String.format("获取轨道地影切片失败：请求失败，卫星ID=%s，失败原因=%s", getAlgorithmVo().getSatelliteId(), response.getMsg());
            getCalcProcessBuilder().append(errorMsg);
            log.error(errorMsg);
            return;
        }
        if (response.getInfo() == null) {
            String errorMsg = String.format("获取轨道地影切片失败2：空响应，卫星ID=%s", getAlgorithmVo().getSatelliteId());
            getCalcProcessBuilder().append(errorMsg);
            log.error(errorMsg);
            return;
        }
        EclipseCycleResultVO eclipseCycleResultVO = response.getInfo();
        if (eclipseCycleResultVO == null) {
            String errorMsg = String.format("获取轨道地影切片失败：空响应，卫星ID=%s", getAlgorithmVo().getSatelliteId());
            getCalcProcessBuilder().append(errorMsg);
            log.error(errorMsg);
            return;
        }
        List<EclipseCycleResultVO.OrbitSliceVO> orbitSlices = eclipseCycleResultVO.getOrbitSlices();
        if (CollUtil.isEmpty(orbitSlices)) {
            String errorMsg = String.format("卫星ID=%s 在 [%s ~ %s] 内未获取到轨道地影切片数据，默认正常", getAlgorithmVo().getSatelliteId(), getParamStartTime(), getParamEndTime());
            getCalcProcessBuilder().append(errorMsg);
            log.info(errorMsg);
            setCalcResult(0);
            return;
        }

        // 2. 利用 Orekit 划分该时间段内的轨道圈次 (5-16圈)
        // 假设 orekitService.splitOrbits(startTime, endTime) 返回每一圈的开始、结束、以及理论阳照时长
        List<OrbitInfo> orbitList = getOrbitSlicesFromOrekit(orbitSlices);
        // 3. 一次性抓取过去24小时所有相关遥测数据（减少数据库访问次数）
//        LocalDateTime startTimeTemp = getParamStartTime();
//        LocalDateTime endTimeTemp = getParamEndTime();
//        setParamTime(eclipseCycleResultVO.getEarliestEnterShadow(), eclipseCycleResultVO.getLatestExitShadow());
        List<RawSample> allSamples = fetchAllTelemetry();
//        setParamTime(startTimeTemp, endTimeTemp);

        List<BigDecimal> qSumResults = new ArrayList<>();
        BigDecimal globalAvgPvPower = calculateGlobalAvgPvPower(allSamples); // 全局平均发电功率，备份用

        // 4. 逐圈分析
        for (OrbitInfo orbit : orbitList) {
            // 过滤出属于本圈的样本
            List<RawSample> orbitSamples = allSamples.stream()
                    .filter(s -> !s.getTime().isBefore(orbit.getStart()) && s.getTime().isBefore(orbit.getEnd()))
                    .collect(Collectors.toList());
            BigDecimal qSum =  BigDecimal.ONE;
            if (CollUtil.isNotEmpty(orbitSamples)) {
                // 如果有数据（哪怕只有几条），执行特征值外推法
                qSum = calculateOrbitEnergyByInference(orbit, orbitSamples, globalAvgPvPower);
            }
            qSumResults.add(qSum);
        }
        // 5. 判定总能量平衡情况
        BigDecimal totalBalance = qSumResults.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        setCalcResult(totalBalance.compareTo(BigDecimal.ZERO) >= 0 ?0 : 1);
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
        if (sunlit.isEmpty()) return BigDecimal.ZERO; // 极端情况缺省值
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

    private List<RawSample> fetchAllTelemetry() {
        List<RawSample> samples = new ArrayList<>();
        getParamData(List.of(TelemetryTypeEnum.REALTIME)).forEach((satelliteTimeStr, paramDataList) -> {
            RawSample sample = new RawSample();
            if (ParamMappingReflectUtil.fillParamObject(sample, paramDataList, getParamMappingItemList()).isComplete()) {
                sample.setTime(paramDataList.getFirst().getSatelliteTime().toLocalDateTime());
                samples.add(sample);
            }
        });
        // 按采样时间升序排序，确保逐圈过滤顺序正确
        samples.sort(Comparator.comparing(RawSample::getTime));
        return samples;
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
