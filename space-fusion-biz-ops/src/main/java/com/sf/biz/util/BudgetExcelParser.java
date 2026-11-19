package com.sf.biz.util;

import cn.hutool.core.util.StrUtil;
import com.sf.biz.model.bo.budget.BudgetExcelBlock;
import com.sf.biz.model.bo.budget.BudgetExcelNode;
import com.sf.biz.model.bo.budget.BudgetExcelParseResult;
import com.sf.biz.model.enums.ProjectTypeEnum;
import com.sf.core.exception.InvalidParamException;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 项目预算完成分析表解析器
 * <p>
 * 输入即「项目预算完成分析表.xlsx」：第 1 行标题，第 2 行部门/年度，
 * 表头含「项目编号 / 预算科目 / 上年（预算数/完成数/差额/完成率）/ 本年（同）」，
 * 数据区按项目编号前缀形成树：预研项目/型号项目 → 年度 → 项目 → 一级科目 → 二级明细。
 * </p>
 * <p>只解析「预研项目」「型号项目」两块；部门费、归口费用整块跳过。</p>
 *
 * @author Wh
 * @since 2026-11-18
 */
@Slf4j
@Component
public class BudgetExcelParser {

    /**
     * 开拓项目（预研）块名
     */
    private static final String BLOCK_DEVELOPMENT = "预研项目";

    /**
     * 立项项目（型号）块名
     */
    private static final String BLOCK_ESTABLISHED = "型号项目";

    private static final Pattern YEAR_PATTERN = Pattern.compile("(20\\d{2})");

    private static final int DEFAULT_AMOUNT_COLUMN = 7;

    private static final int DEFAULT_EXEC_COLUMN = 8;

    /**
     * 解析 Excel
     *
     * @param inputStream 文件流
     * @return 解析结果
     */
    public BudgetExcelParseResult parse(InputStream inputStream) {
        BudgetExcelParseResult result = new BudgetExcelParseResult();
        try (Workbook workbook = WorkbookFactory.create(inputStream)) {
            Sheet sheet = workbook.getSheetAt(0);
            result.setDeptName(StrUtil.trim(cellString(getCell(sheet, 1, 1))));
            result.setBudgetYear(readYear(sheet));

            int headerRow = findHeaderRow(sheet);
            result.setHeaderRow(headerRow + 1);
            detectAmountColumns(sheet, headerRow, result);

            List<RowData> rows = readRows(sheet, headerRow + 1, result);
            if (rows.isEmpty()) {
                result.getWarnings().add("未读取到有效数据行，请确认 Excel 是否为「项目预算完成分析表」格式");
                return result;
            }

            for (int idx = 0; idx < rows.size(); idx++) {
                RowData row = rows.get(idx);
                ProjectTypeEnum projectType = resolveBlockType(row.name);
                if (projectType == null) {
                    continue;
                }
                BudgetExcelBlock block = buildBlock(rows, idx, projectType);
                if (block != null && !block.getNodes().isEmpty()) {
                    result.getBlocks().add(block);
                }
            }

            if (result.getBlocks().isEmpty()) {
                result.getWarnings().add("未识别到「预研项目」或「型号项目」数据块，部门费/归口费用不需要导入");
            }
            return result;
        } catch (InvalidParamException e) {
            throw e;
        } catch (Exception e) {
            log.error("解析预算分析表失败", e);
            throw new InvalidParamException("Excel 解析失败：" + e.getMessage());
        }
    }

    /**
     * 识别块类型
     */
    private ProjectTypeEnum resolveBlockType(String name) {
        String normalized = BudgetNameUtil.normalize(name);
        if (BLOCK_DEVELOPMENT.equals(normalized)) {
            return ProjectTypeEnum.DEVELOPMENT;
        }
        if (BLOCK_ESTABLISHED.equals(normalized)) {
            return ProjectTypeEnum.ESTABLISHED;
        }
        return null;
    }

    /**
     * 构建一个块（根 + 子树）
     */
    private BudgetExcelBlock buildBlock(List<RowData> rows, int rootIndex, ProjectTypeEnum projectType) {
        RowData root = rows.get(rootIndex);
        List<RowData> blockRows = new ArrayList<>();
        blockRows.add(root);
        // 块内数据：项目编号以前缀延续，遇到不延续的行即块结束（如下一个一级块）
        for (int idx = rootIndex + 1; idx < rows.size(); idx++) {
            RowData row = rows.get(idx);
            if (row.code.length() <= root.code.length() || !row.code.startsWith(root.code)) {
                break;
            }
            blockRows.add(row);
        }

        Map<String, BudgetExcelNode> nodeMap = new LinkedHashMap<>();
        for (RowData row : blockRows) {
            BudgetExcelNode node = new BudgetExcelNode();
            node.setRowNo(row.rowNo);
            node.setCode(row.code);
            node.setName(row.name);
            node.setAmount(row.amount);
            node.setExecAmount(row.execAmount);
            nodeMap.put(row.code, node);
        }
        // 父节点 = 最长前缀
        for (BudgetExcelNode node : nodeMap.values()) {
            String parentCode = null;
            for (String candidate : nodeMap.keySet()) {
                if (candidate.length() < node.getCode().length()
                        && node.getCode().startsWith(candidate)
                        && (parentCode == null || candidate.length() > parentCode.length())) {
                    parentCode = candidate;
                }
            }
            if (parentCode != null) {
                nodeMap.get(parentCode).getChildren().add(node);
            }
        }

        BudgetExcelBlock block = new BudgetExcelBlock();
        block.setBlockName(root.name);
        block.setProjectType(projectType);
        block.setRoot(nodeMap.get(root.code));
        block.setNodes(new ArrayList<>(nodeMap.values()));
        return block;
    }

    /**
     * 读取数据行
     */
    private List<RowData> readRows(Sheet sheet, int startRow, BudgetExcelParseResult result) {
        List<RowData> rows = new ArrayList<>();
        for (int rowIdx = startRow; rowIdx <= sheet.getLastRowNum(); rowIdx++) {
            Row row = sheet.getRow(rowIdx);
            if (row == null) {
                continue;
            }
            String code = StrUtil.trim(cellString(row.getCell(0)));
            String name = StrUtil.trim(cellString(row.getCell(1)));
            if (StrUtil.isBlank(code) || StrUtil.isBlank(name)) {
                continue;
            }
            RowData data = new RowData();
            data.rowNo = rowIdx + 1;
            data.code = code;
            data.name = name;
            data.amount = cellDecimal(row.getCell(result.getAmountColumn() - 1));
            data.execAmount = cellDecimal(row.getCell(result.getExecColumn() - 1));
            rows.add(data);
        }
        return rows;
    }

    /**
     * 找表头行（A 列含「项目编号」）
     */
    private int findHeaderRow(Sheet sheet) {
        for (int rowIdx = 0; rowIdx <= Math.min(sheet.getLastRowNum(), 20); rowIdx++) {
            Row row = sheet.getRow(rowIdx);
            if (row == null) {
                continue;
            }
            String text = cellString(row.getCell(0));
            if (StrUtil.isNotBlank(text) && BudgetNameUtil.normalize(text).contains("项目编号")) {
                return rowIdx;
            }
        }
        throw new InvalidParamException("未找到表头行（A 列应包含「项目编号」），请使用项目预算完成分析表模板");
    }

    /**
     * 识别年份列位置：本年预算数 + 完成数（已执行）
     */
    private void detectAmountColumns(Sheet sheet, int headerRow, BudgetExcelParseResult result) {
        result.setAmountColumn(DEFAULT_AMOUNT_COLUMN);
        result.setExecColumn(DEFAULT_EXEC_COLUMN);
        for (int rowIdx = Math.max(0, headerRow - 2); rowIdx <= headerRow + 2; rowIdx++) {
            Row row = sheet.getRow(rowIdx);
            if (row == null) {
                continue;
            }
            for (int colIdx = 0; colIdx < row.getLastCellNum(); colIdx++) {
                String text = BudgetNameUtil.normalize(cellString(row.getCell(colIdx)));
                if (text.startsWith("本年预算数")) {
                    result.setAmountColumn(colIdx + 1);
                    result.setExecColumn(colIdx + 2);
                    return;
                }
            }
        }
    }

    /**
     * 读取年度：优先 C2，其次在前两行找四位年份
     */
    private Integer readYear(Sheet sheet) {
        String cell = cellString(getCell(sheet, 1, 2));
        Integer year = matchYear(cell);
        if (year != null) {
            return year;
        }
        for (int rowIdx = 0; rowIdx <= 1; rowIdx++) {
            Row row = sheet.getRow(rowIdx);
            if (row == null) {
                continue;
            }
            for (int colIdx = 0; colIdx < row.getLastCellNum(); colIdx++) {
                year = matchYear(cellString(row.getCell(colIdx)));
                if (year != null) {
                    return year;
                }
            }
        }
        return null;
    }

    private Integer matchYear(String text) {
        if (StrUtil.isBlank(text)) {
            return null;
        }
        Matcher matcher = YEAR_PATTERN.matcher(text);
        if (matcher.find()) {
            return Integer.valueOf(matcher.group(1));
        }
        return null;
    }

    private Cell getCell(Sheet sheet, int rowIdx, int colIdx) {
        Row row = sheet.getRow(rowIdx);
        return row == null ? null : row.getCell(colIdx);
    }

    /**
     * 单元格转字符串
     */
    private String cellString(Cell cell) {
        if (cell == null) {
            return null;
        }
        CellType type = cell.getCellType() == CellType.FORMULA ? cell.getCachedFormulaResultType() : cell.getCellType();
        return switch (type) {
            case STRING -> cell.getStringCellValue();
            case NUMERIC -> BigDecimal.valueOf(cell.getNumericCellValue()).stripTrailingZeros().toPlainString();
            case BOOLEAN -> String.valueOf(cell.getBooleanCellValue());
            default -> null;
        };
    }

    /**
     * 单元格转金额（空值返回 null，不写 0）
     */
    private BigDecimal cellDecimal(Cell cell) {
        if (cell == null) {
            return null;
        }
        CellType type = cell.getCellType() == CellType.FORMULA ? cell.getCachedFormulaResultType() : cell.getCellType();
        if (type == CellType.NUMERIC) {
            return BigDecimal.valueOf(cell.getNumericCellValue());
        }
        if (type == CellType.STRING) {
            String text = StrUtil.trim(cell.getStringCellValue());
            if (StrUtil.isBlank(text) || "-".equals(text)) {
                return null;
            }
            try {
                return new BigDecimal(text.replace(",", "").replace("，", "").trim());
            } catch (NumberFormatException e) {
                return null;
            }
        }
        return null;
    }

    /**
     * 原始行数据
     */
    private static class RowData {
        private int rowNo;
        private String code;
        private String name;
        private BigDecimal amount;
        private BigDecimal execAmount;
    }

}
