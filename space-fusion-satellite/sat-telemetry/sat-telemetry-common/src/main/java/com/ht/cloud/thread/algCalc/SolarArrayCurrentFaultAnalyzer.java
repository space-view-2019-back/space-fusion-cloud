package com.ht.cloud.thread.algCalc;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.cache.CacheManager;
import com.ht.cloud.model.bo.algCalc.FillResult;
import com.ht.cloud.model.bo.algCalc.ParamMappingReflectUtil;
import com.ht.cloud.model.dto.algorithmCalc.AlgorithmCalcDTO;
import com.ht.cloud.model.entity.BParamData;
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
import java.util.Map;
import java.util.Objects;

/**
 * 太阳电池阵电流异常判定算法
 */
public class SolarArrayCurrentFaultAnalyzer extends ArgCalcBase {

    private List<TelemetryPoint> telemetryData = new ArrayList<>();

    public SolarArrayCurrentFaultAnalyzer(AlgorithmCalcDTO calcDTO) {
        super(calcDTO);
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    // 完全匹配输入单定义的4个参数
    public class TelemetryPoint {
        private BigDecimal ipv;           // X1: 实时遥测电流值 I_pv (A)
        private BigDecimal posYAngle;     // X2: 正Y侧太阳帆板对日指向角 (°)
        private BigDecimal negYAngle;     // X3: 负Y侧太阳帆板对日指向角 (°)
        private String shadowFlag;        // X4: 进入地影区标志 ("0-阳照区" 或 "1-地影区")
    }

    @Override
    protected void initData() {
        if (ObjectUtil.isEmpty(getParamStartTime())) {
            LocalDateTime endTime = LocalDateTime.now();
            LocalDateTime startTime = endTime.minusDays(1);
            setParamTime(startTime, endTime);
        }

        List<TelemetryPoint> alignedList = new ArrayList<>();

        // 状态缓存变量，用于处理截图中的“异步采样” (ZOH 零阶保持)
        final BigDecimal[] lastPosY = {null};
        final BigDecimal[] lastNegY = {null};
        // 默认值设为阳照区，避免周期开头短暂缺失标志位时误杀数据
        final String[] lastShadowFlag = {"0-阳照区"};

        // 【核心修正】提取数据并强制按时间升序排序！防止底层返回的 Map 无序导致前向填充错乱
        getParamData(List.of(TelemetryTypeEnum.REALTIME)).entrySet().stream()
                // 假设 Map 的 key 是 LocalDateTime 等实现了 Comparable 的时间类型
                .sorted(Map.Entry.comparingByKey())
                .forEach(entry -> {
                    List<BParamData> paramDataList = entry.getValue();
                    TelemetryPoint rawParam = new TelemetryPoint();

                    // 调用传入的反射填充工具
                    FillResult result = ParamMappingReflectUtil.fillParamObject(rawParam, paramDataList, getParamMappingItemList());

                    if (result.isEmpty()) return;

                    // 1. 只要当前时刻有新状态，立刻更新缓存 (对应截图中某一行单独出现角度的情况)
                    if (Objects.nonNull(rawParam.getPosYAngle())) {
                        lastPosY[0] = rawParam.getPosYAngle();
                    }
                    if (Objects.nonNull(rawParam.getNegYAngle())) {
                        lastNegY[0] = rawParam.getNegYAngle();
                    }
                    if (Objects.nonNull(rawParam.getShadowFlag())) {
                        lastShadowFlag[0] = rawParam.getShadowFlag();
                    }

                    // 2. 只有当“电流数据”下发时，才作为有效算力点存入列表
                    if (Objects.nonNull(rawParam.getIpv())) {
                        TelemetryPoint validPoint = new TelemetryPoint();
                        validPoint.setIpv(rawParam.getIpv());
                        // 挂载当前已知的最新角度和标志状态
                        validPoint.setPosYAngle(lastPosY[0]);
                        validPoint.setNegYAngle(lastNegY[0]);
                        validPoint.setShadowFlag(lastShadowFlag[0]);

                        alignedList.add(validPoint);
                    }
                });

        // 3. 处理起始阶段角度缺失的问题 (向后回溯填充 Backward Fill)
        // 对应场景：截图中前几行只有电流，一直没等到 1.9000 那个角度
        if (CollectionUtil.isNotEmpty(alignedList)) {
            BigDecimal firstValidPosY = null;
            BigDecimal firstValidNegY = null;

            // 寻找整个周期内第一次出现的有效角度
            for (TelemetryPoint p : alignedList) {
                if (firstValidPosY == null && p.getPosYAngle() != null) firstValidPosY = p.getPosYAngle();
                if (firstValidNegY == null && p.getNegYAngle() != null) firstValidNegY = p.getNegYAngle();
                if (firstValidPosY != null && firstValidNegY != null) break;
            }

            // 用第一次出现的有效角度，去回填前面空缺的历史数据
            for (TelemetryPoint p : alignedList) {
                if (p.getPosYAngle() == null) p.setPosYAngle(firstValidPosY);
                if (p.getNegYAngle() == null) p.setNegYAngle(firstValidNegY);
            }
        }

        // 4. 清理残次数据（如果一整天连一次角度数据都没下发，则过滤掉防止计算抛空指针）
        alignedList.removeIf(point -> point.getPosYAngle() == null || point.getNegYAngle() == null);

        this.telemetryData = alignedList;
    }

    @Override
    protected void runArgCalc() {
        BSatellite satellite = CacheManager.getBSatellite(getAlgorithmVo().getSatelliteId());
        LocalDateTime now = LocalDateTime.now();
        int daysInOrbit = (int) LocalDateTimeUtil.between(satellite.getLaunchTime(), now, ChronoUnit.DAYS);
        int dayOfYear = now.getDayOfYear(); // 积日 N

        setCalcResult(BigDecimal.valueOf(analyzeCurrent(daysInOrbit, dayOfYear, telemetryData)));
    }

    /**
     * 太阳电池阵电流异常分析算法核心逻辑
     */
    public int analyzeCurrent(int daysInOrbit, int dayOfYear, List<TelemetryPoint> telemetryData) {
        // ==========================================
        // 1. 计算理论电流值 f(x)
        // ==========================================
        double x = daysInOrbit;
        double fx = 19.6015 * (-0.0112 * Math.exp(-0.042725 * x) + 1.0112 - 0.000014 * x);

        // ==========================================
        // 2. 计算日地距离因子 dr
        // ==========================================
        double thetaOrbit = 2 * Math.PI * (dayOfYear - 3) / 365.256363;
        double dr = 1.000110 + 0.034221 * Math.cos(thetaOrbit) + 0.001280 * Math.sin(thetaOrbit);

        // ==========================================
        // 3. 计算实际遥测电流值 I_1
        // ==========================================
        double sumAdjustedIpv = 0.0;
        int k = 0;

        for (TelemetryPoint point : telemetryData) {
            // 双重校验：
            // 1. 使用 trim() 精确匹配 "0-阳照区"
            // 2. 结合 PDF 要求，去除小于 16A 的剩余值
            boolean isSunlit = point.getShadowFlag() == null || "0-阳照区".equals(point.getShadowFlag().trim());
            boolean isCurrentValid = point.getIpv().doubleValue() >= 16.0;

            if (isSunlit && isCurrentValid) {
                // 取正负Y侧角度的算术平均值（度）
                double avgAngleDeg = (point.getPosYAngle().doubleValue() + point.getNegYAngle().doubleValue()) / 2.0;

                // 将角度转换为弧度用于计算 cos
                double angleRad = Math.toRadians(avgAngleDeg);
                double cosVal = Math.cos(angleRad);

                // 极端姿态容错：防止帆板与太阳光线近乎平行导致除零异常
                if (Math.abs(cosVal) < 0.001) {
                    continue;
                }

                sumAdjustedIpv += (point.getIpv().doubleValue() / cosVal);
                k++;
            }
        }

        if (k == 0) {
            addProcessBuilder("诊断结果: 分析中止。当前周期内没有阳照区有效遥测数据（无 >=16A 且标记为阳照区的数据）。");
            return 2;
        }

        // 去除小于16A电流的剩余值的平均值，再除以当天的日地距离因子，得到 I_1
        double averageAdjustedIpv = sumAdjustedIpv / k;
        double i1 = averageAdjustedIpv / dr;

        // ==========================================
        // 4. 对比与异常判定 (BigDecimal 高精度对比)
        // ==========================================
        BigDecimal calcI1 = BigDecimal.valueOf(i1);
        BigDecimal calcFx = BigDecimal.valueOf(fx);
        BigDecimal difference = calcI1.subtract(calcFx).abs();
        BigDecimal threshold = new BigDecimal("0.4");

        boolean isAbnormal = difference.compareTo(threshold) >= 0;

        // ==========================================
        // 5. 构建分析报告输出
        // ==========================================
        addProcessBuilder("====== 太阳电池阵电流异常判定报告 ======");
        addProcessBuilder(String.format("卫星在轨天数: %d 天, 当前积日(N): %d", daysInOrbit, dayOfYear));
        addProcessBuilder(String.format("日地距离因子 (dr): %.6f", dr));
        addProcessBuilder(String.format("周期内有效采样点数 (k): %d", k));
        addProcessBuilder(String.format("理论拟合电流值 (f(x)): %.4f A", fx));
        addProcessBuilder(String.format("遥测推算平均值 (I_1) : %.4f A", i1));
        addProcessBuilder(String.format("理论与实际偏差绝对值 : %.4f A", difference.doubleValue()));

        if (isAbnormal) {
            addProcessBuilder("====================================");
            addProcessBuilder("🚨 诊断结果: 【异常】 (偏差达到或超过 0.4A)");
            return 1;
        } else {
            addProcessBuilder("====================================");
            addProcessBuilder("✅ 诊断结果: 【正常】");
            return 0;
        }
    }
}