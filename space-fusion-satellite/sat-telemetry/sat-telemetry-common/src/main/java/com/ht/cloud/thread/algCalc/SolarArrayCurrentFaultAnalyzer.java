package com.ht.cloud.thread.algCalc;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.cache.CacheManager;
import com.ht.cloud.model.bo.algCalc.FillResult;
import com.ht.cloud.model.bo.algCalc.ParamMappingReflectUtil;
import com.ht.cloud.model.dto.algorithmCalc.AlgorithmCalcDTO;
import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.model.enums.TelemetryTypeEnum;
import com.ht.cloud.model.vo.algorithmCalc.FindAlgorithmVo;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 太阳电池阵电流异常判定
 */
public class SolarArrayCurrentFaultAnalyzer extends ArgCalcBase {

    private List<TelemetryPoint> telemetryData = new ArrayList<>();

    public SolarArrayCurrentFaultAnalyzer(AlgorithmCalcDTO calcDTO){
        super(calcDTO);
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    // 1. 定义遥测数据实体类 (保持不变)
    public  class TelemetryPoint {
        private BigDecimal ipv;           // 实时遥测电流值 I_pv (A)  NS0003	太阳电池阵输出电流
        private BigDecimal pointingAngle; // 对日指向角 (弧度值)       ZD0044	正Y侧太阳帆板对日指向角
    }


    @Override
    protected void initData(){
        if(ObjectUtil.isEmpty(getParamStartTime())){
            LocalDateTime endTime = LocalDateTime.now();
            LocalDateTime startTime = endTime.minusDays(1);
            setParamTime(startTime,endTime);
        }
        getParamData(List.of(TelemetryTypeEnum.REALTIME)).forEach((satelliteTime, paramDataList) -> {
            TelemetryPoint param = new TelemetryPoint();
            FillResult result = ParamMappingReflectUtil.fillParamObject(param, paramDataList, getParamMappingItemList());
            if (result.isEmpty()) {
                return;
            }
            // 当前时刻存在 pointingAngle → 回溯填充之前缺失该字段的记录
            if (Objects.nonNull(param.getPointingAngle())) {
                backFillPointingAngle(param.getPointingAngle());
            }
            // 当前时刻存在 ipv → 入队（pointingAngle 缺失时为 null，后续回溯会补）
            if (Objects.nonNull(param.getIpv())) {
                this.telemetryData.add(param);
            }
        });
        if(CollectionUtil.isNotEmpty(this.telemetryData)){
            // 删除掉getPointingAngle()是null的数据
            this.telemetryData.removeIf(point -> Objects.isNull(point.getPointingAngle()));
        }
    }

    /**
     * 向前回溯填充 pointingAngle
     * @param currentPointingAngle 当前的 pointingAngle 值
     */
    private void backFillPointingAngle(BigDecimal currentPointingAngle) {
        // 从后向前遍历最近添加的数据
        for (int i = this.telemetryData.size() - 1; i >= 0; i--) {
            TelemetryPoint point = this.telemetryData.get(i);
            // 如果遇到已经有 pointingAngle 的数据，停止填充
            if (Objects.nonNull(point.getPointingAngle())) {
                break;
            }
            // 为没有 pointingAngle 的数据填充当前值
            point.setPointingAngle(currentPointingAngle);
        }
    }

    @Override
    protected void runArgCalc(){
        BSatellite satellite = CacheManager.getBSatellite(getAlgorithmVo().getSatelliteId());
        LocalDateTime now = LocalDateTime.now();
        int daysInOrbit = (int)LocalDateTimeUtil.between(satellite.getLaunchTime(),now, ChronoUnit.DAYS)  , dayOfYear = now.getDayOfYear();
        setCalcResult(analyzeCurrent(daysInOrbit,dayOfYear,telemetryData));
    }

    /**
     * 太阳电池阵电流异常分析算法
     *
     * @param daysInOrbit 在轨天数 (x)
     * @param dayOfYear   积日 (N) - 今天是 74
     * @param telemetryData 一个周期内的遥测数据集合
     */
    public  int analyzeCurrent(int daysInOrbit, int dayOfYear, List<TelemetryPoint> telemetryData) {
        // ==========================================
        // 1. 计算理论电流值 f(x)
        // ==========================================
        double x = daysInOrbit;
        double fx = 19.6015 * (-0.0112 * Math.exp(-0.042725 * x) + 1.0112 - 0.000014 * x);

        // ==========================================
        // 2. 计算日地距离因子 d_r
        // ==========================================
        // 注意：此处的 theta 是公转轨道角，与对日指向角不同
        double thetaOrbit = 2 * Math.PI * (dayOfYear - 3) / 365.256363;
        double dr = 1.000110 + 0.034221 * Math.cos(thetaOrbit) + 0.001280 * Math.sin(thetaOrbit);

        // ==========================================
        // 3. 计算实际遥测电流值 I_1
        // ==========================================
        double sumAdjustedIpv = 0.0;
        int k = 0; // 记录大于等于 16A 的有效数据条数

        for (TelemetryPoint point : telemetryData) {
            // 核心逻辑：去除小于 16A 电流的遥测值
            if (point.getIpv().doubleValue() >= 16.0) {
                // 每次遥测值除以 cos(对日指向角)
                sumAdjustedIpv += (point.getIpv().doubleValue() / Math.cos(point.getPointingAngle().doubleValue()));
                k++;
            }
        }
        // 容错处理：如果没有有效数据
        if (k == 0) {
            System.err.println("分析中止：当前周期内没有 >= 16A 的有效遥测数据。");
            return 2;
        }
        // 剩余值的平均值，再除以日地距离因子 dr
        double averageAdjustedIpv = sumAdjustedIpv / k;
        double i1 = averageAdjustedIpv / dr;
        // ==========================================
        // 4. 对比与异常判定
        // ==========================================
        double difference = Math.abs(i1 - fx);
        boolean isAbnormal = difference >= 0.4;
        // 输出结果
        addProcessBuilder("====== 太阳电池阵电流分析报告 ======");
        addProcessBuilder(String.format("在轨天数: %d, 积日: %d\n", daysInOrbit, dayOfYear) );
        addProcessBuilder(String.format("日地距离因子 (dr): %.6f\n", dr) );
        addProcessBuilder(String.format("有效遥测点数量 (k): %d\n", k) );
        addProcessBuilder(String.format("理论电流值 (f(x)): %.4f A\n", fx) );
        addProcessBuilder(String.format("实际推算值 (I_1) : %.4f A\n", i1) );
        addProcessBuilder(String.format("偏差绝对值       : %.4f A\n", difference) );
        if (isAbnormal) {
            addProcessBuilder("诊断结果: 【异常】 ⚠️ (偏差达到或超过 0.4A)");
            return 1;
        } else {
            addProcessBuilder("诊断结果: 【正常】 ✅");
        }
        return 0;
    }

}
