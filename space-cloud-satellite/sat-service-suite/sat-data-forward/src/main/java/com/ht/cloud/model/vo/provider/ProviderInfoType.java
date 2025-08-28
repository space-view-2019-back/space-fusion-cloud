package com.ht.cloud.model.vo.provider;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
@AllArgsConstructor
public class ProviderInfoType {

    /**
     * 信息类型
     */
    private String type;

    /**
     * 配置详情
     */
    private List<BProviderFrameConfig> handle;

    public ProviderInfoType(String type) {
        this.type = type;
        handle = new ArrayList<>();
    }
}
