package com.ht.cloud.thread.algorithmCalculator;

import cn.hutool.core.annotation.Alias;
import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.cache.CacheManager;
import com.ht.cloud.model.entity.BAlgorithmCalcRecord;
import com.ht.cloud.model.entity.BParam;
import com.ht.cloud.model.entity.BParamData;
import com.ht.cloud.model.entity.SAlgorithm;
import com.ht.cloud.model.enums.TelemetryTypeEnum;
import com.ht.cloud.model.enums.TimeTypeEnum;
import com.ht.cloud.service.IBAlgorithmCalcRecordService;
import com.ht.cloud.service.IBParamDataService;
import com.sf.core.utils.DateUtil;
import com.sf.core.utils.ExcelUtils;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.SpringUtil;
import com.sf.core.utils.StrUtil;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;

/**
 * 卫星5圈能量平衡计算工具类
 * 核心功能：计算太阳电池输出、负载消耗、电池充电能量，以及/5圈能量裕量
 */
public class SatelliteEnergyCalculatorThread extends Thread {

    // 能量计算精度（保留4位小数）
    private static final int SCALE = 4;

    private static final BigDecimal NS_NET = new BigDecimal(2),NS_NET_HOUR = new BigDecimal(3600);
//    private static final BigDecimal Test = new BigDecimal(1.7);


    List<SatelliteEnergyParam> circle1Samples = new ArrayList<>();

    private IBParamDataService paramDataService;

    private IBAlgorithmCalcRecordService algorithmCalcRecordService;

    private Long satelliteId;

    private SAlgorithm algorithm;


    public SatelliteEnergyCalculatorThread(SAlgorithm algorithm, Long satelliteId){
        this.algorithm = algorithm;
        this.satelliteId = satelliteId;
        this.paramDataService = SpringUtil.getBean(IBParamDataService.class);
        this.algorithmCalcRecordService = SpringUtil.getBean(IBAlgorithmCalcRecordService.class);
    }

    private void initData(){

        BParam paramNS0003 = CacheManager.getBParam(satelliteId, "NS0003");
        BParam paramNS0002 = CacheManager.getBParam(satelliteId, "NS0002");
        BParam paramNS0004 = CacheManager.getBParam(satelliteId, "NS0004");
        BParam paramNS0005 = CacheManager.getBParam(satelliteId, "NS0005");
        BParam paramNS0001 = CacheManager.getBParam(satelliteId, "NS0001");
        BParam paramZA0003 = CacheManager.getBParam(satelliteId, "ZA0003");

        /* 参数校验 */
        Long[] paramIds = Arrays.asList(paramNS0003.getId(), paramNS0002.getId(), paramNS0004.getId(),
                paramNS0005.getId(), paramNS0001.getId(), paramZA0003.getId()).toArray(Long[]::new);
        // 当前时间
        LocalDateTime now = LocalDateTime.now();
        // 一天前的这个时间
        LocalDateTime yesterday = now.minusDays(1);
        LocalDateTime[] searchTimeRange = new LocalDateTime[]{yesterday, now};

        TelemetryTypeEnum[] paramTypes = new TelemetryTypeEnum[]{TelemetryTypeEnum.REALTIME};

        TimeTypeEnum queryTimeType = TimeTypeEnum.SATELLITE_TIME;

        /* 历史数据查询 */
        List<BParamData> paramDatas = this.paramDataService.queryFromPackage(paramIds,
                queryTimeType, paramTypes,
                false, searchTimeRange[0], searchTimeRange[1]);
        Map<String, List<BParamData>> paramDatasMap = paramDatas.stream()
                .collect(Collectors.groupingBy(item -> DateUtil.formatByDefault(item.getSatelliteTime())));

        paramDatasMap.forEach((satelliteTime, paramDataList) -> {
            Optional<BParamData> paramDataNS0003Opt = paramDataList.stream().filter(item -> "NS0003".equals(item.getParaCode())).findFirst();
            if (!paramDataNS0003Opt.isPresent()) {
                return;
            }
            BParamData paramDataNS0003 = paramDataNS0003Opt.get();
            SatelliteEnergyParam param = new SatelliteEnergyParam();
            param.setPvCurrent(new BigDecimal(paramDataNS0003.getParamValueDetail()));

            Optional<BParamData> paramDataNS0002Opt = paramDataList.stream().filter(item -> "NS0002".equals(item.getParaCode())).findFirst();
            if (!paramDataNS0002Opt.isPresent()) {
                return;
            }
            BParamData paramDataNS0002 = paramDataNS0002Opt.get();
            param.setPvVoltage(new BigDecimal(paramDataNS0002.getParamValueDetail()));

            Optional<BParamData> paramDataNS0004Opt = paramDataList.stream().filter(item -> "NS0004".equals(item.getParaCode())).findFirst();
            if (!paramDataNS0004Opt.isPresent()) {
                return;
            }
            BParamData paramDataNS0004 = paramDataNS0004Opt.get();
            param.setBusVoltage(new BigDecimal(paramDataNS0004.getParamValueDetail()));

            Optional<BParamData> paramDataNS0005Opt = paramDataList.stream().filter(item -> "NS0005".equals(item.getParaCode())).findFirst();
            if (!paramDataNS0005Opt.isPresent()) {
                return;
            }
            BParamData paramDataNS0005 = paramDataNS0005Opt.get();
            param.setLoadCurrent(new BigDecimal(paramDataNS0005.getParamValueDetail()));

            Optional<BParamData> paramDataNS0001Opt = paramDataList.stream().filter(item -> "NS0001".equals(item.getParaCode())).findFirst();
            if (!paramDataNS0001Opt.isPresent()) {
                return;
            }
            BParamData paramDataNS0001 = paramDataNS0001Opt.get();
            param.setBatVoltage(new BigDecimal(paramDataNS0001.getParamValueDetail()));

            Optional<BParamData> paramDataZA0003Opt = paramDataList.stream().filter(item -> "ZA0003".equals(item.getParaCode())).findFirst();
            if (!paramDataZA0003Opt.isPresent()) {
                return;
            }
            BParamData paramDataZA0003 = paramDataZA0003Opt.get();
            param.setTags(paramDataZA0003.getParamValueDetail());

            param.setSampleTime(satelliteTime);

            this.circle1Samples.add(param);
        });
    }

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
    public void run() {

        initData();

        // 模拟采样数据（实际场景从卫星遥测数据中读取）
//        List<SatelliteEnergyParam> circle1Samples = ExcelUtils.readerSheetData(new FileInputStream("C:\\Users\\wh\\Documents\\能量平衡判定算法输入单\\能量平衡判定.xlsx"), "历史遥测数据", SatelliteEnergyParam.class);
        String startKey = "0-阳照区", endKey ="1-地影区";

//        SatelliteEnergyCalculatorThread calculator = new SatelliteEnergyCalculatorThread();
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
            BigDecimal qpv = this.calculateQpv(data);
            BigDecimal qload = this.calculateQload(data);
            BigDecimal qBat = this.calculateQBat(data);
            BigDecimal qsum = this.calculateQsum(qpv, qload, qBat);

            System.out.println(count.get()+ ": 太阳电池输出能量 Qpv: " + qpv + " Wh");
            System.out.println(count.get()+ ": 负载消耗能量 Qload: " + qload + " Wh");
            System.out.println(count.get()+ ": 蓄电池充电能量 QBat: " + qBat + " Wh");
            System.out.println(count.get()+ ": 能量裕量 Qsum: " + qsum + " Wh");
            fiveCircleQsum.add(qsum);
            System.out.println("=========================================");
            
        });

        // 模拟5圈裕量，计算总平衡（实际需传入5圈的qsum）
        BigDecimal q5sum = this.calculateQ5sum(fiveCircleQsum);
        System.out.println("5圈总能量裕量 Q5sum: " + q5sum + " Wh");
        System.out.println("能量平衡判断: " + (q5sum.compareTo(BigDecimal.ZERO) >= 0 ? "平衡（不亏电）" : "不平衡（亏电）"));

        boolean isBalance = q5sum.compareTo(BigDecimal.ZERO) >= 0;
        BAlgorithmCalcRecord record = new BAlgorithmCalcRecord();
        record.setAlgorithmId(algorithm.getId());
        record.setSatelliteId(satelliteId);
        record.setAlgorithmType(algorithm.getAlgorithmType());
        record.setCreateTime(LocalDateTime.now());
        record.setCalcProcessData(JacksonUtil.toJsonString(fiveCircleQsum));
        record.setCalcDate(LocalDate.now());
        if(!isBalance){
            record.setCalcResult(new BigDecimal(1));
        } else {
            record.setCalcResult(new BigDecimal(0));
        }
        algorithmCalcRecordService.save(record);
    }
}