package com.ht.cloud.thread.algorithmCalculator;

import com.ht.cloud.model.enums.algorithmCalc.AlgorithmTypeEnum;
import com.ht.cloud.model.vo.algorithmCalc.FindAlgorithmVo;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.BiFunction;

/**
 * 算法计算线程工厂
 * <p>新增算法类型时，只需在 REGISTRY 中注册对应的线程构造器，无需修改业务逻辑</p>
 */
public final class AlgorithmCalculatorFactory {

    private static final Map<AlgorithmTypeEnum, BiFunction<FindAlgorithmVo, Long, Runnable>> REGISTRY
            = new EnumMap<>(AlgorithmTypeEnum.class);

    static {
        REGISTRY.put(AlgorithmTypeEnum.BATTERY_VOLTAGE,          BatteryVoltageCalculatorThread::new);
        REGISTRY.put(AlgorithmTypeEnum.SATELLITE_ENERGY,         SatelliteEnergyCalculatorThread::new);
        REGISTRY.put(AlgorithmTypeEnum.SATELLITE_ENERGY_AVERAGE, PastDayEnergyBalanceCalculatorThread::new);
    }

    private AlgorithmCalculatorFactory() {}

    /**
     * 根据算法类型创建对应的计算线程（每次调用均返回新实例）
     *
     * @throws IllegalArgumentException 算法类型未在注册表中注册
     */
    public static Runnable create(AlgorithmTypeEnum type, FindAlgorithmVo vo, Long satelliteId) {
        BiFunction<FindAlgorithmVo, Long, Runnable> factory = REGISTRY.get(type);
        if (factory == null) {
            throw new IllegalArgumentException("AlgorithmCalculatorFactory: 未找到算法类型对应的线程实现: " + type);
        }
        return factory.apply(vo, satelliteId);
    }

    /**
     * 判断该算法类型是否在注册表中
     */
    public static boolean supports(AlgorithmTypeEnum type) {
        return type != null && REGISTRY.containsKey(type);
    }
}
