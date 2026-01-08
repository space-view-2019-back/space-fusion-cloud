package com.ht.cloud.model.vo.vehicle;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ht.cloud.model.entity.BVehicleSensorData;
import com.sf.core.utils.JacksonUtil;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.Getter;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Data
public class VehicleSensorDataVO {


    /**
     * 车辆ID
     */
    private String id;

    /**
     * 数据接收UTC时间
     */
    @JsonFormat(pattern = DatePattern.UTC_MS_PATTERN)
    private LocalDateTime time;

    // 动态传感器
    private Map<String, SensorValue> params1;

    // 注意：先用 String 接 pos
    private String pos;


    @Data
    public static class SensorValue {
        private BigDecimal value;
    }

    @Data
    public static class Position {
        private String code;
        private BigDecimal latitude;
        private BigDecimal longitude;
    }


    /**
     * 状态码枚举：
     * "200"-成功
     * "1344"-查询位置信息失败
     * "1345"-不支持基站定位
     * "1346"-基站服务正在初始化
     * "1347"-位置信息正在更新
     */
    @Getter
    @AllArgsConstructor
    public static enum LocationResultCodeEnum {

        SUCCESS("200", "成功"),
        QUERY_LOCATION_FAILED("1344", "查询位置信息失败"),
        CELL_LOCATION_NOT_SUPPORTED("1345", "不支持基站定位"),
        CELL_SERVICE_INITIALIZING("1346", "基站服务正在初始化"),
        LOCATION_UPDATING("1347", "位置信息正在更新"),

        UNKNOWN("-1", "未知状态码");

        private final String code;
        private final String message;

        private static final Map<String, LocationResultCodeEnum> CODE_MAP =
                Arrays.stream(values()).collect(Collectors.toMap(LocationResultCodeEnum::getCode, Function.identity(), (a, b) -> a));

        public static LocationResultCodeEnum fromCode(String code) {
            if (code == null) return UNKNOWN;
            return CODE_MAP.getOrDefault(code, UNKNOWN);
        }

    }

    public static   BigDecimal ONE_THOUSAND = new BigDecimal("1000");

    public BVehicleSensorData transData() {
        BVehicleSensorData vehicleSensorData = new BVehicleSensorData();
        vehicleSensorData.setReportTime(time.plusHours(8));
        vehicleSensorData.setId(IdUtil.getSnowflakeNextId());
        vehicleSensorData.setCreatedAt(LocalDateTime.now());
        vehicleSensorData.setCarName(id);
        vehicleSensorData.setTemp1(params1.get("温度1").getValue().divide(BigDecimal.TEN, 6, RoundingMode.HALF_UP));
        vehicleSensorData.setTemp2(params1.get("温度2").getValue().divide(BigDecimal.TEN, 6, RoundingMode.HALF_UP));
        vehicleSensorData.setHumidity1(params1.get("湿度1").getValue().divide(BigDecimal.TEN, 6, RoundingMode.HALF_UP));
        vehicleSensorData.setHumidity2(params1.get("湿度2").getValue().divide(BigDecimal.TEN, 6, RoundingMode.HALF_UP));

        vehicleSensorData.setAccelAxisX1(params1.get("三轴X轴ACC1").getValue().divide(ONE_THOUSAND, 6, RoundingMode.HALF_UP));
        vehicleSensorData.setAccelAxisY1(params1.get("三轴Y轴ACC1").getValue().divide(ONE_THOUSAND, 6, RoundingMode.HALF_UP));
        vehicleSensorData.setAccelAxisZ1(params1.get("三轴Z轴ACC1").getValue().divide(ONE_THOUSAND, 6, RoundingMode.HALF_UP));

        vehicleSensorData.setAccelAxisX2(params1.get("三轴X轴ACC2").getValue().divide(ONE_THOUSAND, 6, RoundingMode.HALF_UP));
        vehicleSensorData.setAccelAxisY2(params1.get("三轴Y轴ACC2").getValue().divide(ONE_THOUSAND, 6, RoundingMode.HALF_UP));
        vehicleSensorData.setAccelAxisZ2(params1.get("三轴Z轴ACC2").getValue().divide(ONE_THOUSAND, 6, RoundingMode.HALF_UP));

        vehicleSensorData.setPm51(params1.get("洁净度传感器1").getValue());
        vehicleSensorData.setPm52(params1.get("洁净度传感器2").getValue());

        Position position = JacksonUtil.parseObject(pos, Position.class);
        if(ObjectUtil.isNotNull(position)){
            vehicleSensorData.setGpsCode(position.getCode());
            vehicleSensorData.setGpsDesc(LocationResultCodeEnum.fromCode(position.getCode()).getMessage());
            vehicleSensorData.setLatitude(position.getLatitude());
            vehicleSensorData.setLongitude(position.getLongitude());
        }
        return vehicleSensorData;
    }



    public static void main(String[] args) {
        String json = "{\"id\":\"1号车\",\"time\":\"2025-12-13T11:17:21.012Z\",\"params1\":{\"温度1\":{\"value\":206},\"温度2\":{\"value\":207},\"湿度1\":{\"value\":499},\"湿度2\":{\"value\":487},\"三轴X轴ACC1\":{\"value\":51053},\"三轴Y轴ACC1\":{\"value\":35903},\"三轴Z轴ACC1\":{\"value\":62611},\"三轴X轴ACC2\":{\"value\":8728},\"三轴Y轴ACC2\":{\"value\":63515},\"三轴Z轴ACC2\":{\"value\":63296},\"洁净度传感器1\":{\"value\":0},\"洁净度传感器2\":{\"value\":0}},\"pos\":\"{\\\"code\\\":\\\"200\\\",\\\"latitude\\\":\\\"23.113085\\\",\\\"longitude\\\":\\\"113.006775\\\"}\"}";
        VehicleSensorDataVO vehicleSensorDataVO = JacksonUtil.parseObject(json, VehicleSensorDataVO.class);
        BVehicleSensorData bVehicleSensorData =  vehicleSensorDataVO.transData();
    }

}
