package com.ht.cloud.config.function.base;

import cn.hutool.core.util.ObjectUtil;
import com.googlecode.aviator.runtime.function.AbstractVariadicFunction;
import com.googlecode.aviator.runtime.type.AviatorBoolean;
import com.googlecode.aviator.runtime.type.AviatorObject;
import com.ht.cloud.cache.CacheManager;
import com.ht.cloud.model.bo.ParamVerifyInfo;
import com.ht.cloud.model.entity.BParamData;
import com.ht.cloud.model.enums.ParamJudgeTypeEnum;
import com.sf.core.utils.ArrayUtil;
import com.sf.core.utils.JacksonUtil;
import lombok.extern.slf4j.Slf4j;

import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Slf4j
public abstract class BaseFunction extends AbstractVariadicFunction {

    protected ParamVerifyInfo getVerifyInfo(Map<String, Object> env, AviatorObject... args) {
        ParamVerifyInfo dto = ParamVerifyInfo.builder()
                .paramId(args[0].numberValue(env).longValue())
                .userId(args[1].numberValue(env).longValue())
                .build();
        dto.setParam(CacheManager.getBParam(dto.getParamId()));
        dto.setParamData(CacheManager.getCurrentParamData(dto.getUserId(), dto.getParamId()));
        dto.setValueList(Stream.of(ArrayUtil.sub(args, 2, args.length))
                .map(item -> item.getValue(env)).collect(Collectors.toList()));
        return dto;
    }

    protected BParamData getHistoryParamData(ParamVerifyInfo verifyDTO) {
        BParamData preParamData = CacheManager.getPreParamData(verifyDTO.getUserId(), verifyDTO.getParamId());
        if (ObjectUtil.isNull(preParamData)) {
            return null;
        }
        return preParamData;
    }

    /**
     * (单个)表达式满足触发条件，返回true
     *
     * @param env
     * @param args
     * @return
     */
    @Override
    public AviatorObject variadicCall(Map<String, Object> env, AviatorObject... args) {
        ParamVerifyInfo verifyDTO = getVerifyInfo(env, args);
        try {
            return AviatorBoolean.valueOf(verify(verifyDTO));
        } catch (NullPointerException e) {
            log.error("{} 未找到参数值 {}", getName(), verifyDTO.getParam().getParaCode());
            return AviatorBoolean.FALSE;
        } catch (Exception e) {
            CacheManager.getCurrentParamData(verifyDTO.getUserId(), verifyDTO.getParamId());
            log.error("校验错误 " + getName() + "详情：" + JacksonUtil.toJsonString(verifyDTO), e);
            return AviatorBoolean.FALSE;
        }
    }

    abstract protected boolean verify(ParamVerifyInfo verifyDTO);

    abstract protected ParamJudgeTypeEnum judgeType();

    public String getName() {
        return judgeType().getCode();
    }
}
