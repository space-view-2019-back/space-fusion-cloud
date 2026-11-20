package com.sf.biz.service.impl;

import cn.hutool.core.io.FileUtil;
import com.sf.biz.model.vo.project.ProjectImportRowVO;
import com.sf.biz.service.IProjectImportService;
import com.sf.biz.util.ProjectExcelParser;
import com.sf.core.exception.InvalidParamException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.math.BigDecimal;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;

/**
 * 项目导入服务实现
 * <p>只做 Excel 解析与默认值补全，不写库；数据返回前端填充草稿后走创建接口。</p>
 *
 * @author Wh
 * @since 2026-11-20
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ProjectImportServiceImpl implements IProjectImportService {

    private static final List<String> ACCESS_IMPORT_SUFFIX = List.of("xls", "xlsx");

    private final ProjectExcelParser projectExcelParser;

    @Override
    public List<ProjectImportRowVO> parse(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new InvalidParamException("请上传导入文件");
        }
        String suffix = FileUtil.getSuffix(file.getOriginalFilename());
        if (suffix == null || !ACCESS_IMPORT_SUFFIX.contains(suffix.toLowerCase(Locale.ROOT))) {
            throw new InvalidParamException("仅支持 xls、xlsx 格式的导入文件");
        }
        try (InputStream inputStream = file.getInputStream()) {
            List<ProjectImportRowVO> rows = projectExcelParser.parse(inputStream);
            if (rows.isEmpty()) {
                throw new InvalidParamException("未读取到有效数据，请确认模板与填写内容");
            }
            rows.forEach(this::fillDerivedFields);
            log.info("项目导入解析完成，文件：{}，有效行数：{}", file.getOriginalFilename(), rows.size());
            return rows;
        } catch (InvalidParamException e) {
            throw e;
        } catch (Exception e) {
            log.error("项目导入解析失败，文件：{}", file.getOriginalFilename(), e);
            throw new InvalidParamException("Excel 解析失败：" + e.getMessage());
        }
    }

    /**
     * 补全模板自动计算列：预留费用、项目启动时间、时长
     * <p>Excel 公式有缓存值时以缓存值为准（可人工修正）；取不到时才按规则计算。</p>
     */
    private void fillDerivedFields(ProjectImportRowVO row) {
        if (row.getReservedCost() == null
                && row.getBudgetEstimate() != null
                && row.getEstimatedTotalCost() != null) {
            row.setReservedCost(row.getBudgetEstimate().subtract(row.getEstimatedTotalCost()));
        }
        if (row.getStartTime() == null) {
            row.setStartTime(row.getDevStartDate());
        }
        if (row.getDevDurationDays() == null
                && row.getDevStartDate() != null
                && row.getDevEndDate() != null) {
            row.setDevDurationDays((int) ChronoUnit.DAYS.between(row.getDevStartDate(), row.getDevEndDate()) + 1);
        }
        // 避免 BigDecimal 出现科学计数法
        row.setBudgetEstimate(plain(row.getBudgetEstimate()));
        row.setEstimatedTotalCost(plain(row.getEstimatedTotalCost()));
        row.setReservedCost(plain(row.getReservedCost()));
    }

    private BigDecimal plain(BigDecimal value) {
        if (value == null) {
            return null;
        }
        BigDecimal stripped = value.stripTrailingZeros();
        // 负 scale 会被 Jackson 序列化成科学计数法，这里还原成普通写法
        return stripped.scale() < 0 ? stripped.setScale(0) : stripped;
    }

}
