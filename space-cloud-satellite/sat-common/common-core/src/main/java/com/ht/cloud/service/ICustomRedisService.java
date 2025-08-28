package com.ht.cloud.service;

import com.ht.cloud.exception.ParamDataNullException;
import com.ht.cloud.model.entity.BParam;
import com.ht.cloud.model.entity.BParamData;
import com.sf.core.service.IRedisService;

import java.util.List;
import java.util.Map;

/**
 * @program: sat-manager-cloud
 * @description: redis操作Service
 * @author: JiachengLai
 * @create: 2022-06-20
 **/

public interface ICustomRedisService extends IRedisService {
    /**
     * 获取key-paramId value-BParam对象的Map
     */
    Map<Long, BParam> getIdBParamMap();

    /**
     * 获取BParam
     */
    BParam getBParam(Long paramId);

    /**
     * 获取BParam
     */
    BParam getBParam(Long satelliteId, String paramCode);

    /**
     * 获取BParamData
     */
    BParamData getBParamData(Long satelliteId, String paramCode);

    /**
     * 获取BParamData
     */
    BParamData getBParamData(BParam param);

    /**
     * 获取BParamData
     */
    BParamData getBParamData(Long paramId);

    /**
     * 获取延遥BParamData（主要用于计算延遥的关联计算参数，例如温度）
     */
    BParamData getDelayedBParamData(BParam param);

    /**
     * 获取延遥BParamData
     */
    BParamData getDelayedBParamData(Long paramId);

    /**
     * 获取遥测参数工程值
     */
    Double getParamValue(Long satelliteId, String paramCode);

    /**
     * 获取遥测参数工程值严格模式，值为空直接抛异常
     */
    Double getParamValueStrictly(Long satelliteId, String paramCode) throws ParamDataNullException;

    /**
     * 根据遥测包代号获取遥测包参数
     */
    List<BParam> getPkgParams(Long satelliteId, String pkgCode);
}