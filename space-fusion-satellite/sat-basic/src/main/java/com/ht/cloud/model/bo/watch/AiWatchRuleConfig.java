package com.ht.cloud.model.bo.watch;

import com.sf.core.utils.JacksonUtil;
import lombok.Data;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Data
public class AiWatchRuleConfig {

    /**
     * 通知人列表
     */
    private Map<Long,AiWatchRuleNotifyConfig> notifyConfigMap;

    /**
     * 解析请求地址
     */
    private String anomalyAnalyzeUrl;

    /**
     *  参数分组请求地址
     */
    private String paramClassifytUrl;

    /**
     * 默认配置人
     */
    private AiWatchRuleNotifyConfig defConfig;


    public static void main(String[] args) {
        AiWatchRuleConfig aiWatchRuleConfig = new AiWatchRuleConfig();
        aiWatchRuleConfig.setAnomalyAnalyzeUrl("anomaly/analyze");
        aiWatchRuleConfig.setParamClassifytUrl("params/classify");

        AiWatchRuleNotifyConfig defConfig =  new AiWatchRuleNotifyConfig();
        aiWatchRuleConfig.setDefConfig(defConfig);

        defConfig.setPersonList(List.of(22L));

        aiWatchRuleConfig.setNotifyConfigMap(new HashMap<>());
        System.out.println(JacksonUtil.toJsonString(aiWatchRuleConfig));

    }

}
