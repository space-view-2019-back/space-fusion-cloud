package com.ht.cloud.thread.algorithmCalculator;

import cn.hutool.core.annotation.Alias;
import cn.hutool.core.util.ObjectUtil;
import com.sf.core.utils.ExcelUtils;
import com.sf.core.utils.StrUtil;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

/**
 * 卫星5圈能量平衡计算工具类
 * 核心功能：计算太阳电池输出、负载消耗、电池充电能量，以及/5圈能量裕量
 */
public class SatelliteEnergyCalculatorThread {

    // 能量计算精度（保留4位小数）
    private static final int SCALE = 4;

    private static final BigDecimal NS_NET = new BigDecimal(2),NS_NET_HOUR = new BigDecimal(3600);
//    private static final BigDecimal Test = new BigDecimal(1.7);

    /**
     * 能量采样数据实体类
     * 存储每一次采样的电压、电流、时间等核心参数
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SatelliteEnergyParam {

        @Alias("NS0003_太阳电池阵输出电流")
        private BigDecimal pvCurrent;      // 太阳电池方阵输出电流 A (Ipv)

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

        // 计算充电电流 = 母线总电流 - 负载电流 (IBat)
        public BigDecimal getBatChargeCurrent() {
            return getBusVoltage().subtract(loadCurrent).setScale(SCALE, RoundingMode.HALF_UP);
        }

    }

    /**
     * 计算太阳电池方阵输出总能量 (Qpv)
     * 公式：Qpv = Σ(Vpv * Ipv * t)
     */
    public BigDecimal calculateQpv(List<SatelliteEnergyParam> circleSamples) {
        AtomicReference<BigDecimal> reference = new AtomicReference<>(BigDecimal.ZERO);
        circleSamples.stream().filter(item-> ObjectUtil.isNotNull(item.getPvVoltage())).forEach(sample->{
            // 功率 = 电压 * 电流 * 时间
            BigDecimal energy =  sample.getPvVoltage().multiply(sample.getPvCurrent()).multiply(NS_NET);
            reference.set(reference.get().add(energy).setScale(SCALE, RoundingMode.HALF_UP));
        });
        return reference.get().divide(NS_NET_HOUR, SCALE, RoundingMode.HALF_UP);
    }

    /**
     * 计算光照区负载消耗能量 (Qload)
     * 公式：Qload = Σ(VBus * Iload * t)
     */
    public BigDecimal calculateQload(List<SatelliteEnergyParam> circleSamples) {
        AtomicReference<BigDecimal> reference = new AtomicReference<>(BigDecimal.ZERO);
        circleSamples.stream().filter(item-> ObjectUtil.isNotNull(item.getPvVoltage())).forEach(sample->{
            // 功率 = 电压 * 电流 * 时间
            BigDecimal energy =  sample.getPvVoltage().multiply(sample.getLoadCurrent()).multiply(NS_NET);
            reference.set(reference.get().add(energy).setScale(SCALE, RoundingMode.HALF_UP));
        });
        return reference.get().divide(NS_NET_HOUR, SCALE, RoundingMode.HALF_UP);
    }

    /**
     * 计算蓄电池充电总能量 (QBat)
     * 公式：QBat = Σ(VBat * IBat * t) （IBat = 母线总电流 - 负载电流）
     */
    public BigDecimal calculateQBat(List<SatelliteEnergyParam> circleSamples) {
        AtomicReference<BigDecimal> reference = new AtomicReference<>(BigDecimal.ZERO);
        circleSamples.stream().filter(item-> ObjectUtil.isNotNull(item.getPvVoltage())).forEach(sample->{
            // 蓄电池充电总能量 = 电压 * 充电电流 * 时间
            BigDecimal energy =  sample.getBatVoltage().multiply(sample.getBatChargeCurrent()).multiply(NS_NET);
            reference.set(reference.get().add(energy).setScale(SCALE, RoundingMode.HALF_UP));
        });
        return reference.get().divide(NS_NET_HOUR, SCALE, RoundingMode.HALF_UP);
    }

    /**
     * 计算能量裕量 (Qsum)
     * 公式：Qsum = Qpv - Qload - QBat
     */
    public BigDecimal calculateQsum(BigDecimal qpv, BigDecimal qload, BigDecimal qBat) {
        return qpv.subtract(qload).subtract(qBat).setScale(SCALE, RoundingMode.HALF_UP);
    }


    /**
     * 计算5圈总能量裕量 (Q5sum)，判断能量是否平衡
     * @param circleQsumList 5圈的能量裕量列表
     * @return 5圈总裕量；返回值≥0表示能量平衡，<0表示亏电
     */
    public BigDecimal calculateQ5sum(List<BigDecimal> circleQsumList) {
        BigDecimal q5sum = BigDecimal.ZERO;
        for (BigDecimal qsum : circleQsumList) {
            q5sum = q5sum.add(qsum).setScale(SCALE, RoundingMode.HALF_UP);
        }
        return q5sum;
    }

    // 测试示例
    public static void main(String[] args) throws FileNotFoundException {

        // 模拟采样数据（实际场景从卫星遥测数据中读取）
        List<SatelliteEnergyParam> circle1Samples = ExcelUtils.readerSheetData(new FileInputStream("C:\\Users\\wh\\Documents\\能量平衡判定算法输入单\\能量平衡判定.xlsx"), "历史遥测数据", SatelliteEnergyParam.class);
        String startKey = "0-阳照区", endKey ="1-地影区";

        SatelliteEnergyCalculatorThread calculator = new SatelliteEnergyCalculatorThread();
        List<List<SatelliteEnergyParam>> groupList = new ArrayList<>();
        List<SatelliteEnergyParam> circle1Sample  = new ArrayList<>();

        AtomicBoolean start = new AtomicBoolean();
        circle1Samples.forEach(sample->{
            circle1Sample.add(sample);
            if(StrUtil.isNotBlank(sample.getTags())){
                if(endKey.equals(sample.getTags())){
                    start.set(true);
                }else if(startKey.equals(sample.getTags()) && start.get()){
                    start.set(false);
                    List<SatelliteEnergyParam> addData  = new ArrayList<>();
                    circle1Sample.removeLast();
                    addData.addAll(circle1Sample);
                    groupList.add(addData);

                    circle1Sample.clear();
                    circle1Sample.add(sample);
                }
            }
        });

        List<BigDecimal> fiveCircleQsum = new ArrayList<>();
        AtomicInteger count = new AtomicInteger();
        groupList.forEach(data->{
            if(count.incrementAndGet() > 5){
                return;
            }

            // 计算各项能量
            BigDecimal qpv = calculator.calculateQpv(data);
            BigDecimal qload = calculator.calculateQload(data);
            BigDecimal qBat = calculator.calculateQBat(data);
            BigDecimal qsum = calculator.calculateQsum(qpv, qload, qBat);

            System.out.println(count.get()+ ": 太阳电池输出能量 Qpv: " + qpv + " Wh");
            System.out.println(count.get()+ ": 负载消耗能量 Qload: " + qload + " Wh");
            System.out.println(count.get()+ ": 蓄电池充电能量 QBat: " + qBat + " Wh");
            System.out.println(count.get()+ ": 能量裕量 Qsum: " + qsum + " Wh");
            fiveCircleQsum.add(qsum);
            System.out.println("=========================================");
            
        });

        // 模拟5圈裕量，计算总平衡（实际需传入5圈的qsum）
        BigDecimal q5sum = calculator.calculateQ5sum(fiveCircleQsum);
        System.out.println("5圈总能量裕量 Q5sum: " + q5sum + " Wh");
        System.out.println("能量平衡判断: " + (q5sum.compareTo(BigDecimal.ZERO) >= 0 ? "平衡（不亏电）" : "不平衡（亏电）"));
    }
}