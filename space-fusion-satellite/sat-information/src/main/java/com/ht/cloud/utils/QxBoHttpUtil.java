package com.ht.cloud.utils;

import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import cn.hutool.http.HttpUtil;
import cn.hutool.http.Method;
import com.alibaba.fastjson.JSONObject;
import com.ht.cloud.model.dto.SatelliteErrorMonitorDTO;
import com.sf.core.utils.JacksonUtil;
import lombok.extern.slf4j.Slf4j;

import java.util.HashMap;
import java.util.Map;

@Slf4j
public class QxBoHttpUtil {

    private static String TOKEN = "";



    private static void initToken(SatelliteErrorMonitorDTO monitorDTO) {
        Map<String, Object> paramMap = new HashMap<>();
        paramMap.put("username", monitorDTO.getReqUser());
        paramMap.put("password", monitorDTO.getReqPwd());
        String responseRet = doPostJson("【用户登录】",monitorDTO.getReqHost(), "space-fusion-basic/user/login", paramMap);
        JSONObject jsonObject = JSONObject.parseObject(responseRet);
        Boolean status = jsonObject.getBoolean("status");
        if (!status) {
            throw  new RuntimeException("<<<<<<获取Token失败>>>>>");
        }
        TOKEN = jsonObject.getJSONObject("info").getString("token");
        log.info("token获取正常");
//        TOKEN = "b5huIilqyVd6jfLPYZVtRvYNbqK7E6GsBKVgDugFAur3VUVZb3KlWCcq0CghsgTcXWUou95ywsogy5EzFmcQLBxehv554wCzlm4PX8SgmACoxJNL0NjX4jrzxFzVsOfL";
    }



    public static String doPostJson(String urlHost, String desc,String urlString, Object paramMap) {
        HttpRequest httpRequest = HttpUtil.createRequest(Method.POST, urlHost + urlString);
        String body = JacksonUtil.toJsonString(paramMap);
        log.info("{},接口UTL#{}", desc, httpRequest.getUrl());
        log.info("请求参数 #{}", body);

        httpRequest.body(body, "application/json");
        httpRequest.header("Authorization",TOKEN);
        httpRequest.setConnectionTimeout(2000);
        HttpResponse response = httpRequest.execute();
        if (response.isOk()) {
            String responseRet = response.body();
            log.info("接口返回#{}", responseRet);
            JSONObject jsonObject = JSONObject.parseObject(responseRet);
            Boolean status = jsonObject.getBoolean("status");
            if (!status) {
                String errorMsg = jsonObject.getString("msg");
                log.error(" 调用失败: {}",errorMsg);
            }
            return response.body();
        }
        log.error(" 调用失败: ");
        return null;
    }

    public static String doPostJsonExp(SatelliteErrorMonitorDTO monitorDTO,String desc,String urlString, Object paramMap) {
        try{
            initToken(monitorDTO);
            return   doPostJson(monitorDTO.getReqHost(), desc,urlString,paramMap);
        }catch (Exception e){
            log.error("调用失败 ",e);
        }
        return null;
    }

    public static String errorMonitor(SatelliteErrorMonitorDTO monitorDTO, String message) {
        Map<String,String> reqMap = Map.of("type","s","message",message);
        return doPostJsonExp(monitorDTO,"【星上故障分析】","sat-telemetry-processing/telemetryFrame/playBackObsDat", reqMap);
    }

}
