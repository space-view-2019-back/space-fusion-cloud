package com.ht.cloud.service.impl;

import com.ht.cloud.constant.SatCustomDictGlobalConstant;
import com.ht.cloud.model.entity.DCustomDict;
import com.ht.cloud.dao.mapper.DCustomDictMapper;
import com.ht.cloud.service.IDCustomDictService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.StrUtil;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author Wh
 * @since 2025-03-12
 */
@Service
public class DCustomDictServiceImpl extends ServiceImpl<DCustomDictMapper, DCustomDict> implements IDCustomDictService {

    /**
     * @param labelName
     * @return
     */
    @Override
    public String getValue(String labelName) {
        return this.lambdaQuery()
                .eq(DCustomDict::getLabel, labelName).one().getValue();
    }

    @Override
    public String getDemoURL(String demoName) {
        return    JacksonUtil.jsonToMap(getValue(SatCustomDictGlobalConstant.SATELLITE_DEMO_CONFIG),String.class,String.class).get(demoName);
    }

    /**
     * 读取字典映射配置，未配置时返回空Map
     */
    @Override
    public Map<String, String> getDictMapping(String label) {
        DCustomDict dict = this.lambdaQuery().eq(DCustomDict::getLabel, label).one();
        if (dict == null || StrUtil.isBlank(dict.getValue())) {
            return new HashMap<>();
        }
        return JacksonUtil.jsonToMap(dict.getValue(), String.class, String.class);
    }

    /**
     * 更新字典映射配置，不存在则新增
     */
    @Override
    public void updateDictMapping(String label, String name, Map<String, String> mapping) {
        String value = JacksonUtil.toJsonString(mapping);
        DCustomDict dict = this.lambdaQuery().eq(DCustomDict::getLabel, label).one();
        if (dict == null) {
            this.save(new DCustomDict().setName(name).setLabel(label).setValue(value));
        } else {
            this.lambdaUpdate().eq(DCustomDict::getLabel, label)
                    .set(DCustomDict::getValue, value).update();
        }
    }

}
