package com.ht.cloud.service.impl;

import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.model.entity.DCustomDict;
import com.ht.cloud.dao.mapper.DCustomDictMapper;
import com.ht.cloud.service.IDCustomDictService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.utils.JacksonUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * <p>
 *  服务实现类
 * </p>
 *
 * @author chenpeihua
 * @since 2025-03-26
 */
@Slf4j
@Service
public class DCustomDictServiceImpl extends ServiceImpl<DCustomDictMapper, DCustomDict> implements IDCustomDictService {

    public String getValue(String labelName) {
        return this.lambdaQuery().eq(DCustomDict::getLabel, labelName).one().getValue();
    }

    @Override
    public String getPromptsValue(String labelName) {
        labelName = "MEETING_PROMPTS_" +labelName;
        log.info("提示词 KEY {}",labelName);
        DCustomDict customDict = lambdaQuery().eq(DCustomDict::getLabel,labelName).one();
        if(ObjectUtil.isNull(customDict)){
            throw  new InvalidParamException("异常提示词代号！！！"+labelName);
        }
        return  customDict.getValue();
    }

    @Override
    public <T> T getObject(String labelName, Class<T> clazz) {
        DCustomDict customDict =  this.lambdaQuery().eq(DCustomDict::getLabel, labelName).one();
        if(ObjectUtil.isNull(customDict)
                || ObjectUtil.isEmpty(customDict.getValue())){
            throw  new RuntimeException("字典配置异常： "+labelName);
        }
        return JacksonUtil.parseObject(customDict.getValue(), clazz);
    }

    @Override
    public void setValue(String labelName, String value) {
        DCustomDict dCustomDict = this.lambdaQuery().eq(DCustomDict::getLabel, labelName).one();
        if (dCustomDict == null) {
            dCustomDict = new DCustomDict();
            dCustomDict.setLabel(labelName);
            dCustomDict.setValue(value);
            this.save(dCustomDict);
        } else {
            dCustomDict.setValue(value);
            this.updateById(dCustomDict);
        }
    }

    public String getName(String labelName) {
        return this.lambdaQuery().eq(DCustomDict::getLabel, labelName).one().getName();
    }

}
