package com.ht.cloud.service.impl;

import cn.hutool.core.util.ObjectUtil;
import com.fasterxml.jackson.core.type.TypeReference;
import com.ht.cloud.constant.SatRedisGlobalConstant;
import com.ht.cloud.exception.ParamDataNullException;
import com.ht.cloud.model.entity.BParam;
import com.ht.cloud.model.entity.BParamData;
import com.ht.cloud.service.ICustomRedisService;
import com.sf.core.service.impl.RedisServiceImpl;
import com.sf.core.utils.JacksonUtil;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * @program: sat-manager-cloud
 * @description: redis操作实现类
 * @author: JiachengLai
 * @create: 2022-06-20
 **/
@Service
@Primary
public class CustomRedisServiceImpl extends RedisServiceImpl implements ICustomRedisService {
    @Override
    public Map<Long, BParam> getIdBParamMap() {
        Map<Long, BParam> idBParamMap = new HashMap<>();
        hGetAll(SatRedisGlobalConstant.HASH_SMC_HEALTHMONITOR_PARAM_PARAMID).forEach((paramId, paramJson) -> {
            idBParamMap.put(Long.valueOf(paramId.toString()), JacksonUtil.parseObject(paramJson, BParam.class));
        });
        return idBParamMap;
    }

    @Override
    public BParam getBParam(Long paramId) {
        Object paramJson = hGet(SatRedisGlobalConstant.HASH_SMC_HEALTHMONITOR_PARAM_PARAMID, paramId.toString());
        return JacksonUtil.parseObject(paramJson, BParam.class);
    }

    @Override
    public BParam getBParam(Long satelliteId, String paramCode) {
        Object paramJson = hGet(
                String.format(SatRedisGlobalConstant.HASH_SMC_TELEMETRY_BPARAM_SATELLITEID_PARACODE_BPARAM, satelliteId)
                , paramCode);
        return JacksonUtil.parseObject(paramJson, BParam.class);
    }

    @Override
    public BParamData getBParamData(Long satelliteId, String paramCode) {
        BParam param = getBParam(satelliteId, paramCode.toUpperCase());
        return getBParamData(param.getId());
    }

    @Override
    public BParamData getBParamData(BParam param) {
        return getBParamData(param.getId());
    }

    @Override
    public BParamData getBParamData(Long paramId) {
        Object paramDataObj = hGet(SatRedisGlobalConstant.HASH_SMC_HEALTHMONITOR_PARAMDATA_PARAMID, String.valueOf(paramId));
        return JacksonUtil.parseObject(paramDataObj, BParamData.class);
    }

    @Override
    public BParamData getDelayedBParamData(BParam param) {
        return getDelayedBParamData(param.getId());
    }

    @Override
    public BParamData getDelayedBParamData(Long paramId) {
        Object paramDataObj = hGet(SatRedisGlobalConstant.HASH_SMC_HEALTHMONITOR_PARAMDATA_PARAMID_DELAYED, String.valueOf(paramId));
        return JacksonUtil.parseObject(paramDataObj, BParamData.class);
    }

    @Override
    public Double getParamValue(Long satelliteId, String paramCode) {
        BParamData paramData = getBParamData(satelliteId, paramCode);
        if (ObjectUtil.isNull(paramData)) {
            return null;
        }
        return paramData.getParamValue();
    }

    @Override
    public Double getParamValueStrictly(Long satelliteId, String paramCode) throws ParamDataNullException {
        Double paramValue = getParamValue(satelliteId, paramCode);
        if (ObjectUtil.isNull(paramValue)) {
            throw new ParamDataNullException(satelliteId, paramCode);
        }
        return paramValue;
    }

    @Override
    public List<BParam> getPkgParams(Long satelliteId, String pkgCode) {
        Object pkgParams = hGet(String.format(SatRedisGlobalConstant.HASH_SMC_TELEMETRY_BPARAM_SATELLITEID_PKGCODE_BPARAMS, satelliteId), pkgCode);
        if (ObjectUtil.isNull(pkgParams)) {
            return null;
        }
        return JacksonUtil.parseObject(pkgParams.toString(), new TypeReference<List<BParam>>() {
        });
    }
}
