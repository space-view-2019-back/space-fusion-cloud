package com.ht.cloud.util;

import cn.hutool.core.date.LocalDateTimeUtil;
import com.ht.cloud.controller.ParamDataController;
import com.ht.cloud.model.dto.ParamDataQueryConditionDTO;
import com.ht.cloud.model.dto.report.BatchParamAnalyzeDTO;
import com.ht.cloud.model.enums.TelemetryTypeEnum;
import com.ht.cloud.model.enums.TimeTypeEnum;
import com.ht.cloud.model.vo.report.ConditionalParamVO;
import com.ht.cloud.model.vo.report.ParamAnalyzeVO;
import com.ht.cloud.model.vo.report.ParamReportVO;
import com.ht.cloud.utils.ParamStatistics;
import com.sf.core.utils.SpringUtil;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * @program: sat-manager-cloud
 * @description: 批量遥测参数统计工具类
 * @author: JiachengLai
 * @create: 2023-07-05
 **/
@Data
@Slf4j
@NoArgsConstructor
public class BatchParamStatistics {

    /**
     * 遥测参数批量分析条件
     */
    private BatchParamAnalyzeDTO batchParamAnalyzeDTO;

    public BatchParamStatistics(BatchParamAnalyzeDTO batchParamAnalyzeDTO) {
        this.batchParamAnalyzeDTO = batchParamAnalyzeDTO;
    }

    /**
     * 遥测参数批量分析
     */
    public Map<Long, Map<String, List<ParamReportVO>>> batchAnalyze() {
        /* key-reportId value-key为formattedTime,value为ParamReportVOList的Map */
        String dateFmt = this.batchParamAnalyzeDTO.getDateFmt();
        Map<Long, Map<String, List<ParamReportVO>>> reportIdResultMap = new ConcurrentHashMap<>();
        this.batchParamAnalyzeDTO.getParamAnalyzeList()
                .forEach(paramAnalyzeVO -> reportIdResultMap.put(paramAnalyzeVO.getId(), new HashMap<>()));

        this.batchParamAnalyzeDTO
                .getAnalyzeTimeList()
                .parallelStream()
                .forEach(timeRangeVO -> {
                    // 查询历史数据
                    List<Map<String, Object>> consumeData = queryConsumeData(timeRangeVO.getStartTime(), timeRangeVO.getEndTime());

                    // 构建数据分析器
                    Map<Long, ParamStatistics> idParamStatisticsMap = this.buildParamStatisticsMap();

                    /* 将数据喂给分析器 */
                    Iterator<Map<String, Object>> iterator = consumeData.iterator();
                    while (iterator.hasNext()) {
                        Map<String, Object> data = iterator.next();
                        idParamStatisticsMap.forEach((id, statistics) -> {
                            try {
                                statistics.consume(data);
                            } catch (Exception e) {
                                e.printStackTrace();
                            }
                        });
                        // 消费完毕后移除数据
                        iterator.remove();
                    }

                    /* 输出分析结果 */
                    idParamStatisticsMap.forEach((id, statistics) -> {
                        try {
                            List<ParamReportVO> reportVOList = statistics.finish();
                            String formattedTime = LocalDateTimeUtil.format(timeRangeVO.getStartTime(), dateFmt);
                            reportIdResultMap.get(id).put(formattedTime, reportVOList);
                        } catch (Exception e) {
                            e.printStackTrace();
                        }
                    });
                });
        return reportIdResultMap;
    }

    public List<Map<String, Object>> queryConsumeData(LocalDateTime startTime, LocalDateTime endTime) {
        /* 抽取待统计遥测参数 */
        List<ParamAnalyzeVO> paramAnalyzeList = this.batchParamAnalyzeDTO.getParamAnalyzeList();
        Set<Long> paramIdSet = extractParamId(paramAnalyzeList);

        /* 查询参数历史数据 */
        // 构建参数历史查询条件
        ParamDataQueryConditionDTO conditionDTO = ParamDataQueryConditionDTO.builder()
                .paramIds(paramIdSet.toArray(new Long[0]))
                .paramTypes(new TelemetryTypeEnum[]{TelemetryTypeEnum.REALTIME})
                .timeType(TimeTypeEnum.SATELLITE_TIME)
                .searchTimeRange(new LocalDateTime[]{startTime, endTime})
                .showParamValue(true)
                .build();
        // 进行历史查询
        return SpringUtil
                .getBean(ParamDataController.class)
                .queryForTable(conditionDTO)
                .getInfo();
    }

    /**
     * 构建数据分析器
     */
    public Map<Long, ParamStatistics> buildParamStatisticsMap() {
        return this.batchParamAnalyzeDTO
                .getParamAnalyzeList()
                .stream()
                .collect(Collectors.toMap(ParamAnalyzeVO::getId, ParamStatistics::new));
    }

    /**
     * 抽取待统计遥测参数的参数id
     */
    private static Set<Long> extractParamId(List<ParamAnalyzeVO> paramAnalyzeList) {
        Set<Long> paramIdSet = new HashSet<>();
        paramAnalyzeList.forEach(paramAnalyzeVO -> {
            paramIdSet.add(paramAnalyzeVO.getMainParam().getParamId());
            List<ConditionalParamVO> relatedParams = paramAnalyzeVO.getRelatedParams();
            if (relatedParams != null) {
                relatedParams.forEach(param -> paramIdSet.add(param.getParamId()));
            }
        });
        return paramIdSet;
    }

}
