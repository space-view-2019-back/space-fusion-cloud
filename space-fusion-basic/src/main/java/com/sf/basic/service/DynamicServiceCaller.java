package com.sf.basic.service;


/**
 * 动态调用服务
 * <p>
 * 在业务逻辑代码中，通过服务名称来动态调用其他微服务。
 */

import cn.dev33.satoken.stp.StpUtil;
import com.alibaba.fastjson.JSONObject;
import com.sf.basic.model.bo.excel.ExportExcelConfig;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;

import java.util.Collections;
import java.util.Map;

@Service
public class DynamicServiceCaller {

    @Autowired
    private RestTemplate restTemplate;

    /**
     * 动态调用微服务
     *
     * @param reqUrl 服务名 + 路由地址 (sat-information/tcpService/test2)
     * @return
     */
    public String callService(String reqUrl, JSONObject jsonObject) {
        MultiValueMap<String, String> formData = new LinkedMultiValueMap<>();
        jsonObject.forEach((key, val) -> {
            formData.put(key, Collections.singletonList(String.valueOf(val)));
        });
        return callService(reqUrl,formData);
    }

    /**
     * 动态调用微服务
     *
     * @param reqUrl 服务名 + 路由地址 (sat-information/tcpService/test2)
     * @return
     */
    public String callService(String reqUrl, Map<String, String> paramMap) {
        MultiValueMap<String, String> formData = new LinkedMultiValueMap<>();
        paramMap.forEach((key, val) -> {
            formData.put(key, Collections.singletonList(val));
        });
        return callService(reqUrl,formData);
    }

    public String callService(String reqUrl,MultiValueMap<String, String> formData) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        // 这里为了兼容部分接口，把token值传过去
        headers.add("Authorization", StpUtil.getTokenValue());
        HttpEntity<MultiValueMap<String, String>> request = new HttpEntity<>(formData, headers);
        // 发送POST请求并获取响应
        String url = "http://" + reqUrl;
        return restTemplate.postForObject(url, request, String.class);
    }



    /**
     * 根据excel的配置，动态调用微服务
     *
     * @param config excel 配置
     * @return
     */
    public String callService(ExportExcelConfig config, JSONObject jsonObject) {


        return callService(config.getReqUrl() + config.getReqPrams(), jsonObject);
    }

}