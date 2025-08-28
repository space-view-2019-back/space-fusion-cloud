package com.ht.cloud.utils;

import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.util.RandomUtil;
import cn.hutool.core.util.StrUtil;
import com.ht.cloud.model.bo.param.ReportParamQueryBO;
import com.ht.cloud.model.bo.param.ReportQueryBO;
import com.ht.cloud.model.bo.param.ReportTotalDetailBO;
import com.ht.cloud.model.enums.ReportCycleTypeEnum;
import com.ht.cloud.model.enums.ReportTotalTypeEnum;
import com.sf.core.utils.JacksonUtil;

import java.time.LocalDate;
import java.time.LocalDateTime;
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

        queryBO.getParamList().forEach(paramBo -> {
            ReportTotalDetailBO totalDetail = new ReportTotalDetailBO();
            totalDetail.calcRowInfo(paramBo);
            appendTesetData(allDataList, totalDetail, titleList);
        });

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

    public static void main(String[] args) {

        ReportParamQueryBO param1 = new ReportParamQueryBO();
        param1.setParamId(1608342686424739911L);
        param1.setValidInfo("1,20");
        param1.setParamDesc("TMS001-信物测试");
        param1.setTotalType(ReportTotalTypeEnum.RANG);

        ReportParamQueryBO joinParam11 = new ReportParamQueryBO();
        joinParam11.setParamId(1608342686407962660L);
        joinParam11.setValidInfo("1");
        joinParam11.setParamDesc("TESTS001-关联状态测试");
        joinParam11.setTotalType(ReportTotalTypeEnum.STATUS);


        param1.getJoinParamList().add(joinParam11);

        ReportParamQueryBO param2 = new ReportParamQueryBO();
        param2.setParamId(1608342686424739911L);
        param2.setValidInfo("1");
        param2.setParamDesc("TMS001-状态测试");
        param2.setTotalType(ReportTotalTypeEnum.STATUS);

        ReportParamQueryBO joinParam21 = new ReportParamQueryBO();
        joinParam21.setParamId(1608342686407962660L);
        joinParam21.setValidInfo("1");
        joinParam21.setParamDesc("JSONS001-关联状态测试");
        joinParam21.setTotalType(ReportTotalTypeEnum.STATUS);
        param2.getJoinParamList().add(joinParam21);


        ReportParamQueryBO param3 = new ReportParamQueryBO();
        param3.setValidInfo("1");
        param3.setParamId(1608342686424739911L);
        param3.setParamDesc("TMS001-统计测试");
        param3.setTotalType(ReportTotalTypeEnum.COUNT);

        ReportParamQueryBO joinParam31 = new ReportParamQueryBO();
        joinParam31.setValidInfo("1,2,3,4");
        joinParam31.setParamId(1608342686407962660L);
        joinParam31.setParamDesc("COUNT001-关联状态测试");
        joinParam31.setTotalType(ReportTotalTypeEnum.STATUS);
        param3.getJoinParamList().add(joinParam31);

        ReportQueryBO queryBO = new ReportQueryBO();
        queryBO.setEndTime(LocalDateTime.now());
        queryBO.setStartTime(queryBO.getEndTime().minusDays(5));
        queryBO.setCycleType(ReportCycleTypeEnum.DAY);
        queryBO.setSatelliteId(19L);
        queryBO.getParamList().add(param1);
        queryBO.getParamList().add(param2);
        queryBO.getParamList().add(param3);
        queryBO.setOrbitCycle(1);
        queryBO.setCycleType(ReportCycleTypeEnum.DAY);

//        System.out.println(JacksonUtil.toJsonString(Test.testData(queryBO,RandomUtil.randomInt(3,10))));
        System.out.println(JacksonUtil.toJsonString(getTestData(ReportTotalTypeEnum.RANG, Arrays.asList("1-2", "2-2"))));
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