package com.ht.cloud.thread.algCalc;

import cn.hutool.core.annotation.Alias;
import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.model.bo.algCalc.ParamMappingReflectUtil;
import com.ht.cloud.model.dto.algorithmCalc.AlgorithmCalcDTO;
import com.ht.cloud.model.entity.BParamData;
import com.ht.cloud.model.enums.TelemetryTypeEnum;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.utils.StrUtil;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 蓄电池趋势预测
 * 卫星5圈能量平衡计算工具类
 * 核心功能：计算太阳电池输出、负载消耗、电池充电能量，以及阴影期蓄电池电压异常诊断
 */
public class BatteryVoltageCalculator extends ArgCalcBase {

    // 常量定义
    private static final BigDecimal NS_NET = new BigDecimal("2"); // 采样间隔 2秒
    private static final BigDecimal NS_NET_HOUR = new BigDecimal("3600"); // 1小时 = 3600秒
    private static final BigDecimal BSC = new BigDecimal("0.02"); // 偏差阈值 2%

    // 采用 DECIMAL64 (16位有效数字) 确保多项式计算精度，避免截断误差
    private static final MathContext MC_CALC = MathContext.DECIMAL64;

    private List<BatteryVoltageCalcParam> circle1Samples = new ArrayList<>();

    public BatteryVoltageCalculator(AlgorithmCalcDTO calcDTO){
        super(calcDTO);
    }

    /**
     * 能量采样数据实体类
     * 修正了变量命名，使其与遥测代号的物理意义保持一致
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public class BatteryVoltageCalcParam {

        @Alias("NS0002_母线电压")
        private BigDecimal busVoltage;     // 母线电压 V

        @Alias("NS0004_母线电流")
        private BigDecimal busCurrent;     // 母线电流 I

        @Alias("NS0005_负载电流")
        private BigDecimal loadCurrent;    // 负载工作电流 A

        @Alias("NS0001_蓄电池组电压")
        private BigDecimal batVoltage;     // 蓄电池组电压 V

        @Alias("ZA0003_进入地影区标志")
        private String tags;               // 0-阳照区, 1-地影区

        @Alias("星上时间")
        private String sampleTime;         // 采样时间

    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public class BatteryVoltage {

        private BigDecimal qSum;   // 进地影时预估的蓄电池初始容量 (Ah)

        private List<BatteryVoltageCalcParam> sampleList; // 地影区当圈数据
        private BatteryVoltageCalcParam last;             // 出地影区的基准验证数据

        public BatteryVoltage(BigDecimal qSum) {
            this.qSum = qSum;
            this.sampleList = new ArrayList<>();
        }

        private BigDecimal qEShadowBat; // 地影区消耗的蓄电池容量 (Ah)
        private BigDecimal qLShadow;    // 离开地影区预估的剩余容量 (Ah)
        private BigDecimal vt;          // 离开地影区预估的蓄电池电压 (V)

        /**
         * 计算阴影期消耗电量并预估出影电压进行异常研判
         */
        public void calculateQpv() {
            BigDecimal totalAmpereSeconds = BigDecimal.ZERO;

            // 修正物理量纲：计算消耗容量(Ah)只需要对电流(A)积分，不应乘电压(V)
            // 公式：Q_cost = Σ(NS0005_负载电流 * Δt) / 3600
            for (BatteryVoltageCalcParam sample : sampleList) {
                if (ObjectUtil.isNotNull(sample.getLoadCurrent())) {
                    BigDecimal ampSec = sample.getLoadCurrent().multiply(NS_NET, MC_CALC);
                    totalAmpereSeconds = totalAmpereSeconds.add(ampSec, MC_CALC);
                }
            }

            // 计算阴影区消耗的总容量 (Ah)，保留4位小数
            qEShadowBat = totalAmpereSeconds.divide(NS_NET_HOUR, SCALE, RoundingMode.HALF_UP);

            // 预估出地影区时的剩余容量
            qLShadow = qSum.subtract(qEShadowBat).setScale(SCALE, RoundingMode.HALF_UP);

            // 根据剩余电量拟合预估电压
            vt = calcQvt(qLShadow).setScale(SCALE, RoundingMode.HALF_UP);

            if (last == null || last.getBatVoltage() == null) {
                addProcessBuilder("======出地影区验证样本缺失======");
                return;
            }

            // 计算实际电压与预估电压的绝对偏差
            BigDecimal actualVoltage = last.getBatVoltage();
            BigDecimal vpVtAbs = actualVoltage.subtract(vt).abs().setScale(SCALE, RoundingMode.HALF_UP);
            BigDecimal thresholdVP = actualVoltage.multiply(BSC).setScale(SCALE, RoundingMode.HALF_UP);

            addProcessBuilder(String.format("======预估电压: %s, 实际电压: %s, 绝对偏差|vpVt|: %s [阈值: %s]======",
                    vt, actualVoltage, vpVtAbs, thresholdVP));

            // 判定异常：无论是暴跌还是偏高，绝对偏差大于阈值即为异常
            if (vpVtAbs.compareTo(thresholdVP) >= 0){
                addProcessBuilder("============蓄电池电压异常========");
                throw new InvalidParamException("蓄电池电压异常");
            }
        }
    }

    @Override
    protected void initData(){
        if(ObjectUtil.isEmpty(getParamStartTime())){
            LocalDateTime endTime = LocalDateTime.now();
            LocalDateTime startTime = endTime.minusDays(1);
            setParamTime(startTime,endTime);
        }
        Map<String, List<BParamData>> paramDatasMap = getParamData(List.of(TelemetryTypeEnum.REALTIME));
        paramDatasMap.forEach((satelliteTime, paramDataList) -> {
            BatteryVoltageCalcParam param = new BatteryVoltageCalcParam();
            if (ParamMappingReflectUtil.fillParamObject(param, paramDataList, getParamMappingItemList()).isComplete()) {
                param.setSampleTime(satelliteTime);
                this.circle1Samples.add(param);
            }
        });
    }

    @Override
    protected void runArgCalc(){
        String startKey = "0-阳照区", endKey = "1-地影区";
        BatteryVoltage calcBatteryVoltage = null;
        List<BatteryVoltage> voltageList = new ArrayList<>();
        boolean inShadow = false;

        for (int idx = 0; idx < circle1Samples.size(); idx++) {
            BatteryVoltageCalcParam sample = circle1Samples.get(idx);

            if (StrUtil.isNotBlank(sample.getTags())) {
                // 状态跳转：阳照区 -> 地影区 (进入阴影)
                if (!inShadow && endKey.equals(sample.getTags())) {
                    BatteryVoltageCalcParam enterSample = beforeSample(startKey, idx, circle1Samples);
                    if (enterSample == null || enterSample.getBatVoltage() == null) {
                        continue;
                    }
                    inShadow = true;
                    // 使用进地影瞬间的蓄电池电压计算初始容量
                    BigDecimal calcQSum = calcQSum(enterSample.getBatVoltage()).setScale(SCALE, RoundingMode.HALF_UP);
                    calcBatteryVoltage = new BatteryVoltage(calcQSum);
                    voltageList.add(calcBatteryVoltage);
                    addProcessBuilder(String.format(" 进影区预估蓄电池容量 Q_sun:%s ", calcQSum));
                }
                // 状态跳转：地影区 -> 阳照区 (离开阴影)
                else if (inShadow && startKey.equals(sample.getTags())) {
                    inShadow = false;
                    BatteryVoltageCalcParam exitSample = nextSample(idx, circle1Samples);
                    if (exitSample != null && calcBatteryVoltage != null) {
                        calcBatteryVoltage.setLast(exitSample);
                    }
                }
            }

            // 收集地影区内的数据进行积分运算
            if (inShadow && calcBatteryVoltage != null) {
                calcBatteryVoltage.getSampleList().add(sample);
            }
        }

        int calcResultInt = 0;
        // 修改异常捕获逻辑：独立处理每一圈的数据，防止一圈异常中断后续所有圈次的分析
        for (BatteryVoltage batteryVoltage : voltageList) {
            try {
                batteryVoltage.calculateQpv();
            } catch (InvalidParamException e) {
                calcResultInt = 1; // 标记至少存在一次异常圈次
            }
        }
        setCalcResult(BigDecimal.valueOf(calcResultInt));
    }

    /**
     * 寻找进入地影区前最后一个具有有效蓄电池电压的阳照区样本
     */
    private static BatteryVoltageCalcParam beforeSample(String key, int idx, List<BatteryVoltageCalcParam> circle1Samples){
        for (int i = idx; i >= 0 ; i--) {
            BatteryVoltageCalcParam sample = circle1Samples.get(i);
            if (key.equals(sample.getTags()) && ObjectUtil.isNotNull(sample.getBatVoltage())){
                return sample;
            }
        }
        return null;
    }

    /**
     * 寻找出地影区后第一个具有有效蓄电池电压的阳照区样本
     */
    private static BatteryVoltageCalcParam nextSample(int idx, List<BatteryVoltageCalcParam> circle1Samples){
        for (int i = idx; i < circle1Samples.size() ; i++) {
            BatteryVoltageCalcParam sample = circle1Samples.get(i);
            if (ObjectUtil.isNotNull(sample.getBatVoltage())){
                return sample;
            }
        }
        return null;
    }

    /**
     * 电量转电压计算公式 (公式2)
     */
    private static BigDecimal calcQvt(BigDecimal xOriginal) {
        BigDecimal A1 = new BigDecimal("-0.1381");
        BigDecimal A2 = new BigDecimal("0.2033");
        BigDecimal A3 = new BigDecimal("0.3557");
        BigDecimal A4 = new BigDecimal("1.2170");
        BigDecimal A5 = new BigDecimal("24.9454");

        BigDecimal MEAN = new BigDecimal("14.04");
        BigDecimal STD = new BigDecimal("7.728");

        // 1. 归一化处理: (x - mean) / std
        BigDecimal xNorm = xOriginal.subtract(MEAN, MC_CALC).divide(STD, MC_CALC);

        // 2. 计算多项式
        BigDecimal x2 = xNorm.pow(2, MC_CALC);
        BigDecimal x3 = xNorm.pow(3, MC_CALC);
        BigDecimal x4 = xNorm.pow(4, MC_CALC);

        return A1.multiply(x4, MC_CALC)
                .add(A2.multiply(x3, MC_CALC), MC_CALC)
                .add(A3.multiply(x2, MC_CALC), MC_CALC)
                .add(A4.multiply(xNorm, MC_CALC), MC_CALC)
                .add(A5, MC_CALC);
    }

    /**
     * 电压转电量计算公式 (公式1)
     */
    private static BigDecimal calcQSum(BigDecimal xOriginal) {
        BigDecimal P1 = new BigDecimal("-0.6649");
        BigDecimal P2 = new BigDecimal("-0.0983");
        BigDecimal P3 = new BigDecimal("9.1753");
        BigDecimal P4 = new BigDecimal("14.0848");

        BigDecimal MEAN = new BigDecimal("25.05");
        BigDecimal STD = new BigDecimal("1.601");

        // 1. 归一化处理: (x - mean) / std
        BigDecimal xNorm = xOriginal.subtract(MEAN, MC_CALC).divide(STD, MC_CALC);

        // 2. 计算多项式
        BigDecimal x2 = xNorm.pow(2, MC_CALC);
        BigDecimal x3 = xNorm.pow(3, MC_CALC);

        return P1.multiply(x3, MC_CALC)
                .add(P2.multiply(x2, MC_CALC), MC_CALC)
                .add(P3.multiply(xNorm, MC_CALC), MC_CALC)
                .add(P4, MC_CALC);
    }
}
