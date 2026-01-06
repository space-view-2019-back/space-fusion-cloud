package com.ht.cloud.utils;

import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.cache.CacheManager;
import com.ht.cloud.model.entity.BParam;
import com.ht.cloud.model.entity.BParamData;
import com.ht.cloud.model.enums.AnalyzeTypeEnum;
import com.ht.cloud.model.vo.report.ConditionalParamVO;
import com.ht.cloud.model.vo.report.ParamAnalyzeVO;
import com.ht.cloud.model.vo.report.ParamReportVO;
import com.ht.cloud.utils.statistics.CountChangeStatistics;
import com.ht.cloud.utils.statistics.ProportionStatistics;
import com.ht.cloud.utils.statistics.ValueStatistics;
import com.sf.core.exception.InvalidParamException;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * @program: sat-manager-cloud
 * @description: 遥测参数统计工具类
 * @author: JiachengLai
 * @create: 2023-07-05
 **/
@Data
@Slf4j
@NoArgsConstructor
public class ParamStatistics {

    /**
     * 卫星id
     */
    private ParamAnalyzeVO paramAnalyzeVO;

    /**
     * 主参数id
     */
    private ConditionalParamVO mainParam;

    /**
     * 关联参数id
     */
    private List<ConditionalParamVO> relatedParams;

    /**
     * 统计方式
     */
    private AnalyzeTypeEnum analyzeType;

    /**
     * 值统计器
     */
    ValueStatistics valueStatistics = null;

    /**
     * 累计变化统计器
     */
    CountChangeStatistics countChangeStatistics = null;

    /**
     * 属性百分比统计器
     */
    ProportionStatistics proportionStatistics = new ProportionStatistics();


    public ParamStatistics(ParamAnalyzeVO paramAnalyzeVO) {
        this.paramAnalyzeVO = paramAnalyzeVO;
        this.mainParam = paramAnalyzeVO.getMainParam();
        this.relatedParams = paramAnalyzeVO.getRelatedParams();
        this.analyzeType = paramAnalyzeVO.getAnalyzeType();

        switch (analyzeType) {
            case VALUE -> {
                this.valueStatistics = new ValueStatistics();
            }
            case CHANGE -> {
                BParam mainParam = CacheManager.getBParam(this.mainParam.getParamId());
                int modulus = (2 << (mainParam.getBitEnd() - mainParam.getBitStart() - 1));
                this.countChangeStatistics = new CountChangeStatistics(modulus);
            }
            case PROPORTION -> {
                this.proportionStatistics = new ProportionStatistics();
            }
            default ->throw new InvalidParamException("暂不支持的统计方式！");
        }
    }

    /**
     * 消费符合条件的数据
     */
    public void consume(Map<String, Object> data) throws Exception {
        BParamData paramData = this.getConditionalData(data);
        if (paramData == null) {
            return;
        }

        switch (analyzeType) {
            case VALUE: {
                this.valueStatistics.update(paramData.getParamValue());
                break;
            }
            case CHANGE: {
                this.countChangeStatistics.update(paramData.getParamValue().longValue());
                break;
            }
            case PROPORTION: {
                this.proportionStatistics.update(paramData.getParamValueDetail());
                break;
            }
        }
    }

    /**
     * 分析结束并输出结果
     */
    public List<ParamReportVO> finish() {
        List<ParamReportVO> result = new ArrayList<>();

        switch (analyzeType) {
            case VALUE: {
                if (ObjectUtil.isNotNull(this.valueStatistics.getMinimum())) {
                    result.add(new ParamReportVO(this.valueStatistics.getMinimum(), this.valueStatistics.getMaximum(), this.valueStatistics.getAverage()));
                }
                break;
            }
            case CHANGE: {
                result.add(new ParamReportVO((double) this.countChangeStatistics.getTotal()));
                break;
            }
            case PROPORTION: {
                result.addAll(this.proportionStatistics.getReportVOList());
                break;
            }
        }
        return result;
    }

    /**
     * 对传入代消费数据进行校验
     */
    private BParamData getConditionalData(Map<String, Object> data) {
        // 主判读参数为空直接返回
        BParamData paramData = (BParamData) data.get(mainParam.getParamId().toString());
        if (paramData == null) {
            return null;
        }
        // 判断主参数是否符合条件
        if (!mainParam.checkCondition(paramData.getParamValue())) {
            return null;
        }
        // 判断关联参数是否出现且符合条件
        if (relatedParams != null) {
            for (ConditionalParamVO relatedParam : relatedParams) {
                BParamData relatedParamData = (BParamData) data.get(relatedParam.getParamId().toString());
                if (relatedParamData == null) {
                    return null;
                }

                if (!relatedParam.checkCondition(relatedParamData.getParamValue())) {
                    return null;
                }
            }
        }
        return paramData;
    }
}
