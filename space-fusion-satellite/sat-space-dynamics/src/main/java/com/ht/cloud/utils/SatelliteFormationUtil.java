package com.ht.cloud.utils;

import cn.hutool.core.io.FileUtil;
import cn.hutool.poi.excel.ExcelUtil;
import cn.hutool.poi.excel.ExcelWriter;
import com.ht.cloud.model.bo.OrbitalElements;
import com.ht.cloud.model.bo.formation.OrbitListenExcelData;
import com.ht.cloud.model.bo.formation.SatelliteGnssTxtData;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.DefaultIndexedColorMap;
import org.apache.poi.xssf.usermodel.XSSFCellStyle;
import org.apache.poi.xssf.usermodel.XSSFColor;

import java.io.BufferedWriter;
import java.io.FileWriter;
import java.util.ArrayList;
import java.util.List;


@Slf4j
public class SatelliteFormationUtil {

    /**
     * 核心生成方法
     * * @param creationDate 生成时间
     * @param objectName   目标名称
     * @param objectId     目标ID
     * @param dataList     状态向量数据集合
     * @param outputPath   输出的文件路径
     */
    public static void generateOrbitTxt(
            String creationDate,
            String objectName,
            String objectId,
            List<SatelliteGnssTxtData> dataList,
            String outputPath) {
        //预报星历txt
        try (BufferedWriter bw = new BufferedWriter(new FileWriter(outputPath))) {

            String startTime  = dataList.getFirst().getTimeFmt(),  stopTime= dataList.getLast().getTimeFmt();
            // 1. 写入固定的系统声明与元数据模块
            bw.write("VERSION = 1.0\n");
            bw.write("CREATION_DATE = " + creationDate + "\n");
            bw.write("ORIGINATOR = OFOE\n");
            bw.write("COMMENT 星历预报文件\n");
            bw.write("META_DATA = 1\n\n");

            bw.write("META_START\n");
            bw.write("OBJECT_NAME = " + objectName + "\n");
            bw.write("OBJECT_ID = " + objectId + "\n");
            bw.write("CENTER_NAME = EARTH\n");
            bw.write("REF_FRAME = J2000\n");
            bw.write("TIME_SYSTEM = BJT\n");
            bw.write("UNIT_SYSTEM = KG_M_S_DEG\n");
            bw.write("START_TIME = " + startTime + "\n");
            bw.write("STOP_TIME = " + stopTime + "\n");
            // 动态计算数据的真实行数
            bw.write("DATA_NUM = " + dataList.size() + "\n");
            bw.write("META_STOP\n\n");

            // 2. 写入数据区及表头声明
            bw.write("DATA_START\n");
            // 3. 遍历写入具体数据列
            for (SatelliteGnssTxtData vector : dataList) {
                bw.write(vector.toCustomFormat() + "\n");
            }
            // 4. 写入结束符
            bw.write("DATA_STOP\n");
            System.out.println("文件生成成功！输出路径: " + outputPath);
        } catch (Exception e) {
            System.err.println("生成文件时发生异常: " + e.getMessage());
            e.printStackTrace();
        }
    }


    public static void orbitListenExcel(String outputPath, List<OrbitListenExcelData> dataList) {
        //微厘空间组网卫星轨道控制活动监管记录表文件xlsx
        FileUtil.del(outputPath);
        ExcelWriter writer = ExcelUtil.getWriter(outputPath);

        // 航天表单标准：限制在31个字符以内
        writer.renameSheet(dataList.getFirst().getNoradId());

        // --- 1. 构建前两行的复杂合并标题 ---
        // 第一行 (Row 0): 主标题
        writer.merge(0, 0, 0, 16, "微厘空间组网卫星轨道控制活动监管记录表", true);

        // 第二行 (Row 1): 分组子标题
        writer.merge(1, 1, 0, 12, "轨道控制计划", true);
        writer.merge(1, 1, 13, 16, "轨道控制效果评估", true);

        // --- 2. 配置 DTO 属性到 Excel 中文表头的映射关系 ---
        // 这一步告诉 Hutool，写入 DTO 列表时表头该怎么叫，且会严格按照这里添加的顺序生成列
        writer.addHeaderAlias("seq", "序号");
        writer.addHeaderAlias("noradId", "norad编号");
        writer.addHeaderAlias("spacecraftName", "航天器名称");
        writer.addHeaderAlias("controlType", "控制类型");
        writer.addHeaderAlias("controlLevel", "控制等级");
        writer.addHeaderAlias("ignitionTime", "点火时刻（BJT）");
        writer.addHeaderAlias("flameoutTime", "熄火时刻（BJT）");
        writer.addHeaderAlias("accumulatedIgnitions", "累计点火次数");
        writer.addHeaderAlias("accumulatedDuration", "累计点火时长（s）");
        writer.addHeaderAlias("controlTarget", "轨控指标");
        writer.addHeaderAlias("preControlOrbitTime", "控前定轨时刻T1");
        writer.addHeaderAlias("theoreticalControlAmount", "理论控制量（M）");
        writer.addHeaderAlias("theoreticalFuelConsumption", "理论燃料消耗（kg）");

        writer.addHeaderAlias("actualControlAmount", "实际控制量");
        writer.addHeaderAlias("actualFuelConsumption", "实际燃料消耗（kg）");
        writer.addHeaderAlias("postControlOrbitTime", "控后定轨时刻T2");
        writer.addHeaderAlias("precisionEvaluation", "控后24小时星历精度评估\n" +
                "（控后定轨时刻T2预报至熄火点后24小时与控前定轨时刻T1预报至熄火点后24小时的精度误差）");

        // 防止未配置 alias 的 DTO 字段被偷偷写入
        writer.setOnlyAlias(true);

        // --- 4. 执行写入 ---
        // 关键：将游标移动到第 3 行（索引为 2），确保 DTO 的表头刚好写在分组标题的下方
        writer.setCurrentRow(2);
        // 写入 DTO 列表，true 表示需要将刚才定义的 alias 表头一并写入
        writer.write(dataList, true);

        // --- 5. 表头分区上色与换行处理 ---
        Workbook workbook = writer.getWorkbook();

        // --- 0. 清除 Hutool 默认的表头底色 ---
        CellStyle defaultHeadStyle = writer.getStyleSet().getHeadCellStyle();
        defaultHeadStyle.setFillForegroundColor(IndexedColors.WHITE.getIndex());
        defaultHeadStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);

        // 5.1 轨道控制计划区样式 (例如使用柔和的浅绿色 #E2EFDA)
        XSSFCellStyle planStyle = (XSSFCellStyle) workbook.createCellStyle();
        planStyle.cloneStyleFrom(defaultHeadStyle);
        planStyle.setFillForegroundColor(getHexColor("#92d050"));
        planStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);

        // 5.2 轨道控制效果评估区样式 (例如使用柔和的浅黄色 #FFF2CC)
        XSSFCellStyle evalStyle = (XSSFCellStyle) workbook.createCellStyle();
        evalStyle.cloneStyleFrom(defaultHeadStyle);
        evalStyle.setFillForegroundColor(getHexColor("#ffff00"));
        evalStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);

        for (int col = 0; col <= 12; col++) {
            writer.setStyle(planStyle, col, 1);
        }
        for (int col = 13; col <= 16; col++) {
            writer.setStyle(evalStyle, col, 1);
        }

        // 5.2 【新增】针对“精度评估”长表头的换行与居中样式
        CellStyle wrapHeaderStyle = workbook.createCellStyle();
        wrapHeaderStyle.cloneStyleFrom(defaultHeadStyle); // 继承白底黑字与边框
        wrapHeaderStyle.setWrapText(true); // 开启自动换行
        wrapHeaderStyle.setAlignment(HorizontalAlignment.CENTER); // 水平居中
        wrapHeaderStyle.setVerticalAlignment(VerticalAlignment.CENTER); // 垂直居中

        // 将换行样式赋给第3行（索引2）、第17列（索引16）
        writer.setStyle(wrapHeaderStyle, 16, 2);

        for (int i = 0; i < dataList.size(); i++) {
            writer.setStyle(wrapHeaderStyle, 5, 3+i);
            writer.setStyle(wrapHeaderStyle, 6, 3+i);
        }

        // 【新增】单独撑大第3行（表头行）的高度，确保换行后的括号内容完全可见
        writer.setRowHeight(2, 60);

        // --- 6. 底部备注与安全隔离的样式 ---
        int currentNextRow = writer.getCurrentRow();

        String remarks = "备注：\n" +
                "1.航天器所有者应当在实施轨道控制活动前填写完成本文件中的轨道控制计划，与理论的包含控制过程的星历文件一并提报中心进行安全性核验。\n" +
                "2.轨道控制活动完成后，航天器所有者应尽快进行轨道确定并对轨道控制活动进行效果评估，填写完成本文件中的轨道控制效果评估，与定轨后实际的控后星历文件一并提报中心。\n" +
                "3.在控后24小时星历精度评估中，以控后定轨时刻预报至熄火点后24小时的卫星轨道坐标系为参考点，计算控前定轨的外推误差。\n" +
                "4.本文件作为该航天器全寿命轨道控制活动监管记录表，航天器所有者应当保留历史轨道控制记录依序填写，切勿覆盖前期记录。";

        writer.merge(currentNextRow, currentNextRow, 0, 16, remarks, false);
        writer.setRowHeight(currentNextRow, 110);

        // 【关键改动】：使用 XSSFCellStyle 为备注区设置十六进制背景色 (例如浅灰色 #F2F2F2)
        XSSFCellStyle safeRemarkStyle = (XSSFCellStyle) workbook.createCellStyle();
        safeRemarkStyle.setVerticalAlignment(VerticalAlignment.TOP);
        safeRemarkStyle.setWrapText(true);
        safeRemarkStyle.setFillForegroundColor(getHexColor("#ffc000")); // <--- 备注区背景色
        safeRemarkStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND); // 必须设置填充模式才能生效
        writer.setStyle(safeRemarkStyle, 0, currentNextRow);

        // --- 7. 绝对定制列宽矩阵 ---
        // --- 7. 【核心调整】：更新后的绝对列宽矩阵 (+15) ---
        int[] columnWidths = {
                5,  // 0: 序号 (保持不变)
                10, // 1: norad编号 (保持不变)
                20, // 2: 航天器名称 (原15 + 15)
                18, // 3: 控制类型 (原14 + 15)
                10, // 4: 控制等级 (保持不变)
                33, // 5: 点火时刻（BJT） (原42 + 15)
                33, // 6: 熄火时刻（BJT） (原42 + 15)
                18, // 7: 累计点火次数 (原10 + 15)
                18, // 8: 累计点火时长（s） (原20)
                15, // 9: 轨控指标 (原10 + 15)
                33, // 10: 控前定轨时刻T1 (原20)
                20, // 11: 理论控制量（M） (原14 + 15)
                20, // 12: 理论燃料消耗（kg） (原14 + 15)
                10, // 13: 实际控制量 (保持不变)
                20, // 14: 实际燃料消耗（kg） (原16 + 15)
                20, // 15: 控后定轨时刻T2 (保持不变)
                35  // 16: 控后24小时星历精度评估 (保持不变)
        };

        for (int i = 0; i < columnWidths.length; i++) {
            writer.setColumnWidth(i, columnWidths[i]);
        }
        // 关闭并输出
        writer.close();
    }

    /**
     * 辅助方法：将 "#RRGGBB" 格式的 16进制颜色字符串转换为 POI 支持的 XSSFColor
     */
    private static XSSFColor getHexColor(String hexCode) {
        java.awt.Color awtColor = java.awt.Color.decode(hexCode);
        // 针对 POI 5.2.x 版本的标准写法
        return new XSSFColor(awtColor, new DefaultIndexedColorMap());
    }

    /**
     * 算法计算结果数据结构 (对应表 13 输出部分)
     */
    @Data
    public static class CalculationResult {
        private String epochNominal;     // 本星标称轨道平根-历元 (Ept_r)
        private OrbitalElements elements;  // 本星标称轨道平根 (O_TODref)

        private double lambdaTOD;        // 本星当前轨道纬度幅角 (λ_TOD)
        private double lambdaTODref;     // 本星标称轨道纬度幅角 (λ_TODref)

        private double deltaA;           // 本星当前轨道-对标称轨道半长轴差 (Δa)
        private double deltaI;           // 本星当前轨道-对标称轨道倾角差 (Δi)
        private double deltaRAAN;        // 本星当前轨道-对标称轨道升交点赤经差 (ΔΩ)
        private double deltaLambda;      // 本星当前轨道-对标称轨道相位差 (Δλ)
    }

    /**
     * 卫星标称轨道计算主方法  deltaRAANRef和deltaLambdaRef 从配置里面读取
     */
    public static CalculationResult calculateNominalOrbit(
            OrbitalElements todOrbit,
            OrbitalElements todRefOrbit,
            String epochCurrent,
            double deltaRAANRef,
            double deltaLambdaRef) {


        CalculationResult result = new CalculationResult();
        OrbitalElements orbitalElements = new OrbitalElements();
        result.setElements(orbitalElements);

        // 输出序号7: 历元保持一致
        result.setEpochNominal(epochCurrent);

        final double TWO_PI = 2.0 * Math.PI;

        // 1) 轨道半长轴
        // 公式 (3): a_TODref = a_TODst
        orbitalElements.setSemiMajorAxis(todRefOrbit.getSemiMajorAxis());
        // 公式 (4): Δa = a_TOD - a_TODref
        result.setDeltaA(todOrbit.getSemiMajorAxis() - orbitalElements.getSemiMajorAxis());

        // 2) 轨道偏心率
        // 公式 (5): e_TODref = min(0.005, e_TODst, e_TOD)
        orbitalElements.setEccentricity(Math.min(0.005, Math.min(todRefOrbit.getEccentricity(), todOrbit.getEccentricity())));

        // 3) 轨道倾角
        // 公式 (6): i_TODref = i_TOD
        orbitalElements.setInclination(todOrbit.getInclination());
        // 表13序号12要求输出倾角差 Δi = i_TOD - i_TODref (根据公式6，该值恒为0)
        result.setDeltaI(todOrbit.getInclination() - orbitalElements.getInclination());

        // 4) 升交点赤经
        // 公式 (7): Ω_TODref = mod(Ω_TODst + ΔΩ_ref, 2π)
        orbitalElements.setRightAscensionOfAscendingNode(modPositive(todRefOrbit.getRightAscensionOfAscendingNode() + deltaRAANRef, TWO_PI));
        // 公式 (8): ΔΩ = Ω_TOD - Ω_TODref
        result.setDeltaRAAN(todOrbit.getRightAscensionOfAscendingNode() - orbitalElements.getRightAscensionOfAscendingNode());

        // 5) 纬度幅角
        // 公式 (9): λ_TODref = mod(λ_TODst + Δλ_ref, 2π)
        orbitalElements.setArgOfLat(modPositive(todRefOrbit.getArgOfLat() + deltaLambdaRef, TWO_PI));
        // 公式 (10): Δλ = λ_TOD - λ_TODref
        result.setDeltaLambda(todOrbit.getArgOfLat() - orbitalElements.getArgOfLat());

        // 记录表13要求的纬度幅角输出
        result.setLambdaTOD(todOrbit.getArgOfLat());
        result.setLambdaTODref(orbitalElements.getArgOfLat());

        // 6) 近地点幅角
        // 公式 (11): ω_TODref = ω_TODst
        orbitalElements.setArgumentOfPerigee(todRefOrbit.getArgumentOfPerigee());

        // 7) 平近点角
        // 公式 (12): M_TODref = mod(λ_TODref - ω_TODref, 2π)
        orbitalElements.setMeanAnomaly(modPositive(orbitalElements.getArgOfLat() - orbitalElements.getArgumentOfPerigee(), TWO_PI));
        return result;
    }

    /**
     * 辅助方法：确保模运算结果始终为正数 [0, max)
     */
    private static double modPositive(double value, double max) {
        double result = value % max;
        if (result < 0) {
            result += max;
        }
        return result;
    }


    public static void main(String[] args) {
        // --- 4. 生成数据并写入 ---
        List<OrbitListenExcelData> dtoList = new ArrayList<>();
        for (int i = 1; i <= 5; i++) {
            OrbitListenExcelData dto = new OrbitListenExcelData();
            // 填充计划部分 (Mock 数据)
            dto.setSeq(i);
            dto.setNoradId("62584");
            dto.setSpacecraftName("微厘空间组网卫星");
            dto.setControlType("低轨工作轨道维持");
            dto.setControlLevel("一般");
            dto.setIgnitionTime(String.format("2026年01月13日03时0%d分19.000秒;\n2026年01月13日04时48分29.000秒", i));
            dto.setFlameoutTime(String.format("2026年01月13日03时4%d分19.000秒;\n2026年01月13日05时28分29.000秒", i));
            dto.setAccumulatedIgnitions(70 + i);
            dto.setAccumulatedDuration(168000 + (i * 120));
            dto.setControlTarget("半长轴");
            dto.setPreControlOrbitTime("2026年01月11日22时58分41.000秒");
            dto.setTheoreticalControlAmount(String.format("%.2f", 15935.04 + i * 5));
            dto.setTheoreticalFuelConsumption(String.format("%.4f", 0.1339 + i * 0.01));

            // 评估部分留空
            dto.setActualControlAmount("");
            dto.setActualFuelConsumption("");
            dto.setPostControlOrbitTime("");

            dtoList.add(dto);
        }
        orbitListenExcel( "微厘空间组网卫星轨道控制活动监管记录表_修复版.xlsx",dtoList);
    }

}
