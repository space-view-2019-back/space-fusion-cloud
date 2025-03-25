package com.sf.core.model.bo.api;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;


@Slf4j

@Data
@NoArgsConstructor
public class ServiceApi {

    /**
     * 微服务名
     */
    private String service;

    /**
     * 请求API集合
     */

    private List<RequestApi> requestApiList;

    public ServiceApi(String service) {
        this.service = service;
        this.requestApiList = new ArrayList<>();
    }
}
