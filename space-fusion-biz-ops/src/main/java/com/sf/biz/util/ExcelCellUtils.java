package com.sf.biz.util;

import cn.hutool.core.util.StrUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.CellValue;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.ss.usermodel.FormulaEvaluator;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;

/**
 * Excel 单元格解析公共工具
 * <p>
 * 各导入模板解析器共用：表头归一化、单元格取文本 / 日期、公式求值。
 * 只做格式转换，不做业务校验。
 * </p>
 *
 * @author Wh
 * @since 2026-12-21
 */
@Slf4j
public class ExcelCellUtils {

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

    private ExcelCellUtils() {
    }

    /**
     * 表头归一化：去 *、去空白、全角括号转半角、去末尾单位括号
     */
    public static String normalizeHeader(String header) {
        String text = header.replace("*", "")
                .replace("＊", "")
                .replace("（", "(")
                .replace("）", ")")
                .replace(" ", "")
                .replace("　", "")
                .replace("\n", "")
                .replace("\r", "");
        text = text.replaceAll("\\([^)]*\\)$", "");
        return text.trim();
    }

    /**
     * 单元格转字符串（公式用求值器计算）
     */
    public static String cellText(Cell cell, FormulaEvaluator evaluator) {
        if (cell == null) {
            return null;
        }
        if (cell.getCellType() == CellType.FORMULA) {
            CellValue value = evaluate(cell, evaluator, null);
            if (value == null) {
                return null;
            }
            return switch (value.getCellType()) {
                case STRING -> value.getStringValue();
                case NUMERIC -> DateUtil.isCellDateFormatted(cell)
                        ? DateUtil.getLocalDateTime(value.getNumberValue()).toLocalDate().toString()
                        : org.apache.poi.ss.util.NumberToTextConverter.toText(value.getNumberValue());
                case BOOLEAN -> String.valueOf(value.getBooleanValue());
                default -> null;
            };
        }
        return switch (cell.getCellType()) {
            case STRING -> cell.getStringCellValue();
            case NUMERIC -> DateUtil.isCellDateFormatted(cell)
                    ? cell.getLocalDateTimeCellValue().toLocalDate().toString()
                    : org.apache.poi.ss.util.NumberToTextConverter.toText(cell.getNumericCellValue());
            case BOOLEAN -> String.valueOf(cell.getBooleanCellValue());
            default -> null;
        };
    }

    /**
     * 单元格转日期
     */
    public static LocalDate cellDate(Cell cell, FormulaEvaluator evaluator) {
        if (cell == null) {
            return null;
        }
        if (cell.getCellType() == CellType.FORMULA) {
            CellValue value = evaluate(cell, evaluator, null);
            if (value == null) {
                return null;
            }
            if (value.getCellType() == CellType.NUMERIC) {
                return DateUtil.getLocalDateTime(value.getNumberValue()).toLocalDate();
            }
            if (value.getCellType() == CellType.STRING) {
                return parseDate(value.getStringValue(), null);
            }
            return null;
        }
        if (cell.getCellType() == CellType.NUMERIC) {
            return DateUtil.isCellDateFormatted(cell)
                    ? DateUtil.getLocalDateTime(cell.getNumericCellValue()).toLocalDate()
                    : null;
        }
        if (cell.getCellType() == CellType.STRING) {
            return parseDate(cell.getStringCellValue(), null);
        }
        return null;
    }

    /**
     * 文本转日期（兼容多种书写格式）
     *
     * @param rawText   原始文本
     * @param logPrefix 日志前缀（为空则不打印告警）
     */
    public static LocalDate parseDate(String rawText, String logPrefix) {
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
        log.warn("{}：无法识别的日期[{}]，已置空", StrUtil.blankToDefault(logPrefix, "Excel导入"), text);
        return null;
    }

    /**
     * 公式求值（失败按空值处理）
     */
    public static CellValue evaluate(Cell cell, FormulaEvaluator evaluator, String logPrefix) {
        if (evaluator == null) {
            return null;
        }
        try {
            return evaluator.evaluate(cell);
        } catch (Exception e) {
            log.warn("{}：公式求值失败，单元格[{}]，原因：{}", StrUtil.blankToDefault(logPrefix, "Excel导入"),
                    cell.getAddress(), e.getMessage());
            return null;
        }
    }
}
