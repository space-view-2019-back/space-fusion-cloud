package com.ht.cloud.model.vo.vehicle;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ht.cloud.model.entity.BVehicleSensorData;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.Getter;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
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

    public static   BigDecimal ACCEL_AXIS_VAL = new BigDecimal("100000");

    public BVehicleSensorData transData() {
        BVehicleSensorData vehicleSensorData = new BVehicleSensorData();
        vehicleSensorData.setReportTime(time.plusHours(8));
        vehicleSensorData.setId(IdUtil.getSnowflakeNextId());
        vehicleSensorData.setCreatedAt(LocalDateTime.now());
        vehicleSensorData.setCarName(id);

        vehicleSensorData.setTemp1(calcVal(params1.get("笼外温度"),BigDecimal.TEN));
        vehicleSensorData.setTemp2(calcVal( params1.get("笼内温度"),BigDecimal.TEN));

        vehicleSensorData.setHumidity1(calcVal( params1.get("笼外湿度"),BigDecimal.TEN));
        vehicleSensorData.setHumidity2(calcVal( params1.get("笼内湿度"),BigDecimal.TEN));

        vehicleSensorData.setAccelAxisX1(calcVal( params1.get("笼内X轴ACC"),ACCEL_AXIS_VAL));
        vehicleSensorData.setAccelAxisY1(calcVal( params1.get("笼内Y轴ACC"),ACCEL_AXIS_VAL));
        vehicleSensorData.setAccelAxisZ1(calcVal( params1.get("笼内Z轴ACC"),ACCEL_AXIS_VAL));

        vehicleSensorData.setAccelAxisX2(calcVal( params1.get("笼外X轴ACC"),ACCEL_AXIS_VAL));
        vehicleSensorData.setAccelAxisY2(calcVal( params1.get("笼外Y轴ACC"),ACCEL_AXIS_VAL));
        vehicleSensorData.setAccelAxisZ2(calcVal( params1.get("笼外Z轴ACC"),ACCEL_AXIS_VAL));

        vehicleSensorData.setPm51(calcVal(params1.get("笼内洁净度传感器")));
        vehicleSensorData.setPm52(calcVal(params1.get("笼外洁净度传感器")));

        vehicleSensorData.setDehumidifierStatus(calcVal( params1.get("除湿机")).intValue());
        vehicleSensorData.setFfuStatus(calcVal( params1.get("FFU")).intValue());

        vehicleSensorData.setBatteryLevel(calcVal( params1.get("蓄电池组电量")));
        vehicleSensorData.setPowerMode(calcVal( params1.get("供电模式")).intValue());

//        Position position = JacksonUtil.parseObject(pos, Position.class);
//        if(ObjectUtil.isNotNull(position)){
//                vehicleSensorData.setGpsCode(position.getCode());
//                vehicleSensorData.setGpsDesc(LocationResultCodeEnum.fromCode(position.getCode()).getMessage());
//                vehicleSensorData.setLatitude(position.getLatitude());
//                vehicleSensorData.setLongitude(position.getLongitude());
//        }

        return vehicleSensorData;
    }

    private  BigDecimal calcVal( SensorValue sensorValue){
        if(ObjectUtil.isNotNull(sensorValue)){
           return sensorValue.getValue();
        }
        return BigDecimal.ZERO;
    }

    private  BigDecimal calcVal( SensorValue sensorValue, BigDecimal divisor){
        if(ObjectUtil.isNotNull(sensorValue)){
            try{
                return sensorValue.getValue().divide(divisor, 6, RoundingMode.HALF_UP);
            } catch (Exception ignored) {
            }
        }
        return BigDecimal.ZERO;  
    }

    public static void main(String[] args) {
        String json = "{\"id\":\"1号车\",\"time\":\"2025-12-19T09:18:40.526Z\",\"params1\":{\"笼外湿度\":{\"value\":528},\"笼内湿度\":{\"value\":519},\"笼外X轴ACC\":{\"value\":0},\"笼外Y轴ACC\":{\"value\":0},\"笼外Z轴ACC\":{\"value\":0},\"笼内X轴ACC\":{\"value\":0},\"笼内Y轴ACC\":{\"value\":0},\"笼内Z轴ACC\":{\"value\":0},\"笼外洁净度传感器\":{\"value\":33759},\"笼内洁净度传感器\":{\"value\":47507},\"笼外温度\":{\"value\":230},\"笼内温度\":{\"value\":223}},\"pos\":\"{\\\"code\\\":\\\"200\\\",\\\"latitude\\\":\\\"22.527998\\\",\\\"longitude\\\":\\\"113.935776\\\"}\"}";

        String[] parts = json.split("(?=\\{\"id\":)");

        for (String part : parts) {
            // split 可能会在开头产生一个空字符串（如果字符串正好以分隔符开头），需要过滤掉
            if (!part.isEmpty()) {
                System.out.println("分割结果: " + part);
            }
        }

//        int bytes = json.getBytes(StandardCharsets.UTF_8).length;
//        VehicleSensorDataVO vehicleSensorDataVO = JacksonUtil.parseObject(json, VehicleSensorDataVO.class);
//        BVehicleSensorData bVehicleSensorData =  vehicleSensorDataVO.transData();
    }

}
