package com.ht.cloud.model.enums.algorithmCalc;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import com.ht.cloud.model.dto.algorithmCalc.OrbitEvolutionAnalysisDTO;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

@Getter
@AllArgsConstructor
public enum AlgorithmTypeEnum {


    /**
     * 1 - 蓄电池趋势预测
     */
    BATTERY_VOLTAGE(1, "蓄电池趋势预测"),

    /**
     * 2 - 能量平衡判定
     */
    SATELLITE_ENERGY(2, "能量平衡判定"),

    /**
     * 3 - 能量平衡判定(平均法)
     */
    SATELLITE_ENERGY_AVERAGE(3, "能量平衡判定(平均法)"),

    /**
     * 4 - 太阳电池阵电流异常判定
     */
    SOLAR_ARRAY_CURRENT_FAULT(4, "太阳电池阵电流异常判定"),

    /**
     * 5 - 轨道周期
     */
    ORBIT_PERIOD(5, "轨道周期"),

    /**
     * 6 - 轨道半长轴衰减率
     */
    ORBIT_SEIMAJOR_AXIS_DECAY_RATE(6, "轨道半长轴衰减率"),

    /**
     * 7 - 轨道纬度幅角角速率
     */
    ORBIT_ARGUMENT_OF_LATITUDE_RATE(7, "轨道纬度幅角角速率"),

    /**
     * 8 - 轨道面进动速率
     */
    ORBIT_PLANE_PRECESSION_RATE(8, "轨道面进动速率"),

    /**
     * 9 - 轨道降交点地方时漂移率
     */
    ORBIT_DESCENDING_NODE_LOCAL_TIME_DRIFT_RATE(9, "轨道降交点地方时漂移率"),

    /**
     * 10 - 地影时长
     */
    EARTH_SHADOW_DURATION(10, "地影时长"),

    /**
     * 11 - 地影最大值
     */
    EARTH_SHADOW_MAX(11, "地影最大值"),

    /**
     * 12 - 地影最小值
     */
    EARTH_SHADOW_MIN(12, "地影最小值"),

    /**
     * 13 - 地影平均值
     */
    EARTH_SHADOW_AVG(13, "地影平均值"),

    /**
     * 14 - 连续光照时长
     */
    CONTINUOUS_SUNLIGHT_DURATION(14, "连续光照时长"),

    /**
     * 15 - 最大光照时长
     */
    MAX_SUNLIGHT_DURATION(15, "最大光照时长"),

    /**
     * 16 - 轨道寿命
     */
    ORBIT_LIFETIME(16, "轨道寿命"),

    /**
     * 17 - 任务寿命
     */
    MISSION_LIFETIME(17, "任务寿命"),

    /**
     * 18 - 延长任务寿命
     */
    EXTENDED_MISSION_LIFETIME(18, "延长任务寿命"),

    /**
     * 19 - 延长轨道寿命
     */
    EXTENDED_ORBIT_LIFETIME(19, "延长轨道寿命"),

    /**
     * 20 - 星上异常定位算法
     */
    SAT_LOCATE_ALGORITHM(20, "星上异常定位算法"),

    /**
     * 21-太敏A,B交叉诊断
     */
    SUN_SENSOR_CROSS_DIAGNOSIS(21, "太敏A,B交叉诊断"),

    /**
     * 22 - 太敏A诊断
     */
    SUN_SENSOR_A_DIAGNOSIS(22, "太敏A诊断"),

    /**
     * 23 - 太敏B诊断
     */
    SUN_SENSOR_B_DIAGNOSIS(23, "太敏B诊断"),

    ;

    @EnumValue
    @JsonValue
    private Integer type;

    private String desc;

    @JsonCreator
    public static AlgorithmTypeEnum getEnum(Integer type) {
        AlgorithmTypeEnum[] enums = AlgorithmTypeEnum.values();
        for (AlgorithmTypeEnum temp : enums) {
            if (temp.getType().equals(type)) {
                return temp;
            }
        }
        return null;
    }

    /**
     * 把所有type值都放在一个list中，String Object List
     */
    public static List<Object> getTypeList() {
        return List.of(BATTERY_VOLTAGE.getType().toString(), SATELLITE_ENERGY.getType().toString(), SATELLITE_ENERGY_AVERAGE.getType().toString());
    }

    /**
     * 本算法的包id返回方法，返回-101L
     */
    public static long getPackageId() {
        return -101L;
    }

    /**
     * 枚举类型与 OrbitEvolutionAnalysisDTO 字段的映射关系
     */
    private static final Map<AlgorithmTypeEnum, Function<OrbitEvolutionAnalysisDTO, Double>> ORBIT_PARAM_FIELD_MAPPING = Map.ofEntries(
            Map.entry(ORBIT_PERIOD,                              OrbitEvolutionAnalysisDTO::getOrbitPeriod),
            Map.entry(ORBIT_SEIMAJOR_AXIS_DECAY_RATE,           OrbitEvolutionAnalysisDTO::getSmaDecayRate),
            Map.entry(ORBIT_ARGUMENT_OF_LATITUDE_RATE,          OrbitEvolutionAnalysisDTO::getArgLatRate),
            Map.entry(ORBIT_PLANE_PRECESSION_RATE,              OrbitEvolutionAnalysisDTO::getPrecessionRate),
            Map.entry(ORBIT_DESCENDING_NODE_LOCAL_TIME_DRIFT_RATE, OrbitEvolutionAnalysisDTO::getDnLtDriftRate),
            Map.entry(EARTH_SHADOW_DURATION,                    OrbitEvolutionAnalysisDTO::getEclipseDuration),
            Map.entry(EARTH_SHADOW_MAX,                         OrbitEvolutionAnalysisDTO::getMaxEclipse),
            Map.entry(EARTH_SHADOW_MIN,                         OrbitEvolutionAnalysisDTO::getMinEclipse),
            Map.entry(EARTH_SHADOW_AVG,                         OrbitEvolutionAnalysisDTO::getAvgEclipse),
            Map.entry(CONTINUOUS_SUNLIGHT_DURATION,             OrbitEvolutionAnalysisDTO::getContSunlight),
            Map.entry(MAX_SUNLIGHT_DURATION,                    OrbitEvolutionAnalysisDTO::getMaxSunlight),
            Map.entry(ORBIT_LIFETIME,                           OrbitEvolutionAnalysisDTO::getOrbitLifetime),
            Map.entry(MISSION_LIFETIME,                         OrbitEvolutionAnalysisDTO::getMissionLifetime),
            Map.entry(EXTENDED_MISSION_LIFETIME,                OrbitEvolutionAnalysisDTO::getExtMissionLifetime),
            Map.entry(EXTENDED_ORBIT_LIFETIME,                  OrbitEvolutionAnalysisDTO::getExtOrbitLifetime)
    );

    /**
     * OrbitEvolutionAnalysisDTO public 静态方法对外暴露
     * @param type
     * @param dto
     * @return
     */
    public static Double orbitParamExtractValue(AlgorithmTypeEnum type, OrbitEvolutionAnalysisDTO dto) {
        Function<OrbitEvolutionAnalysisDTO, Double> fn = ORBIT_PARAM_FIELD_MAPPING.get(type);
        return fn != null ? fn.apply(dto) : null;
    }


    /**
     * 获取带单位的值字符串
     * @param algorithmResultDesc 单位
     * @param value 轨道演化分析实际值
     * @return 格式化的值字符串，如 "90.5 s"，如果值为null则返回 "--"
     */
    public static String orbitParamExtractValueWithUnit(String algorithmResultDesc, BigDecimal value) {
        if (value == null) {
            return "--";
        }
        DecimalFormat df = new DecimalFormat("#.#####");
        return df.format(value) + " " + algorithmResultDesc;
    }


    /**
     * 返回5-19的枚举List
     */
    public static List<AlgorithmTypeEnum> getOrbitAlgorithmTypeList() {
        return List.of(
                ORBIT_PERIOD,
                ORBIT_SEIMAJOR_AXIS_DECAY_RATE,
                ORBIT_ARGUMENT_OF_LATITUDE_RATE,
                ORBIT_PLANE_PRECESSION_RATE,
                ORBIT_DESCENDING_NODE_LOCAL_TIME_DRIFT_RATE,
                EARTH_SHADOW_DURATION,
                EARTH_SHADOW_MAX,
                EARTH_SHADOW_MIN,
                EARTH_SHADOW_AVG,
                CONTINUOUS_SUNLIGHT_DURATION,
                MAX_SUNLIGHT_DURATION,
                ORBIT_LIFETIME,
                MISSION_LIFETIME,
                EXTENDED_MISSION_LIFETIME,
                EXTENDED_ORBIT_LIFETIME
        );
    }

    /**
     * 返回太敏诊断类算法枚举List(21-23)
     */
    public static List<AlgorithmTypeEnum> getSunSensorAlgorithmTypeList() {
        return List.of(
                SUN_SENSOR_CROSS_DIAGNOSIS,
                SUN_SENSOR_A_DIAGNOSIS,
                SUN_SENSOR_B_DIAGNOSIS
        );
    }

}
