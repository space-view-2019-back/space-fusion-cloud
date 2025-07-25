package com.ht.cloud.util;

import cn.hutool.core.date.TimeInterval;
import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import cn.hutool.http.Method;
import com.ht.cloud.utils.SatHttpUtil;
import lombok.extern.slf4j.Slf4j;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
public class PythonHttpUtil {

    static private String HTTP_URL = "http://127.0.0.1:8711/";

    public static void initReqUrl(String url) {
        HTTP_URL = url;
    }

    @SuppressWarnings("unchecked")
    public static Map<String, BigDecimal> calcSolarInfo(long dateTime, BigDecimal lonCenter, BigDecimal latCenter, BigDecimal[] satInfo) {
        Map<String, Object> param = new HashMap<>();
        param.put("dateTime", dateTime);
        param.put("lonCenter", lonCenter);
        param.put("latCenter", latCenter);
        param.put("satInfo", satInfo);
        return executJson("calcSolarInfo", param, HashMap.class);
    }

    public static BigDecimal[] ridgeRegres(List<BigDecimal[]> xArray, List<BigDecimal> yArray) {
        Map<String, Object> param = new HashMap<>();
        param.put("xArray", xArray);
        param.put("yArray", yArray);
        return executJson("ridgeRegres", param, BigDecimal[].class);
    }

    public static BigDecimal linalgNorm(BigDecimal[] arrayInfo) {
        Map<String, Object> param = new HashMap<>();
        param.put("arrayInfo", arrayInfo);
        return executJson("linalgNorm", param, BigDecimal.class);
    }


    public static BigDecimal[][] eci2ecef(BigDecimal utcTime) {
        Map<String, Object> param = new HashMap<>();
        param.put("utcTime", utcTime.toString());
        return executJson("eci2ecef", param, BigDecimal[][].class);
    }

    public static BigDecimal[] ecef2geodetic(BigDecimal x, BigDecimal y, BigDecimal z) {
        Map<String, Object> param = new HashMap<>();
        param.put("x", x);
        param.put("y", y);
        param.put("z", z);
        return executJson("ecef2geodetic", param, BigDecimal[].class);
    }

    public static double[] calcTransform(BigDecimal[] latLonList, int width) {
        Map<String, Object> param = new HashMap<>();
        param.put("width", width);
        param.put("latInfo", latLonList);
        return executJson("calcTransform", param, double[].class);
    }

    public static <T> T executJson(String path, Object jsonParamObj, Class<T> classType) {
        TimeInterval timer = DateUtil.timer();
        Method reqMethod = Method.POST;
        StringBuffer sb = new StringBuffer(HTTP_URL);
        sb.append(path);
        HttpRequest httpRequest = SatHttpUtil.createRequest(reqMethod, sb.toString());
        httpRequest.setUrl(sb.toString());
        String body = JacksonUtil.toJsonString(jsonParamObj);
        httpRequest.body(body, "application/json");
//        log.info("json 内容 {} ", body);
        httpRequest.setConnectionTimeout(10000);
        HttpResponse response = httpRequest.execute();
        if (response.isOk()) {
            String ret = response.body();
//            log.info("UTL#{} 接口返回耗时 {} ms",httpRequest.getUrl(),timer.interval());
            try {
                return JacksonUtil.parseObject(ret, classType);
            } catch (Exception e) {
                log.error("参数解析异常");
            }
        } else {
            log.error("接口返回失败#{}", httpRequest.getUrl());
        }
        return null;
    }


}
