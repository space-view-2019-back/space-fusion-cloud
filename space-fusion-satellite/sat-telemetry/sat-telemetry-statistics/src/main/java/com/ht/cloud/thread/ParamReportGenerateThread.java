package com.ht.cloud.thread;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.collection.ConcurrentHashSet;
import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.cache.CacheManager;
import com.ht.cloud.controller.ParamDataController;
import com.ht.cloud.model.dto.ParamDataQueryConditionDTO;
import com.ht.cloud.model.dto.report.ParamReportDtlDTO;
import com.ht.cloud.model.dto.report.ParamReportQueueDTO;
import com.ht.cloud.model.entity.BParam;
import com.ht.cloud.model.entity.BParamData;
import com.ht.cloud.model.entity.BParamReport;
import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.model.enums.ReportQueueStatusEnum;
import com.ht.cloud.model.enums.TelemetryTypeEnum;
import com.ht.cloud.model.enums.TimeTypeEnum;
import com.ht.cloud.model.vo.param.QueryParamResultVO;
import com.ht.cloud.service.IBParamReportService;
import com.ht.cloud.utils.ReportParamStatistics;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.SpringUtil;
import com.sf.core.utils.StrUtil;
import lombok.extern.slf4j.Slf4j;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Slf4j
public class ParamReportGenerateThread extends Thread {
    public  String threadName;
    /*===================实体参数====================*/
    /**
     * 卫星信息
     */
    private final BSatellite satellite;

    /**
     * 配置信息
     */
    private final BParamReport paramReport;

    /*=========微服务注册========*/
    private final IBParamReportService paramReportService;

    private final ParamDataController paramDataController;


    public ParamReportGenerateThread(BParamReport paramReport) {
        this.paramReport = paramReport;
        this.satellite = CacheManager.getBSatellite(paramReport.getSatelliteId());
        this.paramReportService = SpringUtil.getBean(IBParamReportService.class);
        this.paramDataController = SpringUtil.getBean(ParamDataController.class);
        this.threadName = String.format("[%s]#%s >> ",satellite.getCnName(), paramReport.getReportName());
        log.info("{}  : 加载至队列", threadName);
    }

    @Override
    public void run() {
        log.info("[{}] 开始生成", threadName);
        try {
            startHandle();
        } catch (Exception e) {
            printCalcError(e.getMessage());
        }
        endHandle();
        log.info("[{}] 生成完成！！！", threadName);
    }

    private void endHandle() {
       List<BParamReport> paramReports = paramReportService.lambdaQuery()
                .eq(BParamReport::getReportQueueId, paramReport.getReportQueueId())
                .list();
        Set<ReportQueueStatusEnum> queueStatus =  paramReports.stream().map(BParamReport::getStatus).collect(Collectors.toSet());
        //如果有失败，默认
        if(  queueStatus.contains(ReportQueueStatusEnum.FAILED)){
            paramReportService.updateQueueStatus(paramReport.getReportQueueId(),ReportQueueStatusEnum.FAILED);
        } else if (queueStatus.size() == 1
                &&  queueStatus.contains(ReportQueueStatusEnum.COMPLETED)) {
            paramReportService.updateQueueStatus(paramReport.getReportQueueId(),ReportQueueStatusEnum.COMPLETED);
        }else {
            //统计进度
           long comCount = paramReports.stream().filter(item-> !item.getStatus().isHandle()).count();
           BigDecimal reportProgress = calcReportProgress(paramReports.size(),comCount);
            paramReportService.updateQueueProgress(paramReport.getReportQueueId(),reportProgress);
        }
    }

    private void startHandle() {
        String queueCondition = paramReportService.getQueueCondition(paramReport.getReportQueueId());
        ParamReportQueueDTO paramReportQueueDTO = JacksonUtil.parseObject(queueCondition, ParamReportQueueDTO.class);
        if (ObjectUtil.isNull(paramReportQueueDTO)) {
            throw new InvalidParamException(" 条件转换失败");
        }
        List<ParamReportDtlDTO> paramReportDtls = new ArrayList<>();
        if (!paramReportQueueDTO.singleSate()) {
            paramReportDtls.addAll( paramReportQueueDTO.getParamReportDtls().stream().map(item->{
               BParam srcParam = CacheManager.getBParam(item.getParamId()),
                tarParam = CacheManager.getBParam(paramReport.getSatelliteId(),srcParam.getParaCode());
               if(ObjectUtil.isNull(srcParam)) {
                   throw  new InvalidParamException(" 报表生成异常： 不匹配的参数代号："+srcParam.getParaCode());
               }
               return item.copy(tarParam);
            }).toList());
        } else {
            paramReportDtls.addAll(paramReportQueueDTO.getParamReportDtls());
        }
        paramReportQueueDTO.setParamReportDtls(paramReportDtls);
        paramReportService.lambdaUpdate()
                .eq(BParamReport::getId,paramReport.getId())
                .set(BParamReport::getReportCondition,JacksonUtil.toJsonString(paramReportQueueDTO))
                .update();

        Map<String, String> reportResultMap = new ConcurrentHashMap<>();
        LocalDate startDate = paramReportQueueDTO.getTimeRange().getStartTime(),
                endTime = paramReportQueueDTO.getTimeRange().getEndTime();
        //计算出来当前一共需要用多少天的数据
        Long totalDay = LocalDateTimeUtil.between(startDate.atStartOfDay(), endTime.atStartOfDay(), ChronoUnit.DAYS);

        Map<Long, ReportParamStatistics> idParamTotalStatisticsMap = this.buildParamStatisticsMap(paramReportDtls);
        //数据监测补齐标识
        boolean fixData = paramReportDtls.stream().anyMatch(item->CollectionUtil.isNotEmpty(item.getJoinParamList()));
        Set<Long> pramIds = new HashSet<>();
        paramReportDtls.stream().forEach(item->{
            pramIds.add(item.getParamId());
            if(CollectionUtil.isNotEmpty(item.getJoinParamList())){
                pramIds.addAll(item.getJoinParamList().stream().map(ParamReportDtlDTO::getParamId).toList());
            }
        });
        Set<LocalDate> timeSet = new ConcurrentHashSet<>();
        paramReportQueueDTO.getTimeRanges().forEach(timeRangeVO -> {
            log.info("开始统计数据，时间段 {}  至 {}", timeRangeVO.getStartTime(), timeRangeVO.getEndTime());
            LocalDate startItemDate = timeRangeVO.getStartTime();
            // 构建数据分析器
            Map<Long, ReportParamStatistics> idParamStatisticsMap = this.buildParamStatisticsMap(paramReportDtls);
            while (startItemDate.isBefore(timeRangeVO.getEndTime())) {
                // 查询历史数据
                LocalDate endItemDate = startItemDate.plusDays(1);
                log.info("开始查询数据，时间段 {}  至 {}", startItemDate, endItemDate);
                List<QueryParamResultVO> consumeData = queryConsumeData(pramIds, startItemDate.atStartOfDay(), endItemDate.atStartOfDay(),fixData);
                if (CollectionUtil.isNotEmpty(consumeData)) {
                    /* 将数据喂给分析器 */
                    Iterator<QueryParamResultVO> iterator = consumeData.iterator();
                    while (iterator.hasNext()) {
                        QueryParamResultVO data = iterator.next();
                        idParamStatisticsMap.forEach((paramId, statistics) -> {
                            try {
                                Double paramValue =  statistics.consume(data);
                                if(ObjectUtil.isNotNull(paramValue)){
                                    idParamTotalStatisticsMap.get(paramId).handleData(paramValue);
                                }
                            } catch (Exception e) {
                                log.error("参数统计异常", e);
                                throw  new InvalidParamException("参数统计异常");
                            }
                        });
                        // 消费完毕后移除数据
                        iterator.remove();
                    }
                }
                timeSet.add(startItemDate);
                startItemDate = startItemDate.plusDays(1);
                calcReportProgressPercent(totalDay, timeSet.size());
            }
            /* 输出分析结果 */
            idParamStatisticsMap.forEach((id, statistics) -> {
                statistics.finish(reportResultMap, LocalDateTimeUtil.format(timeRangeVO.getStartTime(), "yyyy-MM"));
            });
        });
        idParamTotalStatisticsMap.forEach((id, statistics) -> {
            statistics.finish(reportResultMap, String.format("%s至%s" , LocalDateTimeUtil.format(startDate, "yyyy-MM"), LocalDateTimeUtil.format(endTime, "yyyy-MM")));
        });
        updateReportProgressPercent(BigDecimal.valueOf(100.00), ReportQueueStatusEnum.COMPLETED, JacksonUtil.toJsonString(reportResultMap),StrUtil.EMPTY);
    }

    private void printCalcError(String msg) {
        log.error("报告生成失败: {}", msg);
        updateReportProgressPercent(null, ReportQueueStatusEnum.FAILED, null,msg);
    }

    private void updateReportProgressPercent(BigDecimal progress, ReportQueueStatusEnum status, String reportData,String description) {
        paramReportService.lambdaUpdate().eq(BParamReport::getId, paramReport.getId())
                .set(ObjectUtil.isNotNull(progress), BParamReport::getProgressPercent, progress)
                .set(BParamReport::getDescription, description)
                .set(StrUtil.isNotBlank(reportData), BParamReport::getReportData, reportData)
                .set(BParamReport::getStatus, status)
                .update();;
        paramReport.setStatus(status);
    }

    private void calcReportProgressPercent(Long totalDay, int handleDay) {
        BigDecimal progressPercent = calcReportProgress(totalDay, handleDay);
        updateReportProgressPercent(progressPercent, ReportQueueStatusEnum.GENERATING, StrUtil.EMPTY_JSON,null);
    }

    private BigDecimal calcReportProgress(Number totalDay, Number handleDay) {
        return  BigDecimal.valueOf(handleDay.doubleValue())
                .multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(totalDay.doubleValue()), 2, RoundingMode.HALF_UP);
    }

    public List<QueryParamResultVO> queryConsumeData(Set<Long> pramIds, LocalDateTime startTime, LocalDateTime endTime,boolean fixData) {
        /* 查询参数历史数据 */
        // 构建参数历史查询条件
        ParamDataQueryConditionDTO conditionDTO = ParamDataQueryConditionDTO.builder()
                .paramIds(pramIds.stream().distinct().toArray(Long[]::new))
                .paramTypes(new TelemetryTypeEnum[]{TelemetryTypeEnum.REALTIME})
                .timeType(TimeTypeEnum.SATELLITE_TIME)
                .calcScore(fixData)
                .searchTimeRange(new LocalDateTime[]{startTime, endTime})
                .showParamValue(true)
                .build();
        // 进行历史查询
        return paramDataController
                .queryList(conditionDTO)
                .getInfo();
    }


    /**
     * 构建数据分析器
     */
    public Map<Long, ReportParamStatistics> buildParamStatisticsMap(List<ParamReportDtlDTO> paramReportDtls) {
        return paramReportDtls
                .stream()
                .collect(Collectors.toMap(ParamReportDtlDTO::getParamId, ReportParamStatistics::new));
    }

}
