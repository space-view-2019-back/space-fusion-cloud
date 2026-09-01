package com.ht.cloud.service;

import com.ht.cloud.model.vo.DataTransTaskVerifyVO;

import java.io.InputStream;
import java.time.LocalDateTime;
import java.util.Map;

/**
 * 数传圈次核对服务
 * 将上传的 Excel 数传计划与数据库 b_data_transmission_task 记录进行时间/数量核对，
 * 并提供 Excel 卫星标识与数据库代号映射配置的读写（存储于 d_custom_dict）
 */
public interface IDataTransTaskVerifyService {

    /**
     * Excel 数传圈次核对
     *
     * @param in           Excel 文件流
     * @param startTime    核对开始时间
     * @param endTime      核对结束时间
     * @param sendDingTalk 是否发送钉钉通知
     * @return 核对结果
     */
    DataTransTaskVerifyVO verify(InputStream in, LocalDateTime startTime, LocalDateTime endTime, boolean sendDingTalk);

    /**
     * 获取卫星代号映射（Excel卫星代号 -> 数据库代号）
     */
    Map<String, String> getSatelliteCodeMapping();

    /**
     * 更新卫星代号映射（Excel卫星代号 -> 数据库代号）
     */
    void updateSatelliteCodeMapping(Map<String, String> mapping);

    /**
     * 获取卫星名称映射（Excel卫星名称 -> 数据库代号）
     */
    Map<String, String> getSatelliteNameMapping();

    /**
     * 更新卫星名称映射（Excel卫星名称 -> 数据库代号）
     */
    void updateSatelliteNameMapping(Map<String, String> mapping);
}
