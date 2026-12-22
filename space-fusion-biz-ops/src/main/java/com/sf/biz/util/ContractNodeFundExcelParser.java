package com.sf.biz.util;

import cn.hutool.core.util.StrUtil;
import com.sf.biz.model.vo.contract.ContractNodeFundImportRowVO;
import com.sf.core.exception.InvalidParamException;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.Cell;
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
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 合同节点收付款实绩导入模板解析器
 * <p>
 * 模板「收付款实绩导入」工作表一行一条收 / 付款实绩，表头即列中文名（不带 *、不带单位括号）：
 * 序号、类型、项目名称、所属合同、合同标的、节点名称、金额（万元）、收/付款日期、付款单位、
 * 收/付款描述、发票类型、税率（%）、实际完成时间、是否已收到发票。
 * 解析只做格式转换，不做必填校验，也不查库。
 * </p>
 *
 * @author Wh
 * @since 2026-12-21
 */
@Slf4j
@Component
public class ContractNodeFundExcelParser {

    /**
     * 数据工作表名
     */
    private static final String SHEET_NAME = "收付款实绩导入";

    /**
     * 日志前缀
     */
    private static final String LOG_PREFIX = "收付款实绩导入";

    /**
     * 解析 Excel
     *
     * @param inputStream 文件流
     * @return 按行解析结果
     */
    public List<ContractNodeFundImportRowVO> parse(InputStream inputStream) {
        try (Workbook workbook = WorkbookFactory.create(inputStream)) {
            FormulaEvaluator evaluator = workbook.getCreationHelper().createFormulaEvaluator();
            Sheet sheet = resolveSheet(workbook);
            int headerIndex = findHeaderRow(sheet);
            if (headerIndex < 0) {
                throw new InvalidParamException("导入模板不正确，未找到表头（需包含「类型」「节点名称」「金额」列）");
            }
            Map<String, Integer> columnMap = readHeader(sheet.getRow(headerIndex));

            List<ContractNodeFundImportRowVO> rows = new ArrayList<>();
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
            log.error("解析收付款实绩导入模板失败", e);
            throw new InvalidParamException("Excel 解析失败：" + e.getMessage());
        }
    }

    /**
     * 定位数据工作表：优先「收付款实绩导入」，否则取第一个含表头的工作表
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
        throw new InvalidParamException("未找到「收付款实绩导入」工作表，请使用收付款实绩导入模板");
    }

    /**
     * 找表头行：同时包含「类型」「节点名称」「金额」列
     */
    private int findHeaderRow(Sheet sheet) {
        int lastRow = Math.min(sheet.getLastRowNum(), 10);
        for (int rowIndex = 0; rowIndex <= lastRow; rowIndex++) {
            Row row = sheet.getRow(rowIndex);
            if (row == null || row.getLastCellNum() < 0) {
                continue;
            }
            boolean hasType = false;
            boolean hasNodeName = false;
            boolean hasAmount = false;
            for (int column = 0; column < row.getLastCellNum(); column++) {
                String field = headerToField(ExcelCellUtils.cellText(row.getCell(column), null));
                hasType = hasType || "fundType".equals(field);
                hasNodeName = hasNodeName || "nodeName".equals(field);
                hasAmount = hasAmount || "amount".equals(field);
            }
            if (hasType && hasNodeName && hasAmount) {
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
            throw new InvalidParamException("导入模板表头为空，请使用收付款实绩导入模板");
        }
        for (int column = 0; column < headerRow.getLastCellNum(); column++) {
            String field = headerToField(ExcelCellUtils.cellText(headerRow.getCell(column), null));
            if (StrUtil.isNotBlank(field)) {
                columnMap.putIfAbsent(field, column);
            }
        }
        if (!columnMap.containsKey("fundType") || !columnMap.containsKey("nodeName")
                || !columnMap.containsKey("amount")) {
            throw new InvalidParamException("导入模板不正确，缺少「类型」「节点名称」或「金额」列");
        }
        return columnMap;
    }

    /**
     * 表头名称转字段名（忽略 *、空白、单位括号）
     */
    private String headerToField(String header) {
        if (StrUtil.isBlank(header)) {
            return null;
        }
        return switch (ExcelCellUtils.normalizeHeader(header)) {
            case "类型", "收/付款类型" -> "fundType";
            case "项目名称", "项目全称", "项目代号", "项目编号" -> "projectName";
            case "所属合同", "合同名称", "合同编号" -> "contractName";
            case "合同标的", "标的内容", "标的名称" -> "subjectContent";
            case "节点名称" -> "nodeName";
            case "金额", "金额(万元)", "收/付款金额", "合同节点金额" -> "amount";
            case "收/付款日期", "收付款日期", "收款日期", "付款日期" -> "fundDate";
            case "付款单位" -> "payerUnit";
            case "收/付款描述", "收付款描述" -> "fundDescription";
            case "发票类型" -> "invoiceType";
            case "税率" -> "taxRate";
            case "实际完成时间" -> "actualCompletionDate";
            case "是否已收到发票" -> "receivedInvoice";
            // 序号仅为行标识，不参与导入
            default -> null;
        };
    }

    /**
     * 一行数据 -> 导入行VO
     */
    private ContractNodeFundImportRowVO toImportRow(Row row, int rowNum, Map<String, Integer> columnMap,
                                                     FormulaEvaluator evaluator) {
        ContractNodeFundImportRowVO vo = new ContractNodeFundImportRowVO();
        vo.setRowNum(rowNum);
        vo.setFundType(text(row, columnMap, "fundType", evaluator));
        vo.setProjectName(text(row, columnMap, "projectName", evaluator));
        vo.setContractName(text(row, columnMap, "contractName", evaluator));
        vo.setSubjectContent(text(row, columnMap, "subjectContent", evaluator));
        vo.setNodeName(text(row, columnMap, "nodeName", evaluator));
        vo.setAmount(parseAmount(text(row, columnMap, "amount", evaluator)));
        vo.setFundDate(parseDate(getCell(row, columnMap, "fundDate"), evaluator));
        vo.setPayerUnit(text(row, columnMap, "payerUnit", evaluator));
        vo.setFundDescription(text(row, columnMap, "fundDescription", evaluator));
        vo.setInvoiceType(text(row, columnMap, "invoiceType", evaluator));
        vo.setTaxRate(parseAmount(text(row, columnMap, "taxRate", evaluator)));
        vo.setActualCompletionDate(parseDate(getCell(row, columnMap, "actualCompletionDate"), evaluator));
        vo.setReceivedInvoice(parseBoolean(text(row, columnMap, "receivedInvoice", evaluator)));
        return vo;
    }

    /**
     * 空行判断：所有映射列均为空即视为空行
     */
    private boolean isEmptyRow(Row row, Map<String, Integer> columnMap, FormulaEvaluator evaluator) {
        for (Integer column : columnMap.values()) {
            if (StrUtil.isNotBlank(ExcelCellUtils.cellText(row.getCell(column), evaluator))) {
                return false;
            }
        }
        return true;
    }

    /**
     * 文本转金额（格式非法返回 null，由业务层给出错误提示）
     */
    private BigDecimal parseAmount(String text) {
        if (StrUtil.isBlank(text)) {
            return null;
        }
        try {
            return new BigDecimal(text.trim().replace(",", "").replace("，", ""));
        } catch (NumberFormatException e) {
            log.warn("{}：无法识别的数值[{}]，已置空", LOG_PREFIX, text);
            return null;
        }
    }

    /**
     * 日期解析：兼容日期单元格、文本日期、Excel 序列号三种写法
     */
    private LocalDate parseDate(Cell cell, FormulaEvaluator evaluator) {
        LocalDate date = ExcelCellUtils.cellDate(cell, evaluator);
        if (date != null) {
            return date;
        }
        String text = StrUtil.trimToNull(ExcelCellUtils.cellText(cell, evaluator));
        if (text == null) {
            return null;
        }
        if (StrUtil.isNumeric(text)) {
            try {
                return DateUtil.getLocalDateTime(Double.parseDouble(text)).toLocalDate();
            } catch (Exception e) {
                log.warn("{}：无法识别的日期序列号[{}]，已置空", LOG_PREFIX, text);
                return null;
            }
        }
        return ExcelCellUtils.parseDate(text, LOG_PREFIX);
    }

    /**
     * 文本转布尔（是 / 否；空值返回 null）
     */
    private Boolean parseBoolean(String text) {
        if (StrUtil.isBlank(text)) {
            return null;
        }
        if ("是".equals(text) || "true".equalsIgnoreCase(text) || "Y".equalsIgnoreCase(text)) {
            return Boolean.TRUE;
        }
        if ("否".equals(text) || "false".equalsIgnoreCase(text) || "N".equalsIgnoreCase(text)) {
            return Boolean.FALSE;
        }
        return null;
    }

    private Cell getCell(Row row, Map<String, Integer> columnMap, String field) {
        Integer column = columnMap.get(field);
        return column == null ? null : row.getCell(column);
    }

    private String text(Row row, Map<String, Integer> columnMap, String field, FormulaEvaluator evaluator) {
        return StrUtil.trimToNull(ExcelCellUtils.cellText(getCell(row, columnMap, field), evaluator));
    }

}
