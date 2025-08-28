package com.ht.cloud.utils;

import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import cn.hutool.http.Method;
import com.alibaba.fastjson.JSONObject;
import com.fasterxml.jackson.core.type.TypeReference;
import com.ht.cloud.model.bo.hy.ReqResult;
import com.ht.cloud.model.entity.BProviderServiceNotify;
import com.ht.cloud.model.enums.ReqContentTypeEnum;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.StrUtil;
import lombok.extern.slf4j.Slf4j;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Map;

@Slf4j
public class SatHttpUtil extends cn.hutool.http.HttpUtil {

    public static <T> T execute(BProviderServiceNotify serviceInfo, Object paramObj, Class<T> classType) {
        Method reqMethod = getHttpMethod(serviceInfo.getRequestMethod());
        ReqContentTypeEnum reqEnum = ReqContentTypeEnum.getEnum(serviceInfo.getContentType());
        StringBuffer sb = new StringBuffer(serviceInfo.getCallUrl());
        HttpRequest httpRequest = SatHttpUtil.createRequest(reqMethod, sb.toString());
        switch (reqEnum) {
            case APPEND_URL:
                sb.append(appendUrl(paramObj));
                httpRequest.setUrl(sb.toString());
                break;
            case OBJ_APPEND_URL:
                sb.append(appendObjUrl(paramObj));
                httpRequest.setUrl(sb.toString());
                break;
            case OBJ_APPEND_PARAM_URL:
                sb.append(appendObjParamUrl(paramObj));
                httpRequest.setUrl(sb.toString());
                break;
            case PARAM_JSON:
                String body = JacksonUtil.toJsonString(paramObj);
                httpRequest.body(body, "application/json");
                log.info("json 内容 {} ", body);
                break;
            default:
                break;
        }
        httpRequest.setConnectionTimeout(3000);
        httpRequest.addHeaders(JacksonUtil.parseObject(serviceInfo.getHeader(), new TypeReference<Map<String, String>>() {
        }));
        log.info("接口UTL#{}", httpRequest.getUrl());
        HttpResponse response = httpRequest.execute();
        if (response.isOk()) {
            String ret = response.body();
            log.info("接口返回#{}", ret);
            if (classType == null) {
                return null;
            }
            ReqResult<?> result = JacksonUtil.parseObject(ret, ReqResult.class);
            if (result.getStatus()) {
                return JacksonUtil.parseObject(JacksonUtil.toJsonString(result.getData()), classType);
            } else {
                log.error("接口返回失败#{}", ret);
            }
        }
        return null;
    }


    public static <T> T executeUrlJson(BProviderServiceNotify serviceInfo, List<String> urlParamObj, Object jsonParamObj, Class<T> classType) {
        Method reqMethod = getHttpMethod(serviceInfo.getRequestMethod());
        StringBuffer sb = new StringBuffer(serviceInfo.getCallUrl());
        sb.append(appendUrl(urlParamObj));
        HttpRequest httpRequest = SatHttpUtil.createRequest(reqMethod, sb.toString());
        httpRequest.setUrl(sb.toString());
        String body = JacksonUtil.toJsonString(jsonParamObj);
        httpRequest.body(body, "application/json");
        log.info("json 内容 {} ", body);
        httpRequest.setConnectionTimeout(10000);
        httpRequest.addHeaders(JacksonUtil.parseObject(serviceInfo.getHeader(), new TypeReference<Map<String, String>>() {
        }));
        log.info("接口UTL#{}", httpRequest.getUrl());
        HttpResponse response = httpRequest.execute();
        if (response.isOk()) {
            String ret = response.body();
            log.info("接口返回#{}", ret);
            ReqResult<?> result = JacksonUtil.parseObject(ret, ReqResult.class);
            if (result.getStatus()) {
                if (classType == null) {
                    return null;
                }
                return JacksonUtil.parseObject(JacksonUtil.toJsonString(result.getData()), classType);
            } else {
                log.error("接口返回失败#{}", ret);
            }
        }
        return null;
    }

    public static String executePostJson(String reqUrl, Object object) {
        Method reqMethod =Method.POST;
        HttpRequest httpRequest = SatHttpUtil.createRequest(reqMethod,reqUrl);
        String body = JacksonUtil.toJsonString(object);
        httpRequest.body(body, "application/json");
        log.info("json 内容 {} ", body);
        httpRequest.setConnectionTimeout(10000);
        log.info("接口UTL#{}", httpRequest.getUrl());
        HttpResponse response = httpRequest.execute();
        if (response.isOk()) {
            return response.body();
        }
        return null;
    }

    private static String appendUrl(Object paramObj) {
        StringBuffer paramUrl = new StringBuffer();
        String jsonStr = JacksonUtil.toJsonString(paramObj);
        JSONObject jsonObj = JSONObject.parseObject(jsonStr);
        Field[] fileds = paramObj.getClass().getDeclaredFields();
        for (Field filed : fileds) {
            Object obj = jsonObj.get(filed.getName());
            if (null != obj) {
                paramUrl.append("/").append(String.valueOf(obj));
            }
        }
        return paramUrl.toString();
    }

    private static String appendUrl(List<String> paramList) {
        StringBuffer paramUrl = new StringBuffer();
        for (String filed : paramList) {
            paramUrl.append("/").append(String.valueOf(filed));
        }
        return paramUrl.toString();
    }

    private static String appendObjUrl(Object paramObj) {
        StringBuffer paramUrl = new StringBuffer();
        Field[] fileds = paramObj.getClass().getDeclaredFields();
        for (Field filed : fileds) {
            try {
                filed.setAccessible(true);
                Object obj = filed.get(paramObj);
                if (null != obj) {
                    paramUrl.append("/")
                            .append(filed.getName())
                            .append("/")
                            .append(String.valueOf(obj));
                }
            } catch (Exception e) {
            }

        }
        return paramUrl.toString();
    }

    private static String appendObjParamUrl(Object paramObj) {
        StringBuffer paramUrl = new StringBuffer("?");
        Field[] fileds = paramObj.getClass().getDeclaredFields();
        for (Field filed : fileds) {
            try {
                filed.setAccessible(true);
                Object obj = filed.get(paramObj);
                if (null != obj) {
                    paramUrl.append(filed.getName())
                            .append("=")
                            .append(String.valueOf(obj))
                            .append("&");
                }
            } catch (Exception e) {
            }

        }
        return paramUrl.toString();
    }

    private static Method getHttpMethod(String method) {
        for (Method mth : Method.values()) {
            if (mth.name().equals(method)) {
                return mth;
            }
        }
        return null;
    }

}
