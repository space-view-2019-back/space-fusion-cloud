package com.sf.biz.util;

import cn.hutool.core.util.StrUtil;
import com.sf.biz.model.enums.ContractNatureEnum;
import com.sf.biz.model.vo.contract.ContractImportRowVO;
import com.sf.core.exception.InvalidParamException;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellValue;
import org.apache.poi.ss.usermodel.FormulaEvaluator;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 合同导入模板解析器
 * <p>
 * 模板「合同导入」工作表一行一个合同，表头即字段中文名（不带 *，与后端 DTO 注释一致）。
 * 只解析模板中出现的列（合同标的、合同标的节点、是否为系统节点不参与导入），
 * 解析只做格式转换，不做必填校验。
 * </p>
 *
 * @author Wh
 * @since 2026-11-20
 */
@Slf4j
@Component
public class ContractExcelParser {

    /**
     * 数据工作表名
     */
    private static final String SHEET_NAME = "合同导入";

    /**
     * 日志前缀
     */
    private static final String LOG_PREFIX = "合同导入";


    /**
     * 解析 Excel
     *
     * @param inputStream 文件流
     * @return 按行解析结果
     */
    public List<ContractImportRowVO> parse(InputStream inputStream) {
        try (Workbook workbook = WorkbookFactory.create(inputStream)) {
            FormulaEvaluator evaluator = workbook.getCreationHelper().createFormulaEvaluator();
            Sheet sheet = resolveSheet(workbook);
            int headerIndex = findHeaderRow(sheet);
            if (headerIndex < 0) {
                throw new InvalidParamException("导入模板不正确，未找到表头（需包含「合同名称」「合同编号」列）");
            }
            Map<String, Integer> columnMap = readHeader(sheet.getRow(headerIndex));

            List<ContractImportRowVO> rows = new ArrayList<>();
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
            log.error("解析合同导入模板失败", e);
            throw new InvalidParamException("Excel 解析失败：" + e.getMessage());
        }
    }

    /**
     * 定位数据工作表：优先「合同导入」，否则取第一个含表头的工作表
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
        throw new InvalidParamException("未找到「合同导入」工作表，请使用合同导入模板");
    }

    /**
     * 找表头行：同时包含「合同名称」和「合同编号」列
     */
    private int findHeaderRow(Sheet sheet) {
        int lastRow = Math.min(sheet.getLastRowNum(), 10);
        for (int rowIndex = 0; rowIndex <= lastRow; rowIndex++) {
            Row row = sheet.getRow(rowIndex);
            if (row == null || row.getLastCellNum() < 0) {
                continue;
            }
            boolean hasContractName = false;
            boolean hasContractNumber = false;
            for (int column = 0; column < row.getLastCellNum(); column++) {
                String field = headerToField(cellText(row.getCell(column), null));
                hasContractName = hasContractName || "contractName".equals(field);
                hasContractNumber = hasContractNumber || "contractNumber".equals(field);
            }
            if (hasContractName && hasContractNumber) {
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
            throw new InvalidParamException("导入模板表头为空，请使用合同导入模板");
        }
        for (int column = 0; column < headerRow.getLastCellNum(); column++) {
            String field = headerToField(cellText(headerRow.getCell(column), null));
            if (StrUtil.isNotBlank(field)) {
                columnMap.putIfAbsent(field, column);
            }
        }
        if (!columnMap.containsKey("contractName") || !columnMap.containsKey("contractNumber")) {
            throw new InvalidParamException("导入模板不正确，缺少「合同名称」或「合同编号」列");
        }
        return columnMap;
    }

    /**
     * 表头名称转字段名（忽略 *、空白、单位括号；兼容旧列名「签约日期」）
     */
    private String headerToField(String header) {
        if (StrUtil.isBlank(header)) {
            return null;
        }
        return switch (normalizeHeader(header)) {
            case "合同名称" -> "contractName";
            case "合同编号" -> "contractNumber";
            case "对方单位" -> "counterpartyUnit";
            case "项目合同类型" -> "contractNature";
            case "采购方式" -> "procurementMethod";
            case "签署时间", "签约日期" -> "signingDate";
            case "合同经办人" -> "contractHandlerName";
            // 合同标的、合同标的节点不参与导入，旧模板中出现也直接忽略
            default -> null;
        };
    }

    /**
     * 表头归一化：去 *、去空白、全角括号转半角、去末尾单位括号
     */
    private String normalizeHeader(String header) {
        return ExcelCellUtils.normalizeHeader(header);
    }

    /**
     * 一行数据 -> 导入行VO
     */
    private ContractImportRowVO toImportRow(Row row, int rowNum, Map<String, Integer> columnMap,
                                            FormulaEvaluator evaluator) {
        ContractImportRowVO vo = new ContractImportRowVO();
        vo.setRowNum(rowNum);
        vo.setContractName(text(row, columnMap, "contractName", evaluator));
        vo.setContractNumber(text(row, columnMap, "contractNumber", evaluator));
        vo.setCounterpartyUnit(text(row, columnMap, "counterpartyUnit", evaluator));
        vo.setContractNature(parseContractNature(text(row, columnMap, "contractNature", evaluator)));
        vo.setProcurementMethod(text(row, columnMap, "procurementMethod", evaluator));
        vo.setSigningDate(cellDate(getCell(row, columnMap, "signingDate"), evaluator));
        vo.setContractHandlerName(text(row, columnMap, "contractHandlerName", evaluator));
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
        return ExcelCellUtils.cellText(cell, evaluator);
    }

    /**
     * 单元格转日期
     */
    private LocalDate cellDate(Cell cell, FormulaEvaluator evaluator) {
        return ExcelCellUtils.cellDate(cell, evaluator);
    }

    /**
     * 文本转日期
     */
    private LocalDate parseDate(String rawText) {
        return ExcelCellUtils.parseDate(rawText, LOG_PREFIX);
    }

    /**
     * 公式求值（失败按空值处理）
     */
    private CellValue evaluate(Cell cell, FormulaEvaluator evaluator) {
        return ExcelCellUtils.evaluate(cell, evaluator, LOG_PREFIX);
    }

    /**
     * 解析项目合同类型：支持中文名称或 RECEIVABLE/EXPENDITURE
     */
    private ContractNatureEnum parseContractNature(String text) {
        if (StrUtil.isBlank(text)) {
            return null;
        }
        String value = StrUtil.trim(text);
        ContractNatureEnum byValue = ContractNatureEnum.fromValue(value);
        if (byValue != null) {
            return byValue;
        }
        if (value.contains("收款")) {
            return ContractNatureEnum.RECEIVABLE;
        }
        if (value.contains("付款")) {
            return ContractNatureEnum.EXPENDITURE;
        }
        log.warn("合同导入：无法识别的项目合同类型[{}]，已置空", value);
        return null;
    }

}
