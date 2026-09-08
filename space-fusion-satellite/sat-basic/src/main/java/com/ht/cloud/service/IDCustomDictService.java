package com.ht.cloud.service;

import com.ht.cloud.model.entity.DCustomDict;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.Map;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author Wh
 * @since 2025-03-12
 */
public interface IDCustomDictService extends IService<DCustomDict> {

    String getValue(String labelName);

    String getDemoURL(String demoName);

    /**
     * 读取字典映射配置（value 为 JSON 格式的 Map），未配置时返回空Map
     *
     * @param label 字典label
     * @return 映射配置
     */
    Map<String, String> getDictMapping(String label);

    /**
     * 更新字典映射配置，不存在则新增
     *
     * @param label   字典label
     * @param name    字典名称（新增时使用）
     * @param mapping 映射配置
     */
    void updateDictMapping(String label, String name, Map<String, String> mapping);
}
