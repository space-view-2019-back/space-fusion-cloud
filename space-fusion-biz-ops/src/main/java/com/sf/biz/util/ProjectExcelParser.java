package com.sf.biz.util;

import cn.hutool.core.util.StrUtil;
import com.sf.biz.model.dto.project.ProjectWeeklyProgressDTO;
import com.sf.biz.model.enums.ProjectCodeRule;
import com.sf.biz.model.enums.ProjectProductCategoryEnum;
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
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 项目导入模板解析器
 * <p>
 * 模板「项目导入」工作表一行一个项目，表头即字段中文名（不带 *）。
 * 解析只做格式转换，不做必填校验。
 * 固定字段集与 {@link com.sf.biz.model.dto.project.ProjectCreateDTO} 一致：
 * 项目代号、项目名称、项目类型、项目分类、用户、项目负责人、责任部门、用户初步诉求，
 * 以及在研扩展字段（合同总额、是否签署合同、交付时间、直接/人工/间接支出上限额、目标利润、
 * 已收款、到期未收款与直接/人工/间接实际支出额）。
 * </p>
 * <p>
 * <b>两个分类字段的中文名已互换</b>（V0.8）：
 * <ul>
 *     <li><b>项目类型</b>（模板列「项目类型」）：型号 / 单机产品销售 / 协外 / 预先研究 / 自主研发，
 *     对应字段 {@code projectCategory}（{@link ProjectCodeRule}），决定项目代号的生成规则；</li>
 *     <li><b>项目分类</b>（模板列「项目分类」）：整星/平台 / 单机产品/软件 / 地面设备/服务，
 *     对应字段 {@code productCategory}（{@link ProjectProductCategoryEnum}），标记项目所属产品线。</li>
 * </ul>
 * JSON 字段名沿用历史命名（{@code projectCategory} / {@code productCategory}）未做改动，
 * 仅中文名互换，解析器按「表头中文名 → 字段」的映射表取值。
 * </p>
 * <p>
 * <b>项目状态类型</b>（市场开拓 / 在研，即 {@code projectType}）不再出现在模板列中，
 * 由导入接口的 {@code type} 参数指定；旧表头「项目属性」「项目状态类型」仍可兼容识别。
 * </p>
 * <p>
 * 周进展为动态列：表头形如「本周工作进展（截至12月13日）」，日期随模板变化，
 * 通常按周分隔；解析时以「周期截止日」为唯一标识，周期起始日由相邻列推导。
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
     * 周进展列关键字
     */
    private static final String WEEKLY_KEYWORD = "进展";

    /**
     * 完整日期：yyyy-M-d / yyyy年M月d日 / yyyy/M/d
     */
    private static final Pattern FULL_DATE_PATTERN = Pattern.compile("(\\d{4})\\s*[-年/.]\\s*(\\d{1,2})\\s*[-月/.]\\s*(\\d{1,2})");

    /**
     * 中文月日：M月d日
     */
    private static final Pattern CN_MONTH_DAY_PATTERN = Pattern.compile("(\\d{1,2})\\s*月\\s*(\\d{1,2})\\s*日");

    /**
     * 数字月日：M-d / M/d / M.d
     */
    private static final Pattern NUM_MONTH_DAY_PATTERN = Pattern.compile("(\\d{1,2})\\s*[-/.]\\s*(\\d{1,2})");

    /**
     * 周期跨度（天）
     * <p>含截止日共 7 天</p>
     */
    private static final int PERIOD_SPAN_DAYS = 6;

    /**
     * 相邻周进展列的最大间隔（天）
     * <p>周与周之间按周分隔，间隔通常为 7~8 天；超出则视为独立的周</p>
     */
    private static final int MAX_ADJACENT_GAP_DAYS = 9;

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
                throw new InvalidParamException("导入模板不正确，未找到表头（需包含「项目名称」列）");
            }
            HeaderIndex header = readHeader(sheet.getRow(headerIndex));

            List<ProjectImportRowVO> rows = new ArrayList<>();
            for (int rowIndex = headerIndex + 1; rowIndex <= sheet.getLastRowNum(); rowIndex++) {
                Row row = sheet.getRow(rowIndex);
                if (row == null || isEmptyRow(row, header, evaluator)) {
                    continue;
                }
                rows.add(toImportRow(row, rowIndex + 1, header, evaluator));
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
                System.out.println("candidate: " + candidate);
                return candidate;
            }
        }
        throw new InvalidParamException("未找到「项目导入」工作表，请使用项目导入模板");
    }

    /**
     * 找表头行：包含「项目名称」列
     */
    private int findHeaderRow(Sheet sheet) {
        int lastRow = Math.min(sheet.getLastRowNum(), 10);
        for (int rowIndex = 0; rowIndex <= lastRow; rowIndex++) {
            Row row = sheet.getRow(rowIndex);
            if (row == null || row.getLastCellNum() < 0) {
                continue;
            }
            for (int column = 0; column < row.getLastCellNum(); column++) {
                if ("projectName".equals(headerToField(cellText(row.getCell(column), null)))) {
                    return rowIndex;
                }
            }
        }
        return -1;
    }

    /**
     * 读取表头 -> 固定字段列下标 + 周进展动态列
     */
    private HeaderIndex readHeader(Row headerRow) {
        HeaderIndex header = new HeaderIndex();
        if (headerRow == null || headerRow.getLastCellNum() < 0) {
            throw new InvalidParamException("导入模板表头为空，请使用项目导入模板");
        }
        for (int column = 0; column < headerRow.getLastCellNum(); column++) {
            String raw = cellText(headerRow.getCell(column), null);
            if (StrUtil.isBlank(raw)) {
                continue;
            }
            String field = headerToField(raw);
            if (StrUtil.isNotBlank(field)) {
                header.columns.putIfAbsent(field, column);
                log.info("项目导入：表头列[{}]=>字段[{}]", raw.trim(), field);
                continue;
            }
            // 固定字段未命中时尝试按周进展动态列解析
            LocalDate periodEnd = parseWeeklyPeriodEnd(raw);
            if (Objects.nonNull(periodEnd)) {
                header.weeklyColumns.add(new WeeklyColumn(column, raw.trim(), periodEnd));
            } else {
                log.info("项目导入：表头列[{}]未识别为固定字段，已忽略", raw.trim());
            }
        }
        if (!header.columns.containsKey("projectName")) {
            throw new InvalidParamException("导入模板不正确，缺少「项目名称」列");
        }
        header.sortWeeklyColumns();
        return header;
    }

    /**
     * 表头名称转字段名（忽略 *、空白、单位括号）
     * <p>
     * 两个分类字段的中文名已互换：表头「项目类型」→ {@code projectCategory}（型号/协外…），
     * 表头「项目分类」→ {@code productCategory}（整星/平台…）；「产品分类」「产品线」作为
     * 「项目分类」的历史表头一并兼容。
     * </p>
     */
    private String headerToField(String header) {
        if (StrUtil.isBlank(header)) {
            return null;
        }
        return switch (normalizeHeader(header)) {
            case "项目代号" -> "projectNumber";
            case "项目名称", "项目全称" -> "projectName";
            // 项目类型：型号/单机产品销售/协外/预先研究/自主研发，决定项目代号生成规则
            case "项目类型" -> "projectCategory";
            // 项目分类：整星/平台、单机产品/软件、地面设备/服务；「产品分类」「产品线」为历史表头
            case "项目分类", "产品分类", "产品线" -> "productCategory";
            case "用户" -> "userName";
            case "项目负责人", "项目责任人", "责任人", "负责人", "项目负责人姓名" -> "projectLeaderName";
            case "责任部门", "责任部门名称", "所属部门", "承接部门" -> "responsibleDeptName";
            case "用户初步诉求" -> "userInitialDemand";
            // 项目状态类型（市场开拓/在研）：新版模板不再含该列，由接口参数 type 指定，此处仅兼容旧表头
            case "项目属性", "项目状态类型" -> "projectType";
            case "合同总额", "合同金额" -> "contractAmount";
            case "是否签署合同" -> "signedContract";
            case "交付时间" -> "deliveryDate";
            case "直接成本支出上限额", "直接成本上限额" -> "directCostLimit";
            case "人工支出上限额", "人工成本支出上限额" -> "laborCostLimit";
            case "间接分摊支出上限额", "间接分摊上限额" -> "indirectAllocationLimit";
            case "目标利润" -> "targetProfit";
            // 实际发生额与回款额（在研字段，非必填）
            case "已收款", "已收款金额" -> "receivedAmount";
            case "到期未收款", "到期未收款金额" -> "dueUnreceivedAmount";
            case "直接成本支出" -> "directCostAmount";
            case "人工支出" -> "laborCostAmount";
            case "间接分摊支出" -> "indirectAllocationAmount";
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
                .replace("　", "")
                .replace("\n", "")
                .replace("\r", "");
        text = text.replaceAll("\\([^)]*\\)$", "");
        return text.trim();
    }

    /**
     * 解析周进展表头的周期截止日
     * <p>表头须含「进展」，且括号内含日期，如「本周工作进展（截至12月13日）」、
     * 「本周工作进展(2026-12-13)」。括号内无年份时按当前年份补齐；
     * 若补齐后的日期明显晚于当前日期（超过 7 天），按上一年处理。</p>
     *
     * @param header 表头原文
     * @return 周期截止日，非周进展列返回 null
     */
    private LocalDate parseWeeklyPeriodEnd(String header) {
        String text = header.replace("*", "")
                .replace("＊", "")
                .replace("（", "(")
                .replace("）", ")")
                .replace(" ", "")
                .replace("　", "");
        if (!text.contains(WEEKLY_KEYWORD)) {
            return null;
        }
        int left = text.indexOf('(');
        int right = text.lastIndexOf(')');
        String inner = left >= 0 && right > left ? text.substring(left + 1, right) : text;

        LocalDate date = toLocalDate(inner);
        if (Objects.isNull(date)) {
            log.warn("项目导入：周进展表头[{}]未识别出日期，已忽略该列", header);
            return null;
        }
        return date;
    }

    /**
     * 文本转日期：兼容完整日期与「月日」
     */
    private LocalDate toLocalDate(String text) {
        if (StrUtil.isBlank(text)) {
            return null;
        }
        Matcher full = FULL_DATE_PATTERN.matcher(text);
        if (full.find()) {
            return buildDate(Integer.parseInt(full.group(1)), Integer.parseInt(full.group(2)),
                    Integer.parseInt(full.group(3)));
        }
        Matcher cn = CN_MONTH_DAY_PATTERN.matcher(text);
        if (cn.find()) {
            return buildDate(Integer.parseInt(cn.group(1)), Integer.parseInt(cn.group(2)));
        }
        Matcher num = NUM_MONTH_DAY_PATTERN.matcher(text);
        if (num.find()) {
            return buildDate(Integer.parseInt(num.group(1)), Integer.parseInt(num.group(2)));
        }
        return null;
    }

    /**
     * 构建完整日期（年 + 月 + 日）
     */
    private LocalDate buildDate(int year, int month, int day) {
        try {
            return LocalDate.of(year, month, day);
        } catch (Exception e) {
            log.warn("项目导入：非法日期[{}-{}-{}]，已忽略", year, month, day);
            return null;
        }
    }

    /**
     * 构建月日（年份缺省）
     * <p>缺省年份取当前年份；若结果明显晚于当前日期（超过 7 天），按上一年处理——
     * 导入的通常是已结束周期。</p>
     */
    private LocalDate buildDate(int month, int day) {
        LocalDate now = LocalDate.now();
        LocalDate date = buildDate(now.getYear(), month, day);
        if (Objects.isNull(date)) {
            return null;
        }
        if (ChronoUnit.DAYS.between(now, date) > 7) {
            LocalDate previousYear = buildDate(now.getYear() - 1, month, day);
            if (Objects.nonNull(previousYear)) {
                return previousYear;
            }
        }
        return date;
    }

    /**
     * 一行数据 -> 导入行VO
     */
    private ProjectImportRowVO toImportRow(Row row, int rowNum, HeaderIndex header, FormulaEvaluator evaluator) {
        ProjectImportRowVO vo = new ProjectImportRowVO();
        vo.setRowNum(rowNum);
        vo.setProjectNumber(text(row, header, "projectNumber", evaluator));
        vo.setProjectName(text(row, header, "projectName", evaluator));
        vo.setProjectCategory(parseProjectCategory(text(row, header, "projectCategory", evaluator)));
        vo.setProductCategory(parseProductCategory(text(row, header, "productCategory", evaluator)));
        vo.setUserName(text(row, header, "userName", evaluator));
        vo.setProjectLeaderName(text(row, header, "projectLeaderName", evaluator));
        vo.setResponsibleDeptName(text(row, header, "responsibleDeptName", evaluator));
        vo.setUserInitialDemand(text(row, header, "userInitialDemand", evaluator));
        vo.setProjectType(parseProjectType(text(row, header, "projectType", evaluator)));
        vo.setContractAmount(parseDecimal(row, header, "contractAmount", evaluator));
        vo.setSignedContract(parseBoolean(row, header, "signedContract", evaluator));
        vo.setDeliveryDate(parseDate(row, header, "deliveryDate", evaluator));
        vo.setDirectCostLimit(parseDecimal(row, header, "directCostLimit", evaluator));
        vo.setLaborCostLimit(parseDecimal(row, header, "laborCostLimit", evaluator));
        vo.setIndirectAllocationLimit(parseDecimal(row, header, "indirectAllocationLimit", evaluator));
        vo.setTargetProfit(parseDecimal(row, header, "targetProfit", evaluator));
        vo.setReceivedAmount(parseDecimal(row, header, "receivedAmount", evaluator));
        vo.setDueUnreceivedAmount(parseDecimal(row, header, "dueUnreceivedAmount", evaluator));
        vo.setDirectCostAmount(parseDecimal(row, header, "directCostAmount", evaluator));
        vo.setLaborCostAmount(parseDecimal(row, header, "laborCostAmount", evaluator));
        vo.setIndirectAllocationAmount(parseDecimal(row, header, "indirectAllocationAmount", evaluator));
        vo.setWeeklyProgress(parseWeeklyProgress(row, header, evaluator));
        return vo;
    }

    /**
     * 一行的周进展列表（按周期先后排序；无内容的周不返回）
     */
    private List<ProjectWeeklyProgressDTO> parseWeeklyProgress(Row row, HeaderIndex header,
                                                               FormulaEvaluator evaluator) {
        List<ProjectWeeklyProgressDTO> result = new ArrayList<>();
        for (WeeklyColumn column : header.weeklyColumns) {
            String content = StrUtil.trimToNull(cellText(row.getCell(column.columnIndex), evaluator));
            if (StrUtil.isBlank(content)) {
                continue;
            }
            ProjectWeeklyProgressDTO item = new ProjectWeeklyProgressDTO();
            item.setPeriodStartDate(column.periodStartDate);
            item.setPeriodEndDate(column.periodEndDate);
            item.setContent(content);
            item.setHeaderText(column.headerText);
            result.add(item);
        }
        return result;
    }

    /**
     * 空行判断：所有映射列均为空即视为空行
     */
    private boolean isEmptyRow(Row row, HeaderIndex header, FormulaEvaluator evaluator) {
        for (Integer column : header.columns.values()) {
            if (StrUtil.isNotBlank(cellText(row.getCell(column), evaluator))) {
                return false;
            }
        }
        for (WeeklyColumn column : header.weeklyColumns) {
            if (StrUtil.isNotBlank(cellText(row.getCell(column.columnIndex), evaluator))) {
                return false;
            }
        }
        return true;
    }

    private Cell getCell(Row row, HeaderIndex header, String field) {
        Integer column = header.columns.get(field);
        return column == null ? null : row.getCell(column);
    }

    private String text(Row row, HeaderIndex header, String field, FormulaEvaluator evaluator) {
        return StrUtil.trimToNull(cellText(getCell(row, header, field), evaluator));
    }

    /**
     * 解析金额（万元）：容忍千分位与「元/万元」单位后缀，非法值置空并告警
     */
    private BigDecimal parseDecimal(Row row, HeaderIndex header, String field, FormulaEvaluator evaluator) {
        String value = text(row, header, field, evaluator);
        if (value == null) {
            return null;
        }
        String number = value.replace(",", "")
                .replace("，", "")
                .replace(" ", "")
                .replace("　", "")
                .replace("￥", "")
                .replace("¥", "")
                .replace("人民币", "")
                .replace("万元", "")
                .replace("元", "")
                .replace("%", "")
                .trim();
        try {
            return new BigDecimal(number);
        } catch (NumberFormatException e) {
            log.warn("项目导入：无法识别的金额[{}]，已置空", value);
            return null;
        }
    }

    /**
     * 解析是否签署合同：兼容「是/否、true/false、1/0、已签署/未签署」
     */
    private Boolean parseBoolean(Row row, HeaderIndex header, String field, FormulaEvaluator evaluator) {
        String value = text(row, header, field, evaluator);
        if (value == null) {
            return null;
        }
        return switch (value.toLowerCase()) {
            case "是", "true", "1", "y", "yes", "已签署", "签署" -> Boolean.TRUE;
            case "否", "false", "0", "n", "no", "未签署", "不签署" -> Boolean.FALSE;
            default -> {
                log.warn("项目导入：无法识别的布尔值[{}]，已置空", value);
                yield null;
            }
        };
    }

    /**
     * 解析日期：兼容 yyyy-MM-dd、yyyy/M/d、yyyy.M.d、yyyy年M月d日，非法值置空并告警
     */
    private LocalDate parseDate(Row row, HeaderIndex header, String field, FormulaEvaluator evaluator) {
        String value = text(row, header, field, evaluator);
        if (value == null) {
            return null;
        }
        String date = value.replace("年", "-")
                .replace("月", "-")
                .replace("日", "")
                .replace("/", "-")
                .replace(".", "-")
                .trim();
        // 带时分秒时只取日期部分（兼容 "yyyy-MM-dd HH:mm:ss" 与 "yyyy-MM-ddTHH:mm:ss"）
        int spaceIndex = date.indexOf(' ');
        int timeIndex = date.indexOf('T');
        int cutIndex = spaceIndex < 0 ? timeIndex : (timeIndex < 0 ? spaceIndex : Math.min(spaceIndex, timeIndex));
        if (cutIndex > 0) {
            date = date.substring(0, cutIndex);
        }
        String[] parts = date.split("-");
        if (parts.length != 3) {
            log.warn("项目导入：无法识别的日期[{}]，已置空", value);
            return null;
        }
        try {
            return LocalDate.of(Integer.parseInt(parts[0].trim()),
                    Integer.parseInt(parts[1].trim()),
                    Integer.parseInt(parts[2].trim()));
        } catch (Exception e) {
            log.warn("项目导入：无法识别的日期[{}]，已置空", value);
            return null;
        }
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
     * 解析「项目类型」列：支持标识（1~5）、中文名或编号前缀
     * <p>
     * 取值为 型号 / 单机产品销售 / 协外 / 预先研究 / 自主研发，决定项目代号的生成规则。
     * </p>
     */
    private ProjectCodeRule parseProjectCategory(String text) {
        if (StrUtil.isBlank(text)) {
            return null;
        }
        String value = StrUtil.trim(text);
        ProjectCodeRule rule = ProjectCodeRule.fromValue(value);
        if (rule != null) {
            return rule;
        }
        // 填成了「项目分类」的取值：给出明确指引
        if (isProductCategoryLabel(value)) {
            throw new InvalidParamException("模板第「项目类型」列的取值[" + value + "]有误，"
                    + "「整星/平台」「单机产品/软件」「地面设备/服务」应填在「项目分类」列；"
                    + "「项目类型」列请填 型号 / 单机产品销售 / 协外 / 预先研究 / 自主研发");
        }
        // 旧模板的「项目类型」列（市场开拓/在研）：新版模板已由接口参数 type 指定
        if (ProjectTypeEnum.fromLabel(value) != null) {
            throw new InvalidParamException("模板「项目类型」列的取值[" + value + "]有误，"
                    + "「市场开拓」「在研」由导入接口的 type 参数指定（1-市场开拓，2-在研），"
                    + "不再作为模板列填写；「项目类型」列请填 型号 / 单机产品销售 / 协外 / 预先研究 / 自主研发");
        }
        log.warn("项目导入：无法识别的项目类型[{}]，已置空", value);
        return null;
    }

    /**
     * 解析「项目分类」列：支持标识（1~3）、中文名或别名
     * <p>
     * 取值为 整星/平台 / 单机产品/软件 / 地面设备/服务，标记项目所属产品线。
     * </p>
     */
    private ProjectProductCategoryEnum parseProductCategory(String text) {
        if (StrUtil.isBlank(text)) {
            return null;
        }
        String value = StrUtil.trim(text);
        ProjectProductCategoryEnum category = ProjectProductCategoryEnum.fromValue(value);
        if (category != null) {
            return category;
        }
        // 填成了「项目类型」的取值：给出明确指引
        if (isCodeRuleLabel(value)) {
            throw new InvalidParamException("模板「项目分类」列的取值[" + value + "]有误，"
                    + "「型号」「单机产品销售」「协外」「预先研究」「自主研发」应填在「项目类型」列；"
                    + "「项目分类」列请填 整星/平台 / 单机产品/软件 / 地面设备/服务");
        }
        log.warn("项目导入：无法识别的项目分类[{}]，已置空", value);
        return null;
    }

    /**
     * 解析项目状态类型（市场开拓/在研）：支持标识（1/2）、标准名称与别名
     * <p>「在研」与「市场开拓」是同一枚举（项目状态类型）的两个取值，识别规则集中在
     * {@link ProjectTypeEnum#fromLabel(String)}。新版模板不含该列，仅兼容旧表头。</p>
     */
    private ProjectTypeEnum parseProjectType(String text) {
        if (StrUtil.isBlank(text)) {
            return null;
        }
        String value = StrUtil.trim(text);
        ProjectTypeEnum type = ProjectTypeEnum.fromLabel(value);
        if (type == null) {
            log.warn("项目导入：无法识别的项目状态类型[{}]，已置空", value);
        }
        return type;
    }

    /**
     * 是否为「项目分类」的中文名或别名
     */
    private boolean isProductCategoryLabel(String text) {
        for (ProjectProductCategoryEnum category : ProjectProductCategoryEnum.values()) {
            if (category.getLabel().equals(text)) {
                return true;
            }
            for (String alias : category.getAliases()) {
                if (alias.equals(text)) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * 是否为「项目类型」的中文名
     */
    private boolean isCodeRuleLabel(String text) {
        for (ProjectCodeRule rule : ProjectCodeRule.values()) {
            if (rule.getLabel().equals(text)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 表头索引：固定字段列 + 周进展动态列
     */
    private static final class HeaderIndex {

        /**
         * 固定字段名 -> 列下标
         */
        private final Map<String, Integer> columns = new HashMap<>();

        /**
         * 周进展动态列
         */
        private final List<WeeklyColumn> weeklyColumns = new ArrayList<>();

        /**
         * 周进展列排序并推导周期起始日与序号
         */
        private void sortWeeklyColumns() {
            weeklyColumns.sort(Comparator.comparing((WeeklyColumn item) -> item.periodEndDate)
                    .thenComparingInt(item -> item.columnIndex));
            LocalDate previousEnd = null;
            for (WeeklyColumn column : weeklyColumns) {
                if (Objects.nonNull(previousEnd)) {
                    long gap = ChronoUnit.DAYS.between(previousEnd, column.periodEndDate);
                    if (gap > 0 && gap <= MAX_ADJACENT_GAP_DAYS) {
                        // 相邻周列：本期起始日为上期截止日的次日
                        column.periodStartDate = previousEnd.plusDays(1);
                    } else {
                        column.periodStartDate = column.periodEndDate.minusDays(PERIOD_SPAN_DAYS);
                    }
                } else {
                    column.periodStartDate = column.periodEndDate.minusDays(PERIOD_SPAN_DAYS);
                }
                previousEnd = column.periodEndDate;
            }
        }
    }

    /**
     * 周进展动态列
     */
    private static final class WeeklyColumn {

        /**
         * 列下标
         */
        private final int columnIndex;

        /**
         * 表头原文
         */
        private final String headerText;

        /**
         * 周期截止日
         */
        private final LocalDate periodEndDate;

        /**
         * 周期起始日（由相邻列推导）
         */
        private LocalDate periodStartDate;

        WeeklyColumn(int columnIndex, String headerText, LocalDate periodEndDate) {
            this.columnIndex = columnIndex;
            this.headerText = headerText;
            this.periodEndDate = periodEndDate;
        }
    }

}
