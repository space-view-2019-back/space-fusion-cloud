package com.ht.cloud.utils;

import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.util.RandomUtil;
import cn.hutool.core.util.StrUtil;
import com.ht.cloud.model.bo.param.ReportQueryBO;
import com.ht.cloud.model.bo.param.ReportTotalDetailBO;
import com.ht.cloud.model.enums.ReportTotalTypeEnum;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.IntStream;

public class ExcelTest {

    public static List<List<ReportTotalDetailBO>> testData(ReportQueryBO queryBO, int length) {


        List<List<ReportTotalDetailBO>> allDataList = new ArrayList<>();

        List<String> titleList = new ArrayList<>();

        LocalDate now = LocalDate.now();
        for (int index = 0; index < length; index++) {
            titleList.add(LocalDateTimeUtil.formatNormal(now.minusDays(index)));
        }
        appendDefaultTitle(allDataList, titleList);

//        queryBO.getParamList().forEach(paramBo -> {
//            ReportTotalDetailBO totalDetail = new ReportTotalDetailBO();
//            totalDetail.calcRowInfo(paramBo);
//            appendTesetData(allDataList, totalDetail, titleList);
//        });

        // 添加尾部
        ReportTotalDetailBO exceptionParam = new ReportTotalDetailBO();
        exceptionParam.calcFootInfo(ReportTotalTypeEnum.EXCEPTION_PARAM);
        exceptionParam.setFoot(true);
        appendTesetData(allDataList, exceptionParam, titleList, true);

        ReportTotalDetailBO esult = new ReportTotalDetailBO();
        esult.calcFootInfo(ReportTotalTypeEnum.RESULT);
        esult.setFoot(true);
        appendTesetData(allDataList, esult, titleList, true);

        ReportTotalDetailBO exceptionResult = new ReportTotalDetailBO();
        exceptionResult.setFoot(true);
        exceptionResult.calcFootInfo(ReportTotalTypeEnum.EXCEPTION_RESULT);

        appendTesetData(allDataList, exceptionResult, titleList, true);

        List<ReportTotalDetailBO> lastList = allDataList.get(allDataList.size() - 1);
        int colSpan = lastList.size() - 1, maxIndex = 1;
        IntStream.range(0, lastList.size()).forEach(index -> {
            if (index > maxIndex) {
                lastList.remove(lastList.size() - 1);
            }
        });
        lastList.get(maxIndex).setColSpan(colSpan);
        return allDataList;
    }


    private static Map<String, String> getTestData(ReportTotalTypeEnum totalType, List<String> titleList) {
        Map<String, String> retData = new HashMap<>();
        for (int index = 0; index < totalType.getRowSpan(); index++) {
            int fIndex = index;
            retData.put(totalType.getValueList().get(index), totalType.getValueList().get(index));
            titleList.forEach(title -> {
                String value = RandomUtil.randomNumbers(4);
                switch (totalType) {
                    case EXCEPTION_PARAM:
                        value = "0";
                        break;
                    case EXCEPTION_RESULT:
                        value = StrUtil.EMPTY;
                        break;
                    case RESULT:
                        value = "正常";
                        break;
                    default:
                        break;
                }
                retData.put(totalType.getValueList().get(fIndex) + title, value);
            });
        }
        return retData;
    }

    private static void appendTesetData(List<List<ReportTotalDetailBO>> allDataList, ReportTotalDetailBO paramBo, List<String> titleList) {
        appendTesetData(allDataList, paramBo, titleList, false);
    }


    private static void appendTesetData(List<List<ReportTotalDetailBO>> allDataList, ReportTotalDetailBO paramBo, List<String> titleList, boolean isFoot) {
        ReportTotalTypeEnum totalType = paramBo.getTotalType();
        Map<String, String> testData = getTestData(totalType, titleList);
        for (int index = 0; index < totalType.getRowSpan(); index++) {
            List<ReportTotalDetailBO> dataList = new ArrayList<>();
            if (index == 0) {
                dataList.add(paramBo);
            }
            String typeInfo = totalType.getValueList().get(index);
            if (!isFoot) {
                ReportTotalDetailBO footInfo = new ReportTotalDetailBO();
                footInfo.putData(totalType, Arrays.asList(typeInfo));
                dataList.add(footInfo);
            }
            titleList.forEach(title -> {
                ReportTotalDetailBO dataTypeInfo = new ReportTotalDetailBO();
                dataTypeInfo.putData(totalType, Arrays.asList(testData.get(typeInfo + title)));
                dataTypeInfo.setFoot(isFoot);
                dataList.add(dataTypeInfo);
            });
            allDataList.add(dataList);
        }
    }

    private static void appendDefaultTitle(List<List<ReportTotalDetailBO>> allDataList, List<String> titleList) {
        List<ReportTotalDetailBO> dataList = new ArrayList<>();
        ReportTotalDetailBO paramInfo = new ReportTotalDetailBO();
        paramInfo.calcRowInfo(ReportTotalTypeEnum.PARAM_INFO, ReportTotalTypeEnum.PARAM_INFO.getValueList());
        dataList.add(paramInfo);
        ReportTotalDetailBO totalTypeInfo = new ReportTotalDetailBO();
        totalTypeInfo.calcRowInfo(ReportTotalTypeEnum.PARAM_INFO, Arrays.asList("TOTAL_TYPE"));
        dataList.add(totalTypeInfo);
        titleList.forEach(time -> {
            ReportTotalDetailBO timeInfo = new ReportTotalDetailBO();
            timeInfo.putData(ReportTotalTypeEnum.OTHER, Arrays.asList(time));
            dataList.add(timeInfo);
        });
        allDataList.add(dataList);
    }


}