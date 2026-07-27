package com.ht.cloud.factory;

import com.ht.cloud.model.dto.algorithmCalc.AlgorithmCalcDTO;
import com.ht.cloud.model.enums.algorithmCalc.AlgorithmTypeEnum;
import com.ht.cloud.model.vo.algorithmCalc.FindAlgorithmVo;
import com.ht.cloud.thread.algCalc.*;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.Function;

/**
 * 算法计算线程工厂
 * <p>新增算法类型时，只需在 REGISTRY 中注册对应的线程构造器，无需修改业务逻辑</p>
 */
public final class AlgorithmCalculatorFactory {

    private static final Map<AlgorithmTypeEnum, Function<AlgorithmCalcDTO, ArgCalcBase>> REGISTRY
            = new EnumMap<>(AlgorithmTypeEnum.class);

    static {
        REGISTRY.put(AlgorithmTypeEnum.BATTERY_VOLTAGE,             BatteryVoltageCalculator::new);
        REGISTRY.put(AlgorithmTypeEnum.SATELLITE_ENERGY,            SatelliteEnergyCalculator::new);
        REGISTRY.put(AlgorithmTypeEnum.SATELLITE_ENERGY_AVERAGE,    PastDayEnergyBalanceCalculator::new);
        REGISTRY.put(AlgorithmTypeEnum.SOLAR_ARRAY_CURRENT_FAULT,   SolarArrayCurrentFaultAnalyzer::new);
        REGISTRY.put(AlgorithmTypeEnum.SAT_LOCATE_ALGORITHM,        SatelliteAnomalyLocateCalculator::new);
        REGISTRY.put(AlgorithmTypeEnum.SUN_SENSOR_CROSS_DIAGNOSIS,   SunSensorCrossDiagnosisCalculator::new);
        REGISTRY.put(AlgorithmTypeEnum.SUN_SENSOR_A_DIAGNOSIS,        SunSensorCrossDiagnosisCalculator::new);
        REGISTRY.put(AlgorithmTypeEnum.SUN_SENSOR_B_DIAGNOSIS,        SunSensorCrossDiagnosisCalculator::new);
    }

    private AlgorithmCalculatorFactory() {}

    /**
     * 根据算法对象创建对应的计算线程（每次调用均返回新实例）
     *
     * @throws IllegalArgumentException 算法类型未在注册表中注册
     */
    public static ArgCalcBase create(AlgorithmCalcDTO dto) {
        FindAlgorithmVo vo = dto.getAlgorithmVo();
        AlgorithmTypeEnum type = vo == null ? null : vo.getAlgorithmType();
        Function<AlgorithmCalcDTO, ArgCalcBase> factory = REGISTRY.get(type);
        if (factory == null) {
            throw new IllegalArgumentException("AlgorithmCalculatorFactory: 未找到算法类型对应的线程实现: " + type);
        }
        return factory.apply(dto);
    }

    /**
     * 判断该算法类型是否在注册表中
     */
    public static boolean supports(AlgorithmTypeEnum type) {
        return type != null && REGISTRY.containsKey(type);
    }

}
