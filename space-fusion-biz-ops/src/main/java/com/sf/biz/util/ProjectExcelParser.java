package com.sf.biz.util;

import cn.hutool.core.util.StrUtil;
import com.sf.biz.model.enums.ProjectTypeEnum;
import com.sf.biz.model.vo.project.ProjectImportRowVO;
import com.sf.core.exception.InvalidParamException;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.CellValue;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.ss.usermodel.FormulaEvaluator;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 项目导入模板解析器
 * <p>
 * 模板「项目导入」工作表一行一个项目，表头即字段中文名（不带 *，与后端注释一致）。
 * 解析只做格式转换，不做必填校验；「项目类别」列已下线，若旧模板中存在则直接忽略。
 * 预留费用、项目启动时间、时长三列为公式列，通过公式求值器实时计算，模板公式为空时按空值处理。
 * </p>
 *
 * @author Wh
 * @since 2026-11-20
 */
@Slf4j
@Component
public class ProjectExcelParser {

    /**
     * 数据工作表名
     */
    private static final String SHEET_NAME = "项目导入";

    /**
     * 数值文本提取（兼容“1,000.00 万元”这类写法）
     */
    private static final Pattern NUMERIC_PATTERN = Pattern.compile("-?\\d+(\\.\\d+)?");

    /**
     * 任务来源分隔符：顿号、中英文逗号、分号、换行
     */
    private static final Pattern TASK_SOURCE_SEPARATOR = Pattern.compile("[、,，;；\\n\\r]+");

    /**
     * 日期格式（仅日期）
     */
    private static final List<DateTimeFormatter> DATE_FORMATTERS = List.of(
            DateTimeFormatter.ofPattern("yyyy-M-d"),
            DateTimeFormatter.ofPattern("yyyy/M/d"),
            DateTimeFormatter.ofPattern("yyyy.M.d"),
            DateTimeFormatter.ofPattern("yyyyMMdd"),
            DateTimeFormatter.ofPattern("yyyy年M月d日")
    );

    /**
     * 日期格式（含时分秒）
     */
    private static final List<DateTimeFormatter> DATE_TIME_FORMATTERS = List.of(
            DateTimeFormatter.ofPattern("yyyy-M-d H:mm"),
            DateTimeFormatter.ofPattern("yyyy-M-d H:mm:ss"),
            DateTimeFormatter.ofPattern("yyyy/M/d H:mm"),
            DateTimeFormatter.ofPattern("yyyy/M/d H:mm:ss")
    );

    /**
     * 解析 Excel
     *
     * @param inputStream 文件流
     * @return 按行解析结果
     */
    public List<ProjectImportRowVO> parse(InputStream inputStream) {
        try (Workbook workbook = WorkbookFactory.create(inputStream)) {
            FormulaEvaluator evaluator = workbook.getCreationHelper().createFormulaEvaluator();
            Sheet sheet = resolveSheet(workbook);
            int headerIndex = findHeaderRow(sheet);
            if (headerIndex < 0) {
                throw new InvalidParamException("导入模板不正确，未找到表头（需包含「项目全称」「项目名称」列）");
            }
            Map<String, Integer> columnMap = readHeader(sheet.getRow(headerIndex));

            List<ProjectImportRowVO> rows = new ArrayList<>();
            for (int rowIndex = headerIndex + 1; rowIndex <= sheet.getLastRowNum(); rowIndex++) {
                Row row = sheet.getRow(rowIndex);
                if (row == null || isEmptyRow(row, columnMap, evaluator)) {
                    continue;
                }
                rows.add(toImportRow(row, rowIndex + 1, columnMap, evaluator));
            }
            return rows;
        } catch (InvalidParamException e) {
            throw e;
        } catch (Exception e) {
            log.error("解析项目导入模板失败", e);
            throw new InvalidParamException("Excel 解析失败：" + e.getMessage());
        }
    }

    /**
     * 定位数据工作表：优先「项目导入」，否则取第一个含表头的工作表
     */
    private Sheet resolveSheet(Workbook workbook) {
        Sheet sheet = workbook.getSheet(SHEET_NAME);
        if (sheet != null) {
            return sheet;
        }
        for (int index = 0; index < workbook.getNumberOfSheets(); index++) {
            Sheet candidate = workbook.getSheetAt(index);
            if (findHeaderRow(candidate) >= 0) {
                return candidate;
            }
        }
        throw new InvalidParamException("未找到「项目导入」工作表，请使用项目导入模板");
    }

    /**
     * 找表头行：同时包含「项目全称」和「项目名称」列
     */
    private int findHeaderRow(Sheet sheet) {
        int lastRow = Math.min(sheet.getLastRowNum(), 10);
        for (int rowIndex = 0; rowIndex <= lastRow; rowIndex++) {
            Row row = sheet.getRow(rowIndex);
            if (row == null || row.getLastCellNum() < 0) {
                continue;
            }
            boolean hasProjectName = false;
            boolean hasProjectNumber = false;
            for (int column = 0; column < row.getLastCellNum(); column++) {
                String field = headerToField(cellText(row.getCell(column), null));
                hasProjectName = hasProjectName || "projectName".equals(field);
                hasProjectNumber = hasProjectNumber || "projectNumber".equals(field);
            }
            if (hasProjectName && hasProjectNumber) {
                return rowIndex;
            }
        }
        return -1;
    }

    /**
     * 读取表头 -> 字段名与列下标
     */
    private Map<String, Integer> readHeader(Row headerRow) {
        Map<String, Integer> columnMap = new HashMap<>();
        if (headerRow == null || headerRow.getLastCellNum() < 0) {
            throw new InvalidParamException("导入模板表头为空，请使用项目导入模板");
        }
        for (int column = 0; column < headerRow.getLastCellNum(); column++) {
            String field = headerToField(cellText(headerRow.getCell(column), null));
            if (StrUtil.isNotBlank(field)) {
                columnMap.putIfAbsent(field, column);
            }
        }
        if (!columnMap.containsKey("projectName") || !columnMap.containsKey("projectNumber")) {
            throw new InvalidParamException("导入模板不正确，缺少「项目全称」或「项目名称」列");
        }
        return columnMap;
    }

    /**
     * 表头名称转字段名（忽略 *、空白、单位括号；兼容旧列名）
     */
    private String headerToField(String header) {
        if (StrUtil.isBlank(header)) {
            return null;
        }
        return switch (normalizeHeader(header)) {
            case "项目全称" -> "projectName";
            case "项目名称" -> "projectNumber";
            case "项目类型" -> "projectType";
            case "业务类型" -> "businessType";
            case "项目类型属性" -> "projectTypeAttr";
            case "项目负责人" -> "projectLeaderName";
            case "承研单位" -> "undertakingUnit";
            case "经费渠道" -> "fundingChannel";
            case "日期", "创建日期" -> "creationDate";
            case "经费概算" -> "budgetEstimate";
            case "预计总成本" -> "estimatedTotalCost";
            case "预留费用" -> "reservedCost";
            case "项目启动时间" -> "startTime";
            case "研制开始时间" -> "devStartDate";
            case "研制结束时间" -> "devEndDate";
            case "时长" -> "devDurationDays";
            case "任务来源" -> "taskSourceList";
            case "立项依据" -> "establishmentBasis";
            case "交付物" -> "deliverables";
            case "进度安排" -> "schedulePlan";
            case "其他需要说明的事项", "其他说明" -> "otherNotes";
            // 项目类别已下线，旧模板中该列直接忽略
            default -> null;
        };
    }

    /**
     * 表头归一化：去 *、去空白、全角括号转半角、去末尾单位括号
     */
    private String normalizeHeader(String header) {
        String text = header.replace("*", "")
                .replace("＊", "")
                .replace("（", "(")
                .replace("）", ")")
                .replace(" ", "")
                .replace("\u3000", "")
                .replace("\n", "")
                .replace("\r", "");
        text = text.replaceAll("\\([^)]*\\)$", "");
        return text.trim();
    }

    /**
     * 一行数据 -> 导入行VO
     */
    private ProjectImportRowVO toImportRow(Row row, int rowNum, Map<String, Integer> columnMap,
                                           FormulaEvaluator evaluator) {
        ProjectImportRowVO vo = new ProjectImportRowVO();
        vo.setRowNum(rowNum);
        vo.setCreationDate(cellDate(getCell(row, columnMap, "creationDate"), evaluator));
        vo.setProjectName(text(row, columnMap, "projectName", evaluator));
        vo.setProjectNumber(text(row, columnMap, "projectNumber", evaluator));
        vo.setBusinessType(text(row, columnMap, "businessType", evaluator));
        vo.setProjectTypeAttr(text(row, columnMap, "projectTypeAttr", evaluator));
        vo.setEstablishmentBasis(text(row, columnMap, "establishmentBasis", evaluator));
        vo.setTaskSourceList(parseTaskSource(text(row, columnMap, "taskSourceList", evaluator)));
        vo.setUndertakingUnit(text(row, columnMap, "undertakingUnit", evaluator));
        vo.setProjectLeaderName(text(row, columnMap, "projectLeaderName", evaluator));
        vo.setFundingChannel(text(row, columnMap, "fundingChannel", evaluator));
        vo.setBudgetEstimate(cellDecimal(getCell(row, columnMap, "budgetEstimate"), evaluator));
        vo.setEstimatedTotalCost(cellDecimal(getCell(row, columnMap, "estimatedTotalCost"), evaluator));
        vo.setReservedCost(cellDecimal(getCell(row, columnMap, "reservedCost"), evaluator));
        vo.setDevStartDate(cellDate(getCell(row, columnMap, "devStartDate"), evaluator));
        vo.setDevEndDate(cellDate(getCell(row, columnMap, "devEndDate"), evaluator));
        vo.setDevDurationDays(cellInteger(getCell(row, columnMap, "devDurationDays"), evaluator));
        vo.setDeliverables(text(row, columnMap, "deliverables", evaluator));
        vo.setStartTime(cellDate(getCell(row, columnMap, "startTime"), evaluator));
        vo.setSchedulePlan(text(row, columnMap, "schedulePlan", evaluator));
        vo.setOtherNotes(text(row, columnMap, "otherNotes", evaluator));
        vo.setProjectType(parseProjectType(text(row, columnMap, "projectType", evaluator)));
        return vo;
    }

    /**
     * 空行判断：所有映射列均为空即视为空行
     */
    private boolean isEmptyRow(Row row, Map<String, Integer> columnMap, FormulaEvaluator evaluator) {
        for (Integer column : columnMap.values()) {
            if (StrUtil.isNotBlank(cellText(row.getCell(column), evaluator))) {
                return false;
            }
        }
        return true;
    }

    private Cell getCell(Row row, Map<String, Integer> columnMap, String field) {
        Integer column = columnMap.get(field);
        return column == null ? null : row.getCell(column);
    }

    private String text(Row row, Map<String, Integer> columnMap, String field, FormulaEvaluator evaluator) {
        return StrUtil.trimToNull(cellText(getCell(row, columnMap, field), evaluator));
    }

    /**
     * 单元格转字符串（公式用求值器计算）
     */
    private String cellText(Cell cell, FormulaEvaluator evaluator) {
        if (cell == null) {
            return null;
        }
        if (cell.getCellType() == CellType.FORMULA) {
            CellValue value = evaluate(cell, evaluator);
            if (value == null) {
                return null;
            }
            return switch (value.getCellType()) {
                case STRING -> value.getStringValue();
                case NUMERIC -> DateUtil.isCellDateFormatted(cell)
                        ? DateUtil.getLocalDateTime(value.getNumberValue()).toLocalDate().toString()
                        : BigDecimal.valueOf(value.getNumberValue()).stripTrailingZeros().toPlainString();
                case BOOLEAN -> String.valueOf(value.getBooleanValue());
                default -> null;
            };
        }
        return switch (cell.getCellType()) {
            case STRING -> cell.getStringCellValue();
            case NUMERIC -> DateUtil.isCellDateFormatted(cell)
                    ? cell.getLocalDateTimeCellValue().toLocalDate().toString()
                    : BigDecimal.valueOf(cell.getNumericCellValue()).stripTrailingZeros().toPlainString();
            case BOOLEAN -> String.valueOf(cell.getBooleanCellValue());
            default -> null;
        };
    }

    /**
     * 单元格转日期
     */
    private LocalDate cellDate(Cell cell, FormulaEvaluator evaluator) {
        if (cell == null) {
            return null;
        }
        if (cell.getCellType() == CellType.FORMULA) {
            CellValue value = evaluate(cell, evaluator);
            if (value == null) {
                return null;
            }
            if (value.getCellType() == CellType.NUMERIC) {
                return DateUtil.getLocalDateTime(value.getNumberValue()).toLocalDate();
            }
            if (value.getCellType() == CellType.STRING) {
                return parseDate(value.getStringValue());
            }
            return null;
        }
        if (cell.getCellType() == CellType.NUMERIC) {
            return DateUtil.isCellDateFormatted(cell)
                    ? cell.getLocalDateTimeCellValue().toLocalDate()
                    : null;
        }
        if (cell.getCellType() == CellType.STRING) {
            return parseDate(cell.getStringCellValue());
        }
        return null;
    }

    /**
     * 文本转日期
     */
    private LocalDate parseDate(String rawText) {
        String text = StrUtil.trim(rawText);
        if (StrUtil.isBlank(text)) {
            return null;
        }
        for (DateTimeFormatter formatter : DATE_FORMATTERS) {
            try {
                return LocalDate.parse(text, formatter);
            } catch (DateTimeParseException ignored) {
                // 继续尝试下一种格式
            }
        }
        for (DateTimeFormatter formatter : DATE_TIME_FORMATTERS) {
            try {
                return LocalDateTime.parse(text, formatter).toLocalDate();
            } catch (DateTimeParseException ignored) {
                // 继续尝试下一种格式
            }
        }
        log.warn("项目导入：无法识别的日期[{}]，已置空", text);
        return null;
    }

    /**
     * 单元格转金额（空值返回 null，不写 0）
     */
    private BigDecimal cellDecimal(Cell cell, FormulaEvaluator evaluator) {
        if (cell == null) {
            return null;
        }
        if (cell.getCellType() == CellType.FORMULA) {
            CellValue value = evaluate(cell, evaluator);
            if (value == null) {
                return null;
            }
            if (value.getCellType() == CellType.NUMERIC) {
                return BigDecimal.valueOf(value.getNumberValue());
            }
            if (value.getCellType() == CellType.STRING) {
                return parseDecimal(value.getStringValue());
            }
            return null;
        }
        if (cell.getCellType() == CellType.NUMERIC) {
            return BigDecimal.valueOf(cell.getNumericCellValue());
        }
        if (cell.getCellType() == CellType.STRING) {
            return parseDecimal(cell.getStringCellValue());
        }
        return null;
    }

    /**
     * 文本转金额
     */
    private BigDecimal parseDecimal(String rawText) {
        String text = StrUtil.trim(rawText);
        if (StrUtil.isBlank(text) || "-".equals(text) || "/".equals(text)) {
            return null;
        }
        Matcher matcher = NUMERIC_PATTERN.matcher(text.replace(",", "").replace("，", ""));
        if (!matcher.find()) {
            return null;
        }
        try {
            return new BigDecimal(matcher.group());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * 单元格转整数
     */
    private Integer cellInteger(Cell cell, FormulaEvaluator evaluator) {
        BigDecimal value = cellDecimal(cell, evaluator);
        return value == null ? null : value.intValue();
    }

    /**
     * 公式求值（失败按空值处理）
     */
    private CellValue evaluate(Cell cell, FormulaEvaluator evaluator) {
        if (evaluator == null) {
            return null;
        }
        try {
            return evaluator.evaluate(cell);
        } catch (Exception e) {
            log.warn("项目导入：公式求值失败，单元格[{}]，原因：{}", cell.getAddress(), e.getMessage());
            return null;
        }
    }

    /**
     * 解析项目类型：支持中文名称或 1/2
     */
    private ProjectTypeEnum parseProjectType(String text) {
        if (StrUtil.isBlank(text)) {
            return null;
        }
        String value = StrUtil.trim(text);
        for (ProjectTypeEnum type : ProjectTypeEnum.values()) {
            if (String.valueOf(type.getCode()).equals(value) || type.getLabel().equals(value)) {
                return type;
            }
        }
        if (value.contains("开拓")) {
            return ProjectTypeEnum.DEVELOPMENT;
        }
        if (value.contains("立项")) {
            return ProjectTypeEnum.ESTABLISHED;
        }
        log.warn("项目导入：无法识别的项目类型[{}]，已置空", value);
        return null;
    }

    /**
     * 任务来源拆分（顿号/逗号/分号/换行），去空去重
     */
    private List<String> parseTaskSource(String text) {
        if (StrUtil.isBlank(text)) {
            return null;
        }
        return Arrays.stream(TASK_SOURCE_SEPARATOR.split(text))
                .map(StrUtil::trim)
                .filter(StrUtil::isNotBlank)
                .distinct()
                .toList();
    }

}
