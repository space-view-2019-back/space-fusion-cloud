package com.ht.cloud.service.impl;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.dao.mapper.BPackageMapper;
import com.ht.cloud.model.bo.pkg.CustomPackageTime;
import com.ht.cloud.model.entity.BPackage;
import com.ht.cloud.service.IBPackageService;
import com.sf.core.utils.JacksonUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author JiachengLai
 * @since 2021-03-24
 */
@Service
@DS("pgMaster")
public class BPackageServiceImpl extends ServiceImpl<BPackageMapper, BPackage> implements IBPackageService {

    @Autowired
    private BPackageMapper packageMapper;


    @Autowired
    private RestTemplate restTemplate;


    @Override
    public CustomPackageTime getCustomPkgConfig(Long satelliteId, String pkgDesc) {
        Map<String,CustomPackageTime> packageTimeMap = JacksonUtil.jsonToMap(packageMapper.getCustomPkgConfig(),String.class,CustomPackageTime.class);
        return packageTimeMap.get(satelliteId+pkgDesc);
    }

    /**
     * 动态调用微服务
     *
     * @param reqUrl 服务名 + 路由地址 (sat-information/tcpService/test2)
     * @return
     */
    @Override
    public String callService(String reqUrl, Map<String, String> formData) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity< Map<String, String>> request = new HttpEntity<>(formData, headers);
        // 发送POST请求并获取响应
        String url = "http://" + reqUrl;
        return restTemplate.postForObject(url, request, String.class);
    }

    public static void main(String[] args) {
        Map<String,CustomPackageTime> packageTimeMap = new HashMap<>();
        packageTimeMap.put("GNSS定位广播",new CustomPackageTime(2,4,-1,-1,1.0));
        packageTimeMap.put("姿态广播",new CustomPackageTime(2,4,6,3,0.001));
        System.out.println(JacksonUtil.toJsonString(packageTimeMap));

    }
}
