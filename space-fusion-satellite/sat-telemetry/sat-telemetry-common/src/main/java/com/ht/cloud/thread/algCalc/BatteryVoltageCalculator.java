package com.ht.cloud.thread.algCalc;

import cn.hutool.core.annotation.Alias;
import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.model.bo.algCalc.ParamMappingReflectUtil;
import com.ht.cloud.model.dto.algorithmCalc.AlgorithmCalcDTO;
import com.ht.cloud.model.entity.BParamData;
import com.ht.cloud.model.enums.TelemetryTypeEnum;
import com.ht.cloud.model.vo.algorithmCalc.FindAlgorithmVo;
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
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

/**
 * 蓄电池趋势预测
 * 卫星5圈能量平衡计算工具类
 * 核心功能：计算太阳电池输出、负载消耗、电池充电能量，以及/5圈能量裕量
 */
public class BatteryVoltageCalculator extends ArgCalcBase {

    // 能量计算精度（保留4位小数）
    private static BigDecimal NS_NET = new BigDecimal(2), NS_NET_HOUR = new BigDecimal(3600), BSC = new BigDecimal(0.02);
    private List<BatteryVoltageCalcParam> circle1Samples = new ArrayList<>();

    public BatteryVoltageCalculator(AlgorithmCalcDTO calcDTO){
        super(calcDTO);
    }

    /**
     * 能量采样数据实体类
     * 存储每一次采样的电压、电流、时间等核心参数
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public  class BatteryVoltageCalcParam {

        @Alias("NS0002_母线电压")
        private BigDecimal pvVoltage;      // 太阳电池方阵输出母线电压 V (Vpv)

        @Alias("NS0004_母线电流")
        private BigDecimal busVoltage;     // 母线电流 I (IBus)

        @Alias("NS0005_负载电流")
        private BigDecimal loadCurrent;    // 负载工作电流 A (Iload)

        @Alias("NS0001_蓄电池组电压")
        private BigDecimal batVoltage;     // 蓄电池电压 V (VBat)

        @Alias("ZA0003_进入地影区标志")
        private String tags;     // 蓄电池电压 V (VBat)

        @Alias("星上时间")
        private String sampleTime;     // 采样时间 h (t)

    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public  class BatteryVoltage {

        private BigDecimal qSum;   // 蓄电池容量

        private List<BatteryVoltageCalcParam> sampleList;     // 当圈数据
        private BatteryVoltageCalcParam last;     // 光照区数据

        public BatteryVoltage(BigDecimal qSum) {
            this.qSum = qSum;
            this.sampleList = new ArrayList<>();
        }

        private BigDecimal qEShadowBat;   // 地影区蓄电池容量 (qEShadowBat)
        private BigDecimal qLShadow;   // 离开地影区蓄电池容量 (qLShadow)
        private BigDecimal vt;   // 拟合电量与电压的关系 (vt)

        /**
         * 地影区蓄电池容量 (Q_E_Bat)
         * 公式：Qpv = Σ(NS0005_负载电流 * NS0002_母线电压 * t)
         */
        public void calculateQpv() {
            AtomicReference<BigDecimal> reference = new AtomicReference<>(BigDecimal.ZERO);
            sampleList.stream().filter(item -> ObjectUtil.isNotNull(item.getPvVoltage())).forEach(sample -> {
                // 功率 = 电压 * 电流 * 时间
                BigDecimal energy = sample.getPvVoltage().multiply(sample.getLoadCurrent()).multiply(NS_NET);
                reference.set(reference.get().add(energy).setScale(SCALE, RoundingMode.HALF_UP));
            });
            qEShadowBat = reference.get().divide(NS_NET_HOUR, SCALE, RoundingMode.HALF_UP);
            qLShadow = qSum.subtract(qEShadowBat).setScale(SCALE, RoundingMode.HALF_UP);
            vt = calcQvt(qLShadow);
            BigDecimal vpVt = last.getBatVoltage().subtract(vt).setScale(SCALE, RoundingMode.HALF_UP);
            BigDecimal cVP = last.getBatVoltage().multiply(BSC).setScale(SCALE, RoundingMode.HALF_UP);
            addProcessBuilder(String.format("======%s[%s]======", vpVt, cVP));
            // 时间范围是sampleList的第一个星上时间和最后一个的星上时间
            if (vpVt.compareTo(cVP) >= 0){
                addProcessBuilder("============异常========");
                throw new InvalidParamException("异常");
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


    // 测试示例
    @Override
    protected void runArgCalc(){
        //蓄电池组电压异常报警算法
        // 模拟采样数据（实际场景从卫星遥测数据中读取）
        String startKey = "0-阳照区", endKey = "1-地影区";
        AtomicInteger atomicInteger = new AtomicInteger();
        AtomicReference<BatteryVoltage> calcBatteryVoltage = new AtomicReference<>();
        List<BatteryVoltage> voltageList = new ArrayList<>();

        AtomicBoolean start = new AtomicBoolean();
        circle1Samples.forEach(sample -> {
            atomicInteger.incrementAndGet();
            if (StrUtil.isNotBlank(sample.getTags())) {
                if (!start.get() && endKey.equals(sample.getTags())) {
                    start.set(true);
                    BatteryVoltageCalcParam calcSample = beforeSample(startKey,atomicInteger.get(),circle1Samples);
                    BigDecimal calcQSum = calcQSum(calcSample.getBatVoltage());
                    BatteryVoltage batVoltage = new BatteryVoltage(calcQSum);
                    calcBatteryVoltage.set(batVoltage);
                    voltageList.add(batVoltage);
                    addProcessBuilder(String.format(" 蓄电池容量 Q_sun:%s " , calcQSum));
                } else if (startKey.equals(sample.getTags()) && start.get()) {
                    start.set(false);
                    calcBatteryVoltage.get().setLast(nextSample(atomicInteger.get(),circle1Samples));
                }
            }
           if (start.get() && ObjectUtil.isNotNull(sample.getPvVoltage())) {
                calcBatteryVoltage.get().getSampleList().add(sample);
            }
        });
        int calcResult = 0;
        try {
            for (BatteryVoltage batteryVoltage : voltageList) {
                batteryVoltage.calculateQpv();
            }
            // 都正常
        } catch (InvalidParamException e) {
            // 异常才需要组装数据并保存
            calcResult = 1;
        }
        setCalcResult(calcResult);
    }

    private static BatteryVoltageCalcParam beforeSample(String key, int idx, List<BatteryVoltageCalcParam> circle1Samples){
        boolean isHandle = false;
        for (int i = idx; i > 0 ; i--) {
            BatteryVoltageCalcParam sample =  circle1Samples.get(i);
            if(key.equals(sample.getTags())){
                isHandle = true;
            }
            if(isHandle && ObjectUtil.isNotNull(sample.getPvVoltage())){
                return sample;
            }
        }
        return null;
    }

    private static BatteryVoltageCalcParam nextSample(int idx, List<BatteryVoltageCalcParam> circle1Samples){
        for (int i = idx; i <= circle1Samples.size() ; i++) {
            BatteryVoltageCalcParam sample =  circle1Samples.get(i);
            if( ObjectUtil.isNotNull(sample.getPvVoltage())){
                return sample;
            }
        }
        return null;
    }


    private static MathContext MC = new MathContext(4);

    private static BigDecimal calcQvt(BigDecimal xOriginal) {

        // 多项式系数
        BigDecimal A1 = new BigDecimal("-0.1381");
        BigDecimal A2 = new BigDecimal("0.2033");
        BigDecimal A3 = new BigDecimal("0.3557");
        BigDecimal A4 = new BigDecimal("1.2170");
        BigDecimal A5 = new BigDecimal("24.9454");

        // 归一化参数
        BigDecimal MEAN = new BigDecimal("14.04");
        BigDecimal STD = new BigDecimal("7.728");


        // 1. 归一化处理: (x - mean) / std
        BigDecimal xNorm = xOriginal.subtract(MEAN, MC)
                .divide(STD, MC);

        // 2. 计算 xNorm 的各次幂
        BigDecimal x2 = xNorm.pow(2, MC);  // x²
        BigDecimal x3 = xNorm.pow(3, MC);  // x³
        BigDecimal x4 = xNorm.pow(4, MC);  // x⁴

        // 3. 计算多项式各项
        BigDecimal term1 = A1.multiply(x4, MC);   // A1 * x⁴
        BigDecimal term2 = A2.multiply(x3, MC);   // A2 * x³
        BigDecimal term3 = A3.multiply(x2, MC);   // A3 * x²
        BigDecimal term4 = A4.multiply(xNorm, MC);// A4 * x
        BigDecimal term5 = A5;                    // A5 (常数项)

        // 4. 求和
        BigDecimal result = term1.add(term2, MC)
                .add(term3, MC)
                .add(term4, MC)
                .add(term5, MC);

        return result;
    }

    private static BigDecimal calcQSum(BigDecimal xOriginal) {

        // 多项式系数
        BigDecimal P1 = new BigDecimal("-0.6649");
        BigDecimal P2 = new BigDecimal("-0.0983");
        BigDecimal P3 = new BigDecimal("9.1753");
        BigDecimal P4 = new BigDecimal("14.0848");

        // 归一化参数
        BigDecimal MEAN = new BigDecimal("25.05");
        BigDecimal STD = new BigDecimal("1.601");

        // 1. 归一化处理: (x - mean) / std
        BigDecimal xNorm = xOriginal.subtract(MEAN, MC).divide(STD, MC);


        // 计算精度（可根据需要调整）
        MathContext MC = new MathContext(20);

        // 2. 计算 xNorm 的各次幂
        BigDecimal x2 = xNorm.pow(2, MC);  // x²
        BigDecimal x3 = xNorm.pow(3, MC);  // x³

        // 3. 计算多项式各项
        BigDecimal term1 = P1.multiply(x3, MC);   // p1 * x³
        BigDecimal term2 = P2.multiply(x2, MC);   // p2 * x²
        BigDecimal term3 = P3.multiply(xNorm, MC);// p3 * x
        BigDecimal term4 = P4;                    // p4 (常数项)

        // 4. 求和
        BigDecimal result = term1.add(term2, MC)
                .add(term3, MC)
                .add(term4, MC);

        return result;
    }
}