package com.ht.cloud.utils;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.http.HttpUtil;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.jayway.jsonpath.JsonPath;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.utils.DateUtil;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * @program: sat-manager-cloud
 * @description: OpenWeather调用相关方法
 * @author: JiachengLai
 * @create: 2021-12-22
 **/

public class OpenWeatherUtil {

    private static final String appId = "64b3b658d503f7576de5f67e2a6953dc";

    /**
     * 目标地点
     *
     * @param lat      纬度
     * @param lon      经度
     * @param includes 需要展示的天气数据，current、minutely、hourly、daily、alerts
     */
    public static String getWeatherData(Double lat, Double lon, String[] includes) {
        List<String> excludesOptions = new ArrayList<String>() {{
            add("current");
            add("minutely");
            add("hourly");
            add("daily");
            add("alerts");
        }};
        /* 校验选项 */
        for (String include : includes) {
            if (!excludesOptions.contains(include)) {
               throw new InvalidParamException(String.format("不存在的include选项%s", include));
            }
        }

        /* 取差集 */
        excludesOptions.removeAll(Arrays.asList(includes));

        String url = String.format("https://api.openweathermap.org/data/2.5/onecall?lat=%s&lon=%s&appid=%s&lang=zh_cn&exclude=%s",
                lat, lon, appId, String.join(",", excludesOptions));
        return HttpUtil.get(url, 3000);
    }


    /**
     * 获取目标地点云量数据，含小时级数据（2天），日级数据（7天）
     *
     * @param lat 纬度
     * @param lon 经度
     */
    public static List<CloudData> getCloudData(Double lat, Double lon) {
        String responseJson = OpenWeatherUtil.getWeatherData(lat, lon, new String[]{"hourly", "daily"});
        List<CloudData> cloudDataList = new ArrayList<>();
        /* 获取小时级云量 */
        List<Map<String, String>> hourlyDataList = JsonPath.read(responseJson, "$.hourly");
        hourlyDataList.forEach(weatherData -> {
            long ts = Long.parseLong(String.valueOf(weatherData.get("dt"))) * 1000;
            LocalDateTime time = DateUtil.toLocalDateTime(ts);
            Double clouds = Double.valueOf(String.valueOf(weatherData.get("clouds")));
            CloudData cloudData = new CloudData(time, clouds);
            cloudDataList.add(cloudData);
        });
        /* 获取日级云量 */
        List<Map<String, String>> dailyWeatherDataList = JsonPath.read(responseJson, "$.daily");
        dailyWeatherDataList.forEach(weatherData -> {
            long ts = Long.parseLong(String.valueOf(weatherData.get("dt"))) * 1000;
            LocalDateTime time = DateUtil.toLocalDateTime(ts);
            Double clouds = Double.valueOf(String.valueOf(weatherData.get("clouds")));
            CloudData cloudData = new CloudData(time, clouds);
            cloudDataList.add(cloudData);
        });
        return cloudDataList;
    }

    /**
     * 获取离指定时间最近的目标地点云量数据，含小时级数据（2天），日级数据（7天）
     *
     * @param lat 纬度
     * @param lon 经度
     */
    public static CloudData getCloudData(LocalDateTime time, Double lat, Double lon) {
//        List<CloudData> cloudDataList = getCloudData(lat, lon);
//        List<CloudData> sortedCloudDataList = cloudDataList.stream()
//                .sorted(Comparator.comparing(e -> Math.abs(Duration.between(time, e.getTime()).getSeconds())))
//                .toList();
//
//        return sortedCloudDataList.get(0);
        return getVcwCloudData(time, lat, lon);
    }


    public static CloudData getVcwCloudData(LocalDateTime time, Double lat, Double lon) {
        String hour = LocalDateTimeUtil.format(time, "HH") + ":00:00", day = LocalDateTimeUtil.format(time, DatePattern.NORM_DATE_PATTERN);
        // 纬度 精度 日期
        String getUrl = String.format("https://weather.visualcrossing.com/VisualCrossingWebServices/rest/services/timeline/%s,%s/%s?key=PWDPR5BN6KV5PMPQK34PS4KTJ", lat, lon, day);

        String retJson = HttpUtil.get(getUrl);

        JSONArray dayArray = JSONObject.parseObject(retJson).getJSONArray("days");
        for (int dayIdx = 0; dayIdx < dayArray.size(); dayIdx++) {
            JSONObject dayObject = dayArray.getJSONObject(dayIdx);

            JSONArray hourArray = dayObject.getJSONArray("hours");
            for (int hourIdx = 0; hourIdx < hourArray.size(); hourIdx++) {

                JSONObject hourObject = hourArray.getJSONObject(hourIdx);
                if (hour.equals(hourObject.getString("datetime"))) {
                    return new CloudData(LocalDateTimeUtil.parse(day + hour, "yyyy-MM-ddHH:mm:ss"), hourObject.getDouble("cloudcover"));
                }
            }
        }
        return null;
    }

    @Data
    @AllArgsConstructor
    public static class CloudData {
        /**
         * 数据时间
         */
        private LocalDateTime time;

        /**
         * 位置云量
         */
        private Double cloud;
    }

    public static void main(String[] args) {
//        OpenWeatherUtil.getCloudData(DateUtil.toLocalDateTime("2021-12-29 12:07:09"), 22.52, 113.92);
        System.out.println(getVcwCloudData(LocalDateTime.now(), 22.2400, 113.4300));
    }
}
