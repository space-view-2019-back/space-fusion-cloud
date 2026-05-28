package com.ht.cloud.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.ht.cloud.dao.mapper.BParamReportMapper;
import com.ht.cloud.exception.ParamDataNullException;
import com.ht.cloud.model.bo.param.ReportTotalDetailBO;
import com.ht.cloud.model.dto.report.ParamReportQueueDTO;
import com.ht.cloud.model.dto.report.BatchParamAnalyzeDTO;
import com.ht.cloud.model.dto.report.QueryParamReportDTO;
import com.ht.cloud.model.dto.report.ShareReportDTO;
import com.ht.cloud.model.entity.BParamReport;
import com.ht.cloud.model.entity.BParamReportQueue;
import com.ht.cloud.model.vo.report.ParamReportDetailVO;
import com.ht.cloud.model.vo.report.ParamReportVO;
import com.ht.cloud.service.IBParamReportService;
import com.ht.cloud.service.IBSatelliteService;
import com.ht.cloud.service.feign.SatTelemetryStatisticsFeignService;
import com.ht.cloud.utils.ServiceUtil;
import com.sf.api.feign.SpaceFusionBasicFeignService;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import com.sf.core.utils.JacksonUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author wang
 * @since 2023-03-22
 */
@Slf4j
@Service
public class BParamReportServiceImpl extends ServiceImpl<BParamReportMapper, BParamReport> implements IBParamReportService {

    @Autowired
    private BParamReportMapper paramReportMapper;

    @Autowired
    private IBSatelliteService satelliteService;

    @Autowired
    private SatTelemetryStatisticsFeignService satTelemetryStatisticsFeignService;

    @Autowired
    private SpaceFusionBasicFeignService spaceFusionBasicFeignService;

    @Override
    public Page<ParamReportDetailVO> listPage(QueryParamReportDTO dto) {
        Page<ParamReportDetailVO> page = paramReportMapper.listPage(dto);
        if (CollectionUtil.isNotEmpty(page.getRecords())) {
            Map<Long, UserBasicInfoVo> userBasicInfoVoMap = spaceFusionBasicFeignService.userBasicMap().getInfo();
            Map<Long, String> satelliteMap = satelliteService.getSatelliteMap();
            page.getRecords().forEach(vo -> {
                vo.setSatelliteName(satelliteMap.get(vo.getSatelliteId()));
                vo.setCreatedUser(userBasicInfoVoMap.get(vo.getCreatedBy()).getNickname());
                if (StrUtil.isNotBlank(vo.getSharedUserInfo())) {
                    vo.setSharedUsers(JacksonUtil.jsonToList(vo.getSharedUserInfo(), Long.class));
                    vo.setSharedUserList(vo.getSharedUsers().stream()
                            .map(item -> userBasicInfoVoMap.get(item).getNickname()).toList());
                }
            });
        }
        return page;
    }

    @Override
    public List<BParamReport> getParamReportList(Long reportId, Long userId) {
        return getParamReportList(reportId, null, userId);
    }

    @Override
    public List<BParamReport> getParamReportList(Long reportId, Long satelliteId, Long userId) {
//        Set<Long> assignIdSet = loginUser.getRoleIds();
//        assignIdSet.add(loginUser.getId());
//        return paramReportMapper.getParamReportList(reportId, satelliteId, assignIdSet);
        return null;
    }

    @Override
    public List<List<ReportTotalDetailBO>> calcReport(BParamReportQueue queue, ParamReportQueueDTO dto) throws ParamDataNullException {
         // 先赋值，后做行列计算
//        ConcurrentHashMap<Integer, List<List<ReportTotalDetailBO>>> reportTotalMap = new ConcurrentHashMap<>();
//        Map<Long, Map<String, List<ParamReportVO>>> analyzeResult = analyze(batchParamAnalyzeDTO);
//        dto.getTimeRanges().forEach((timeParamReports) -> {
//            ReportParamQueryBO reportQuery = queryBO.getParamList().get(Math.toIntExact(reportId));
//            List<List<ReportTotalDetailBO>> appendData = appendLineData(reportQuery, titleList, timeParamReports, false);
//            reportTotalMap.put(Math.toIntExact(reportId), appendData);
//        });
//
//        List<List<ReportTotalDetailBO>> reportList = new ArrayList<>();
//        // 追加标题
//        reportList.add(getDefaultTitle(titleList));
//        // 数据区域排序
//        reportTotalMap.keySet().stream().sorted().forEach(dataIdx -> {
//            reportList.addAll(reportTotalMap.get(dataIdx));
//        });
//        Map<String, List<ParamReportVO>> emptyMap = new HashMap<>();
//        // 追加结论区域
//        ReportParamQueryBO exceptionParam = new ReportParamQueryBO();
//        exceptionParam.setTotalType(ReportTotalTypeEnum.EXCEPTION_PARAM);
//        reportList.addAll(appendLineData(exceptionParam, titleList, emptyMap, true));
//
//        ReportParamQueryBO result = new ReportParamQueryBO();
//        result.setTotalType(ReportTotalTypeEnum.RESULT);
//        reportList.addAll(appendLineData(result, titleList, emptyMap, true));
//
//        ReportParamQueryBO exceptionResult = new ReportParamQueryBO();
//        exceptionResult.setTotalType(ReportTotalTypeEnum.EXCEPTION_RESULT);
//        reportList.addAll(appendLineData(exceptionResult, titleList, emptyMap, true));
//        List<ReportTotalDetailBO> lastList = reportList.get(reportList.size() - 1);
//        int colSpan = lastList.size() - 1, maxIndex = 1;
//        IntStream.range(0, lastList.size()).forEach(index -> {
//            if (index > maxIndex) {
//                lastList.remove(lastList.size() - 1);
//            }
//        });
//        lastList.get(maxIndex).setColSpan(colSpan);

        return null;
//        return reportList;
    }

//    private List<List<ReportTotalDetailBO>> appendLineData(ReportParamQueryBO paramBo, List<String> titleList, Map<String, List<ParamReportVO>> reportGroup, boolean isFoot) {
//        List<List<ReportTotalDetailBO>> retList = new ArrayList<>();
//        ReportTotalDetailBO paramDetailBo = new ReportTotalDetailBO();
//        if (isFoot) {
//            paramDetailBo.calcFootInfo(paramBo.getTotalType());
//        } else {
//            paramDetailBo.calcRowInfo(paramBo);
//        }
//        paramDetailBo.calcRowInfo(paramBo);
//        paramDetailBo.setFoot(isFoot);
//        ReportTotalTypeEnum totalType = paramDetailBo.getTotalType();
//        Map<String, List<String>> testData = getLineData(paramBo, totalType, titleList, reportGroup);
//        for (int index = 0; index < totalType.getRowSpan(); index++) {
//            List<ReportTotalDetailBO> dataList = new ArrayList<>();
//            if (index == 0) {
//                dataList.add(paramDetailBo);
//            }
//            String typeInfo = totalType.getValueList().get(index);
//            if (!isFoot) {
//                ReportTotalDetailBO footInfo = new ReportTotalDetailBO();
//                footInfo.putData(totalType, Arrays.asList(typeInfo));
//                dataList.add(footInfo);
//            }
//            titleList.forEach(title -> {
//                ReportTotalDetailBO dataTypeInfo = new ReportTotalDetailBO();
//                dataTypeInfo.putData(totalType, testData.get(typeInfo + title));
//                dataTypeInfo.setFoot(isFoot);
//                dataList.add(dataTypeInfo);
//            });
//            retList.add(dataList);
//        }
//        return retList;
//    }
//
//    private Map<Integer, String> EMPTY_MAP = new HashMap<>();
//
//
//    private Map<String, List<String>> getLineData(ReportParamQueryBO paramBo, ReportTotalTypeEnum totalType, List<String> titleList, Map<String, List<ParamReportVO>> reportGroup) {
//        Map<String, List<String>> retData = new HashMap<>();
//        for (int index = 0; index < totalType.getRowSpan(); index++) {
//            int fIndex = index;
//            retData.put(totalType.getValueList().get(index), Arrays.asList(totalType.getValueList().get(index)));
//            titleList.forEach(title -> {
//                List<ParamReportVO> timeReport = reportGroup.get(title);
//                List<String> valueList = new ArrayList<>();
//                switch (totalType) {
//                    case EXCEPTION_PARAM:
//                        valueList.add("0");
//                        break;
//                    case EXCEPTION_RESULT:
//                        valueList.add(StrUtil.EMPTY);
//                        break;
//                    case RESULT:
//                        valueList.add("正常");
//                        break;
//                    case RANG:
//                        if (CollectionUtil.isNotEmpty(timeReport)) {
//                            valueList.add(String.format("%.4f", timeReport.get(0).rangValues().get(fIndex)));
//                        } else {
//                            valueList.add("--");
//                        }
//                        break;
//                    case COUNT:
//                        if (CollectionUtil.isNotEmpty(timeReport)) {
//                            valueList.add(timeReport.get(0).getTotalCount().toString());
//                        } else {
//                            valueList.add("--");
//                        }
//                        break;
//                    case STATUS:
//                        if (CollectionUtil.isNotEmpty(timeReport)) {
//                            valueList.addAll(timeReport.stream().map(item -> item.getCountInfo()).collect(Collectors.toList()));
//                        } else {
//                            valueList.add("--");
//                        }
//                        break;
//                    default:
//                        valueList.add("--");
//                        break;
//                }
//                retData.put(totalType.getValueList().get(fIndex) + title, valueList);
//            });
//        }
//        return retData;
//    }
//
    @Override
    public void shareReport(ShareReportDTO dto) {
        List<Long> reportIds = dto.getReportIds();
        List<Long> userIds = dto.getUserIds();
        String sharedUsersJson = JacksonUtil.toJsonString(userIds);
        LambdaUpdateWrapper<BParamReport> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.in(BParamReport::getId, reportIds)
                .eq(ObjectUtil.isNotNull(dto.getLoginId()), BParamReport::getCreatedBy,dto.getLoginId())
                .set(BParamReport::getSharedUsers, sharedUsersJson);
        this.update(updateWrapper);
    }

    private Map<Long, Map<String, List<ParamReportVO>>> analyze(BatchParamAnalyzeDTO batchParamAnalyzeDTO) {
        CommonResponse<Map<Long, Map<String, List<ParamReportVO>>>> response = satTelemetryStatisticsFeignService.analyze(batchParamAnalyzeDTO);
        if (response.isStatus()) {
            return response.getInfo();
        } else {
            log.error("查询错误,请检查");
        }
        return new HashMap<>();
    }
//
//    private static List<ReportTotalDetailBO> getDefaultTitle(List<String> titleList) {
//        List<ReportTotalDetailBO> dataList = new ArrayList<>();
//        ReportTotalDetailBO paramInfo = new ReportTotalDetailBO();
//        paramInfo.calcRowInfo(ReportTotalTypeEnum.PARAM_INFO, ReportTotalTypeEnum.PARAM_INFO.getValueList());
//        dataList.add(paramInfo);
//        ReportTotalDetailBO totalTypeInfo = new ReportTotalDetailBO();
//        totalTypeInfo.calcRowInfo(ReportTotalTypeEnum.PARAM_INFO, Arrays.asList("TOTAL_TYPE"));
//        dataList.add(totalTypeInfo);
//        titleList.forEach(time -> {
//            ReportTotalDetailBO timeInfo = new ReportTotalDetailBO();
//            timeInfo.putData(ReportTotalTypeEnum.OTHER, Arrays.asList(time));
//            dataList.add(timeInfo);
//        });
//        return dataList;
//    }

}
