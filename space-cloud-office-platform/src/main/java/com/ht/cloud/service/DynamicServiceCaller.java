package com.ht.cloud.service;


/**
 * 动态调用服务
 * <p>
 * 在业务逻辑代码中，通过服务名称来动态调用其他微服务。
 */

import cn.dev33.satoken.stp.StpUtil;
import com.alibaba.fastjson.JSONObject;
import com.ht.cloud.enums.ProcessStatusEnum;
import com.sf.core.model.bo.process.ProcessCallbackBO;
import com.sf.core.model.bo.process.SubmitProcessBO;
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



    /**
     * 动态调用微服务
     *
     * @param submitProcessBO
     * @return
     */
    public String callService(SubmitProcessBO submitProcessBO, Long processId, ProcessStatusEnum processStatus, String authorization) {
        ProcessCallbackBO processCallbackBO = new ProcessCallbackBO(processId,submitProcessBO.getCallbackData());
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        // 这里为了兼容部分接口，把token值传过去
        headers.add("Authorization", authorization);
        HttpEntity<ProcessCallbackBO> request = new HttpEntity<>(processCallbackBO, headers);
        String serviceUrl  =  null;

        switch (processStatus) {
            case REVOKED -> {
                serviceUrl = submitProcessBO.getCancelCallbackUrl();
            }
            case COMPLETED -> {
                serviceUrl = submitProcessBO.getSuccessCallbackUrl();
            }
            case REJECTED -> {
                serviceUrl = submitProcessBO.getFailCallbackUrl();
            }
        }
        // 发送POST请求并获取响应
        String url = "http://" + serviceUrl;
        return restTemplate.postForObject(url, request, String.class);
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


}