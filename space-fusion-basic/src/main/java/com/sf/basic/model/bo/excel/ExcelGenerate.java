package com.sf.basic.model.bo.excel;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.core.util.ZipUtil;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.github.liaochong.myexcel.core.DefaultStreamExcelBuilder;
import com.github.liaochong.myexcel.core.FreezePane;
import com.sf.basic.utils.ServiceUtil;
import com.sf.basic.model.enums.ExcelJoinType;
import com.sf.basic.service.DynamicServiceCaller;
import com.sf.core.utils.SpringUtil;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.Workbook;

import java.io.File;
import java.io.FileOutputStream;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

@Slf4j
@Data
@NoArgsConstructor
public class ExcelGenerate {

    /**
     * Excel 配置
     */
    private ExportExcelConfig config;

    /**
     * 按天分隔的天数
     */
    private final static int DAY_SIZE = 1;

    // 每个excel 最大放 80W条
    private final static int max_excel_record = 800000;

    /**
     * xlsx的路径
     */
    private String xlsxPath;

    /**
     * 生成的文件下表
     */
    private AtomicInteger fileIdxAtomic = new AtomicInteger(1);

    /**
     * 数据数目统计
     */
    private AtomicLong dataCountAtomic = new AtomicLong(0);


    public ExcelGenerate(ExportExcelConfig config) {
        this.config = config;
        this.xlsxPath = ServiceUtil.instance.getTempPath() + config.getFileName() + File.separator;
    }

    public String transExcelData() {
        /* 初始化列宽 和标题 */
        List<Integer> widths = new ArrayList<>();
        List<String> titles = config.getExcelCfgList().stream().map(item -> {
            if (item.getName().contains("时间")) {
                widths.add(12);
            } else {
                widths.add((int) (Math.floor(item.getName().length() * 0.8)));
            }
            return item.getName();
        }).toList();
        /* 默认文件输出流 */
        DefaultStreamExcelBuilder<String> excelBuilder = getExcelBuilder(config, widths, titles);

        if (config.isDayPage()) {
            /* 处理按天分页的情况 */
            handleDayPage(excelBuilder, config, widths, titles);
        } else {
            /* 安正常分页来做 */
            handleNormalPage(excelBuilder, config, widths, titles);
        }
        /*
         * 尾部数据补齐
         */
        if (dataCountAtomic.get() > 0) {
            writeWorkbook(excelBuilder);
        }
        /* 数据写入完成,打压缩包,返回压缩包地址 */
        String outPath = ZipUtil.zip(xlsxPath).getPath();
        /* 清除文件 */
        FileUtil.del(xlsxPath);
        return outPath;
    }

    private void handleNormalPage(DefaultStreamExcelBuilder<String> excelBuilder, ExportExcelConfig config, List<Integer> widths, List<String> titles) {
        /* 查询标记位  */
        AtomicBoolean queryData = new AtomicBoolean(true);
        JSONObject queryDayObject = JSONObject.parseObject(config.getReqPrams());
        while (queryData.get()) {
            // 先查询
            String retJson = SpringUtil.getBean(DynamicServiceCaller.class).callService(config, queryDayObject);
            JSONObject retObj = JSONObject.parseObject(retJson);
            if (retObj.getBoolean("status")) {
                JSONArray dayPageArray = retObj.getJSONObject("info").getJSONArray("records");
                queryData.set(CollectionUtil.isNotEmpty(dayPageArray));
                if (queryData.get()) {
                    /* 先把数据写入缓存 */
                    transExcelData(dayPageArray, config, excelBuilder);
                    /*设置下一页*/
                    queryDayObject.put("current", queryDayObject.getInteger("current") + 1);
                    /* 判断是否要进行文件分割 */
                    if (dataCountAtomic.addAndGet(dayPageArray.size()) > max_excel_record) {
                        writeWorkbook(excelBuilder);
                        excelBuilder = getExcelBuilder(config, widths, titles);
                    }
                }
            }
        }
    }

    private void handleDayPage(DefaultStreamExcelBuilder<String> excelBuilder, ExportExcelConfig config, List<Integer> widths, List<String> titles) {
        JSONObject queryDayObject = JSONObject.parseObject(config.getReqPrams());
        LocalDateTime startTime = LocalDateTime.parse(queryDayObject.getString("start_time")), endTime = LocalDateTime.parse(queryDayObject.getString("end_time"));
        long betweenDay = LocalDateTimeUtil.between(startTime, endTime, ChronoUnit.DAYS);
        LocalDateTime qStartTime = startTime;

        /* 遍历日期间隔 */
        for (long dayIdx = 0; dayIdx < betweenDay; dayIdx += DAY_SIZE) {
            LocalDateTime qEndTime = qStartTime.plusDays(DAY_SIZE);
            if (qEndTime.isBefore(endTime)) {
                // 最后一天
                qEndTime = endTime;
            } else {
                // 设置下一天的开始为 00
                qStartTime = LocalDateTimeUtil.beginOfDay(qEndTime);
            }
//            设置查询参数
            queryDayObject.put("startTime", LocalDateTimeUtil.formatNormal(qStartTime));
            queryDayObject.put("endTime", LocalDateTimeUtil.formatNormal(qEndTime));
            // 查询相关的数据
            String retJson = SpringUtil.getBean(DynamicServiceCaller.class).callService(config, queryDayObject);
            JSONObject retObj = JSONObject.parseObject(retJson);

            if (retObj.getBoolean("status")) {
                JSONArray dayPageArray = retObj.getJSONArray("info");
                if (CollectionUtil.isNotEmpty(dayPageArray)) {
                    /* 先把数据写入缓存 */
                    transExcelData(dayPageArray, config, excelBuilder);
                    /* 判断是否要进行文件分割 */
                    if (dataCountAtomic.addAndGet(dayPageArray.size()) > max_excel_record) {
                        writeWorkbook(excelBuilder);
                        excelBuilder = getExcelBuilder(config, widths, titles);
                    }
                }
            }
        }
    }

    private void writeWorkbook(DefaultStreamExcelBuilder<String> excelBuilder) {
        Workbook workbook = excelBuilder.build();
        String filePath = xlsxPath + String.format("%s_%s.xlsx", config.getFileName(), fileIdxAtomic.getAndIncrement());
        try {
            workbook.write(new FileOutputStream(xlsxPath + filePath));
            workbook.close();
            excelBuilder.clear();
        } catch (Exception e) {
            log.error("文件生成失败 {}", filePath, e);
        }

    }

    public DefaultStreamExcelBuilder<String> getExcelBuilder(ExportExcelConfig config, List<Integer> widths, List<String> titles) {
        dataCountAtomic.set(0);
        /* 构建输出流 */
        return DefaultStreamExcelBuilder
                .of(String.class)
                .sheetName("查询数据")
                .titles(titles)
                .fieldDisplayOrder(titles)
                .widths(widths.stream().mapToInt(Integer::intValue).toArray())
                .freezePane(new FreezePane(1, 1)) // 冻结标题与时间列
                .noStyle()
                .start();
    }


    public static void transExcelData(JSONArray mainArray, ExportExcelConfig excelCfg, DefaultStreamExcelBuilder<String> excelBuilder) {
        for (int index = 0; index < mainArray.size(); index++) {
            List<String> dataRow = new ArrayList<>();
            JSONObject jsonObject = mainArray.getJSONObject(index);
            excelCfg.getExcelCfgList().forEach(eCfg -> {
                String mainField = eCfg.getFieldList().get(0);
                ExcelJoinType joinType = eCfg.getJoinType();
                switch (joinType) {
                    case EMPTY:
                    case COLUMN_CR_JOIN:
                        dataRow.add(getJsonValue(jsonObject, mainField, joinType.getJoinFmt()));
                        break;
                    case ROW_BRACKETS_JOIN:
                        dataRow.add(String.format(
                                joinType.getJoinFmt(),
                                jsonObject.getString(mainField), jsonObject.getString(eCfg.getFieldList().get(1))));
                        break;
                }
            });
            excelBuilder.append(dataRow);
        }
    }

    private static String getJsonValue(JSONObject jsonObject, String filed, String joinChar) {
        int index = filed.indexOf(StrUtil.COLON);
        if (index > 0) {
            String nexFiled = filed.substring(index + 1), curFiled = filed.substring(0, index);
            Object object = jsonObject.getInnerMap().get(curFiled);
            if (object instanceof JSONObject) {
                JSONObject checkObj = (JSONObject) object;
                if (checkObj.size() > 0) {
                    return getJsonValue(checkObj, nexFiled, joinChar);
                }
                return StrUtil.EMPTY;
            } else if (object instanceof JSONArray) {
                JSONArray checkArray = (JSONArray) object;
                List<String> stringList = new ArrayList<>();
                for (int cIndex = 0; cIndex < checkArray.size(); cIndex++) {
                    JSONObject curObject = checkArray.getJSONObject(cIndex);
                    String[] filedArray = nexFiled.split(StrUtil.COMMA);
                    StringBuilder sb = new StringBuilder();
                    for (String getFiled : filedArray) {
                        sb.append(checkEmpty(curObject.getString(getFiled))).append(StrUtil.SPACE);
                    }
                    stringList.add(sb.toString());
                }
                return CollectionUtil.join(stringList, joinChar);
            }
        }
        return checkEmpty(jsonObject.getString(filed));
    }

    private static String checkEmpty(String value) {
        return StrUtil.isNotEmpty(value) ? value : StrUtil.SPACE;
    }

}
