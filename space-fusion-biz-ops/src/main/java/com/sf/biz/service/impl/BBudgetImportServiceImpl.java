package com.sf.biz.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.digest.DigestUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sf.biz.dao.mapper.BBudgetImportBatchMapper;
import com.sf.biz.model.bo.DiffJsonData;
import com.sf.biz.model.bo.budget.BudgetExcelBlock;
import com.sf.biz.model.bo.budget.BudgetExcelNode;
import com.sf.biz.model.bo.budget.BudgetExcelParseResult;
import com.sf.biz.model.dto.budget.BudgetImportBatchQueryDTO;
import com.sf.biz.model.entity.BBudgetConfig;
import com.sf.biz.model.entity.BBudgetImportBatch;
import com.sf.biz.model.entity.BBudgetScheme;
import com.sf.biz.model.entity.BBudgetTemplate;
import com.sf.biz.model.entity.BBudgetSchemeItem;
import com.sf.biz.model.entity.BDataVersion;
import com.sf.biz.model.entity.BProjects;
import com.sf.biz.model.enums.BudgetImportModeEnum;
import com.sf.biz.model.enums.BudgetImportStatusEnum;
import com.sf.biz.model.enums.BudgetItemSourceEnum;
import com.sf.biz.model.enums.DataVersionEnum;
import com.sf.biz.model.enums.ProjectTypeEnum;
import com.sf.biz.model.vo.budget.BudgetImportBatchVO;
import com.sf.biz.model.vo.budget.BudgetImportPreviewVO;
import com.sf.biz.model.vo.budget.BudgetImportResultVO;
import com.sf.biz.model.vo.budget.BudgetImportRowVO;
import com.sf.biz.service.IBBudgetConfigService;
import com.sf.biz.service.IBBudgetDetailDictService;
import com.sf.biz.service.IBBudgetImportService;
import com.sf.biz.service.IBBudgetSchemeItemService;
import com.sf.biz.service.IBBudgetSchemeService;
import com.sf.biz.service.IBBudgetTemplateService;
import com.sf.biz.service.IBDataVersionService;
import com.sf.biz.service.IBProjectsService;
import com.sf.biz.util.BudgetAmountUtil;
import com.sf.biz.util.BudgetExcelParser;
import com.sf.biz.util.BudgetNameUtil;
import com.sf.biz.util.BudgetSchemeJsonBuilder;
import com.sf.biz.util.ServiceUtil;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.user.LoginUserInfo;
import com.sf.core.model.enums.DeleteFlagEnum;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * <p>
 * 项目预算导入 服务实现类
 * </p>
 * <p>
 * 导入口径：
 * <ol>
 *     <li>只处理「预研项目（开拓）」「型号项目（立项）」两块，部门费/归口费用整块跳过；</li>
 *     <li>只导本年，上年列忽略（上年数据由 year-1 的分析结果生成）；</li>
 *     <li>项目按 projectNumber / projectName 归一化匹配，未匹配的项目整块跳过并在结果里提示“需先新建项目”；</li>
 *     <li>科目按模板一级科目匹配（编码 → 名称 → 别名 → 包含），模板里没有的科目丢弃；</li>
 *     <li>二级明细不入模板：命中 allow_detail=1 的科目时作为动态明细写入 b_budget_scheme_item。</li>
 * </ol>
 * </p>
 *
 * @author Wh
 * @since 2026-11-18
 */
@Slf4j
@Service
public class BBudgetImportServiceImpl extends ServiceImpl<BBudgetImportBatchMapper, BBudgetImportBatch>
        implements IBBudgetImportService {

    private static final int DEFAULT_DATA_SCOPE = 1;

    private static final int AMOUNT_SCALE = 2;

    private static final BigDecimal SUM_TOLERANCE = new BigDecimal("0.01");

    /**
     * 项目名模糊匹配的最短长度：短于此长度只做精确匹配，避免「2」「A1」这类值误吞整个表
     */
    private static final int MIN_FUZZY_NAME_LENGTH = 4;

    /**
     * 项目名模糊匹配允许的最大长度比：13 个字符的名字里命中 4 个字符的名字不算同一个项目
     */
    private static final double MAX_FUZZY_NAME_RATIO = 1.5;

    @Autowired
    private BudgetExcelParser budgetExcelParser;

    @Autowired
    private IBBudgetTemplateService budgetTemplateService;

    @Autowired
    private IBBudgetConfigService budgetConfigService;

    @Autowired
    private IBBudgetSchemeService budgetSchemeService;

    @Autowired
    private IBBudgetSchemeItemService budgetSchemeItemService;

    @Autowired
    private IBBudgetDetailDictService budgetDetailDictService;

    @Autowired
    private IBProjectsService projectsService;

    @Autowired
    private IBDataVersionService dataVersionService;

    @Override
    public BudgetImportPreviewVO preview(MultipartFile file, Integer budgetYear, Integer importMode) {
        byte[] bytes = readBytes(file);
        ImportContext context = buildContext(bytes, file.getOriginalFilename(), budgetYear, importMode);
        BudgetImportPreviewVO preview = new BudgetImportPreviewVO();
        preview.setBudgetYear(context.budgetYear);
        preview.setDeptName(context.parseResult.getDeptName());
        preview.setFileName(context.fileName);
        preview.setFileMd5(context.fileMd5);
        preview.setTotalRows(context.totalRows());
        preview.setMatchedRows(context.rows.size());
        preview.setSkippedRows(context.skippedRows);
        preview.setProjectCount((int) context.rows.stream()
                .map(BudgetImportRowVO::getProjectId).filter(Objects::nonNull).distinct().count());
        preview.setTotalAmount(context.totalAmount);
        preview.setTotalExecAmount(context.totalExecAmount);
        preview.setUnmatchedProjects(context.unmatchedProjects);
        preview.setUnmatchedSubjects(context.unmatchedSubjects);
        preview.setWarnings(context.warnings);
        preview.setErrors(context.errors);
        preview.setRows(context.rows);
        preview.setCanImport(CollectionUtil.isNotEmpty(context.rows));

        // 重复文件提示
        long sameFile = this.lambdaQuery()
                .eq(BBudgetImportBatch::getBudgetYear, context.budgetYear)
                .eq(BBudgetImportBatch::getFileMd5, context.fileMd5)
                .count();
        preview.setDuplicateFile(sameFile > 0);
        if (sameFile > 0) {
            preview.setDuplicateMessage(String.format("该文件在 %s 年度已导入过 %s 次，继续导入会生成新版本", context.budgetYear, sameFile));
        }

        // 差异统计
        DiffStat diffStat = calcDiff(context);
        preview.setNewRows(diffStat.newRows);
        preview.setUpdateRows(diffStat.updateRows);
        preview.setDeleteRows(diffStat.deleteRows);

        if (!preview.getCanImport()) {
            preview.setMessage(buildMessage(context, BudgetImportStatusEnum.FAILED));
        } else if (CollectionUtil.isNotEmpty(context.unmatchedProjects) || CollectionUtil.isNotEmpty(context.unmatchedSubjects)) {
            preview.setMessage(buildMessage(context, BudgetImportStatusEnum.PARTIAL));
        } else {
            preview.setMessage(buildMessage(context, BudgetImportStatusEnum.SUCCESS));
        }
        return preview;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BudgetImportResultVO imports(MultipartFile file, Integer budgetYear, Integer importMode) {
        byte[] bytes = readBytes(file);
        ImportContext context = buildContext(bytes, file.getOriginalFilename(), budgetYear, importMode);
        if (CollectionUtil.isEmpty(context.rows)) {
            throw new InvalidParamException(buildMessage(context, BudgetImportStatusEnum.FAILED));
        }

        LoginUserInfo loginInfo = SpaceFusionStpUtil.getLoginInfo();
        Long userId = loginInfo.getUserId();
        Long batchId = IdUtil.getSnowflakeNextId();
        int versionNo = this.lambdaQuery()
                .eq(BBudgetImportBatch::getBudgetYear, context.budgetYear)
                .count().intValue() + 1;

        // 差异必须在写入前统计
        DiffStat diffStat = calcDiff(context);
        List<BDataVersion> versions = new ArrayList<>();
        int importedRows = 0;
        int importedProjects = 0;
        Map<String, List<String>> detailsByConfig = new LinkedHashMap<>();

        for (ProjectImportGroup group : context.projects.values()) {
            if (CollectionUtil.isEmpty(group.rows)) {
                continue;
            }
            List<BBudgetConfig> configs = context.configs(group.templateId);
            if (CollectionUtil.isEmpty(configs)) {
                context.warnings.add(String.format("项目 %s 的预算模板没有配置科目，已跳过", group.projectName));
                continue;
            }
            BBudgetScheme scheme = budgetSchemeService.lambdaQuery()
                    .eq(BBudgetScheme::getProjectId, group.projectId)
                    .eq(BBudgetScheme::getBudgetYear, context.budgetYear)
                    .eq(BBudgetScheme::getDataScope, DEFAULT_DATA_SCOPE)
                    .eq(BBudgetScheme::getDelFlag, DeleteFlagEnum.NORMAL)
                    .last("limit 1")
                    .one();
            BBudgetScheme oldScheme = scheme == null ? null : BeanUtil.copyProperties(scheme, BBudgetScheme.class);
            boolean isNew = scheme == null;
            if (isNew) {
                scheme = new BBudgetScheme();
                scheme.setId(IdUtil.getSnowflakeNextId());
                scheme.setProjectId(group.projectId);
                scheme.setBudgetYear(context.budgetYear);
                scheme.setDataScope(DEFAULT_DATA_SCOPE);
                scheme.pushCreatedInfo(userId);
            } else {
                scheme.pushUpdatedInfo(userId);
            }
            scheme.setBudgetTemplateId(group.templateId);
            scheme.setSchemeName(buildSchemeName(group, context.budgetYear));
            scheme.resetRequestId();
            scheme.resetVersion();

            // 覆盖策略：模板发生变更时必须整单覆盖，否则旧模板的科目行会残留
            boolean templateChanged = !isNew && !Objects.equals(oldScheme.getBudgetTemplateId(), group.templateId);
            if (templateChanged) {
                context.warnings.add(String.format("项目 %s 的预算模板由 %s 变更为 %s，已整单覆盖",
                        group.projectName, oldScheme.getBudgetTemplateId(), group.templateId));
            }
            if (templateChanged || !BudgetImportModeEnum.MERGE.equals(context.importMode)) {
                budgetSchemeItemService.remove(Wrappers.<BBudgetSchemeItem>lambdaQuery()
                        .eq(BBudgetSchemeItem::getSchemeId, scheme.getId()));
            } else {
                Set<Long> configIds = group.rows.stream()
                        .map(BudgetImportRowVO::getConfigId)
                        .filter(Objects::nonNull)
                        .collect(Collectors.toSet());
                if (CollectionUtil.isNotEmpty(configIds)) {
                    budgetSchemeItemService.remove(Wrappers.<BBudgetSchemeItem>lambdaQuery()
                            .eq(BBudgetSchemeItem::getSchemeId, scheme.getId())
                            .in(BBudgetSchemeItem::getConfigId, configIds));
                }
            }
            // 防御：清掉不属于当前模板的残留明细（如模板科目被删过）
            Set<Long> templateConfigIds = configs.stream()
                    .map(BBudgetConfig::getId)
                    .collect(Collectors.toSet());
            if (CollectionUtil.isNotEmpty(templateConfigIds)) {
                budgetSchemeItemService.remove(Wrappers.<BBudgetSchemeItem>lambdaQuery()
                        .eq(BBudgetSchemeItem::getSchemeId, scheme.getId())
                        .notIn(BBudgetSchemeItem::getConfigId, templateConfigIds));
            }

            List<BBudgetSchemeItem> items = new ArrayList<>();
            int sort = 1;
            for (BudgetImportRowVO row : group.rows) {
                BBudgetSchemeItem item = new BBudgetSchemeItem();
                item.setSchemeId(scheme.getId());
                item.setProjectId(group.projectId);
                item.setBudgetYear(context.budgetYear);
                item.setBudgetTemplateId(group.templateId);
                item.setConfigId(row.getConfigId());
                String configPath = row.getDetailName() == null ? row.getConfigName() : row.getConfigName() + "/" + row.getDetailName();
                item.setConfigPath(configPath);
                item.setDetailName(row.getDetailName());
                item.setLevel(row.getDetailName() == null ? 1 : 2);
                item.setAmount(row.getAmount());
                item.setExecAmount(row.getExecAmount());
                item.setSource(BudgetItemSourceEnum.IMPORT);
                item.setImportBatchId(batchId);
                item.setSort(sort++);
                item.pushCreatedInfo(userId);
                items.add(item);

                if (StrUtil.isNotBlank(row.getDetailName())) {
                    detailsByConfig.computeIfAbsent(group.templateId + "|" + row.getConfigId(), key -> new ArrayList<>())
                            .add(row.getDetailName());
                }
            }
            if (CollectionUtil.isNotEmpty(items)) {
                budgetSchemeItemService.saveBatch(items);
            }
            importedRows += items.size();
            importedProjects++;

            // 合并模式下要把未覆盖的旧明细一起带出来渲染
            List<BBudgetSchemeItem> allItems = budgetSchemeItemService.listBySchemeId(scheme.getId());
            scheme.setSchemeJson(BudgetSchemeJsonBuilder.build(configs, allItems));
            if (isNew) {
                DiffJsonData diffJsonData = ServiceUtil.getDiffObjData(null, scheme);
                scheme.getDiffJsonData().put(scheme.getId(), diffJsonData);
                budgetSchemeService.save(scheme);
                versions.add(BDataVersion.createVersionEty(scheme.getVersionId(), scheme.getRequestId(),
                        DataVersionEnum.BUDGET_SCHEME, scheme.getId(), scheme, loginInfo));
            } else {
                DiffJsonData diffJsonData = ServiceUtil.getDiffObjData(oldScheme, scheme);
                scheme.getDiffJsonData().put(scheme.getId(), diffJsonData);
                budgetSchemeService.updateById(scheme);
                versions.add(BDataVersion.updateVersionEty(scheme.getVersionId(), scheme.getRequestId(),
                        DataVersionEnum.BUDGET_SCHEME, scheme.getId(), scheme, diffJsonData, loginInfo));
            }
        }

        if (CollectionUtil.isNotEmpty(versions)) {
            dataVersionService.saveBatch(versions);
        }
        // 常用明细字典：一次导入积累一次
        detailsByConfig.forEach((key, details) -> {
            String[] parts = key.split("\\|");
            budgetDetailDictService.accumulate(Long.valueOf(parts[0]),
                    Long.valueOf(parts[1]), details, userId);
        });

        BudgetImportStatusEnum status = CollectionUtil.isEmpty(context.unmatchedProjects)
                && CollectionUtil.isEmpty(context.unmatchedSubjects)
                && CollectionUtil.isEmpty(context.errors)
                ? BudgetImportStatusEnum.SUCCESS : BudgetImportStatusEnum.PARTIAL;
        if (importedRows == 0) {
            status = BudgetImportStatusEnum.FAILED;
        }

        BBudgetImportBatch batch = new BBudgetImportBatch();
        batch.setId(batchId);
        batch.setBudgetYear(context.budgetYear);
        batch.setVersionNo(versionNo);
        batch.setDeptName(context.parseResult.getDeptName());
        batch.setFileName(context.fileName);
        batch.setFileMd5(context.fileMd5);
        batch.setImportMode(context.importMode);
        batch.setStatus(status);
        batch.setTotalRows(context.totalRows());
        batch.setMatchedRows(importedRows);
        batch.setSkippedRows(context.skippedRows);
        batch.setProjectCount(importedProjects);
        batch.setBudgetTemplateId(context.projects.values().stream()
                .map(item -> item.templateId).filter(Objects::nonNull).findFirst().orElse(null));
        batch.setDiffJson(JacksonUtil.toJsonString(diffStat.toMap()));
        batch.setErrorJson(JacksonUtil.toJsonString(context.errorMap()));
        batch.pushCreatedInfo(userId);
        this.save(batch);

        return BudgetImportResultVO.builder()
                .batchId(batchId)
                .versionNo(versionNo)
                .status(status.getCode())
                .statusName(status.getLabel())
                .message(buildMessage(context, status))
                .importedProjects(importedProjects)
                .importedRows(importedRows)
                .skippedRows(context.skippedRows)
                .unmatchedProjects(context.unmatchedProjects)
                .warnings(context.warnings)
                .build();
    }

    @Override
    public Page<BudgetImportBatchVO> batches(BudgetImportBatchQueryDTO dto) {
        Page<BBudgetImportBatch> page = this.lambdaQuery()
                .eq(dto.getBudgetYear() != null, BBudgetImportBatch::getBudgetYear, dto.getBudgetYear())
                .orderByDesc(BBudgetImportBatch::getCreatedAt)
                .page(dto);
        Page<BudgetImportBatchVO> result = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        result.setRecords(page.getRecords().stream().map(BudgetImportBatchVO::transVO).toList());
        return result;
    }

    /**
     * 读取文件字节
     */
    private byte[] readBytes(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new InvalidParamException("请上传预算完成分析表");
        }
        try {
            return file.getBytes();
        } catch (IOException e) {
            throw new InvalidParamException("读取上传文件失败：" + e.getMessage());
        }
    }

    /**
     * 解析 + 匹配，生成导入上下文
     */
    private ImportContext buildContext(byte[] bytes, String fileName, Integer budgetYear, Integer importMode) {
        ImportContext context = new ImportContext();
        context.fileName = fileName;
        context.fileMd5 = DigestUtil.md5Hex(bytes);
        context.importMode = importMode == null ? BudgetImportModeEnum.WHOLE : BudgetImportModeEnum.fromValue(importMode);
        context.parseResult = budgetExcelParser.parse(new ByteArrayInputStream(bytes));

        Integer fileYear = context.parseResult.getBudgetYear();
        if (budgetYear != null && fileYear != null && !budgetYear.equals(fileYear)) {
            throw new InvalidParamException(String.format("表内年度为 %s 年，与选择的 %s 年不一致", fileYear, budgetYear));
        }
        Integer targetYear = budgetYear == null ? fileYear : budgetYear;
        if (targetYear == null) {
            throw new InvalidParamException("未识别到年度，请确认 C2 单元格为年度（如 2026）");
        }
        int currentYear = LocalDate.now().getYear();
        if (targetYear != currentYear) {
            throw new InvalidParamException(String.format("只允许导入本年度（%s 年）数据，当前表内年度为 %s 年", currentYear, targetYear));
        }
        context.budgetYear = targetYear;
        context.warnings.addAll(context.parseResult.getWarnings());

        loadTemplates(context);
        loadProjects(context);

        if (context.templateIdByType.isEmpty()) {
            context.errors.add("未找到任何适用的预算模板，请先执行模板初始化脚本");
            return context;
        }
        for (BudgetExcelBlock block : context.parseResult.getBlocks()) {
            BudgetExcelBlockContext blockContext = new BudgetExcelBlockContext();
            blockContext.block = block;
            traverseProjectNode(block.getRoot(), blockContext, context);
        }
        return context;
    }

    /**
     * 加载模板：优先取项目类型专属模板，取不到则退回通用模板（project_type 为空）
     * <p>即：既可以按「开拓/立项」各配一套，也可以只维护一套通用模板。</p>
     */
    private void loadTemplates(ImportContext context) {
        BBudgetTemplate commonTemplate = budgetTemplateService.lambdaQuery()
                .isNull(BBudgetTemplate::getProjectType)
                .orderByAsc(BBudgetTemplate::getSort)
                .last("limit 1")
                .one();
        for (ProjectTypeEnum type : ProjectTypeEnum.values()) {
            BBudgetTemplate template = budgetTemplateService.lambdaQuery()
                    .eq(BBudgetTemplate::getProjectType, type.getCode())
                    .orderByAsc(BBudgetTemplate::getSort)
                    .last("limit 1")
                    .one();
            if (template == null) {
                template = commonTemplate;
            }
            if (template != null) {
                context.templateIdByType.put(type, template.getId());
            }
        }
    }

    /**
     * 加载项目，建立归一化索引
     */
    private void loadProjects(ImportContext context) {
        List<BProjects> projects = projectsService.lambdaQuery()
                .eq(BProjects::getDelFlag, DeleteFlagEnum.NORMAL)
                .list();
        for (BProjects project : projects) {
            context.allProjects.add(project);
            String number = BudgetNameUtil.normalizeWithoutYear(project.getProjectNumber());
            String name = BudgetNameUtil.normalizeWithoutYear(project.getProjectName());
            if (StrUtil.isNotBlank(number)) {
                context.projectByNumber.putIfAbsent(number, project);
            }
            if (StrUtil.isNotBlank(name)) {
                context.projectByName.putIfAbsent(name, project);
            }
        }
    }

    /**
     * 递归找项目节点：
     * <p>块根（预研项目/型号项目）和年度节点（2026年预研项目）是汇总层，继续下钻；
     * 其余有子节点的即为项目行。这样即使模板科目配错，也不会把未匹配项目“漏报”。</p>
     */
    private void traverseProjectNode(BudgetExcelNode node, BudgetExcelBlockContext blockContext, ImportContext context) {
        if (CollectionUtil.isEmpty(node.getChildren())) {
            return;
        }
        if (BudgetNameUtil.isAggregatorName(node.getName())) {
            node.getChildren().forEach(child -> traverseProjectNode(child, blockContext, context));
            return;
        }
        processProject(node, blockContext, context);
    }

    /**
     * 处理一个项目：匹配项目 → 匹配科目 → 生成导入行
     */
    private void processProject(BudgetExcelNode projectNode, BudgetExcelBlockContext blockContext, ImportContext context) {
        String excelProjectName = StrUtil.trim(projectNode.getName());
        ProjectMatch projectMatch = matchProject(excelProjectName, context);
        List<BudgetExcelNode> subjectNodes = projectNode.getChildren();
        if (projectMatch == null) {
            context.unmatchedProjects.add(excelProjectName);
            context.skippedRows += countDataRows(projectNode);
            return;
        }
        BProjects project = projectMatch.project;
        // 模板以系统项目类型为准（决定审批链与口径）；项目类型为空时退回表内块类型
        ProjectTypeEnum effectiveType = ObjectUtil.isNotNull(project.getProjectType())
                ? project.getProjectType() : blockContext.block.getProjectType();
        Long templateId = context.templateIdByType.get(effectiveType);
        if (templateId == null) {
            context.errors.add(String.format("未找到「%s」适用的预算模板，项目 %s 已跳过",
                    effectiveType.getLabel(), excelProjectName));
            context.skippedRows += countDataRows(projectNode);
            return;
        }
        List<BBudgetConfig> templateConfigs = context.configs(templateId);
        if (CollectionUtil.isEmpty(templateConfigs)) {
            context.errors.add(String.format("预算模板 %s 未配置科目，项目 %s 已跳过", templateId, excelProjectName));
            context.skippedRows += countDataRows(projectNode);
            return;
        }
        ConfigMatcher matcher = context.matcher(templateId);
        if (ObjectUtil.isNotNull(project.getProjectType())
                && !project.getProjectType().equals(blockContext.block.getProjectType())) {
            context.warnings.add(String.format("项目 %s 表内位于「%s」块，但系统项目类型为「%s」，已按系统类型使用对应模板导入",
                    excelProjectName, blockContext.block.getBlockName(),
                    project.getProjectType().getLabel()));
        }
        if (projectMatch.fuzzy) {
            context.warnings.add(String.format("项目 %s 未精确匹配，按名称相近识别为系统项目「%s」（编号 %s），请确认",
                    excelProjectName, project.getProjectName(), project.getProjectNumber()));
        }
        ProjectImportGroup group = context.projects.computeIfAbsent(project.getId(), key -> {
            ProjectImportGroup item = new ProjectImportGroup();
            item.projectId = project.getId();
            item.projectName = project.getProjectName();
            item.projectNumber = project.getProjectNumber();
            item.excelProjectName = excelProjectName;
            item.projectType = project.getProjectType();
            item.templateId = templateId;
            return item;
        });
        group.templateId = templateId;
        // 防御：多个表内项目落到同一个系统项目时会合并成一张预算单，必须提示
        if (!group.excelProjectNames.contains(excelProjectName)) {
            if (!group.excelProjectNames.isEmpty()) {
                context.warnings.add(String.format("表内项目「%s」与「%s」匹配到同一个系统项目「%s」，已合并为一张预算单，请检查项目主数据",
                        group.excelProjectNames.iterator().next(), excelProjectName, project.getProjectName()));
            }
            group.excelProjectNames.add(excelProjectName);
        }

        BigDecimal projectAmount = BigDecimal.ZERO;
        for (BudgetExcelNode subjectNode : subjectNodes) {
            String[] subjectDetail = BudgetNameUtil.splitSubjectDetail(BudgetNameUtil.lastSegment(subjectNode.getName()));
            String subjectName = subjectDetail[0];
            BBudgetConfig config = matcher.match(subjectName);
            if (config == null) {
                context.unmatchedSubjects.add(BudgetNameUtil.normalize(subjectName));
                context.skippedRows += countDataRows(subjectNode);
                continue;
            }
            boolean allowDetail = ObjectUtil.equal(config.getAllowDetail(), 1);
            List<BudgetExcelNode> detailNodes = subjectNode.getChildren();
            if (CollectionUtil.isEmpty(detailNodes)) {
                if (!allowDetail && subjectDetail[1] != null) {
                    context.warnings.add(String.format("科目「%s」不支持明细，明细「%s」已合并到科目", config.getName(), subjectDetail[1]));
                }
                addRow(group, config, allowDetail ? subjectDetail[1] : null,
                        subjectNode.getAmount(), subjectNode.getExecAmount(), subjectNode.getRowNo(), blockContext, context);
                projectAmount = projectAmount.add(BudgetAmountUtil.nullToZero(subjectNode.getAmount()));
            } else {
                boolean anyAmount = false;
                for (BudgetExcelNode detailNode : detailNodes) {
                    String[] detailSplit = BudgetNameUtil.splitSubjectDetail(BudgetNameUtil.lastSegment(detailNode.getName()));
                    String detailName = detailSplit[1] == null ? BudgetNameUtil.lastSegment(detailNode.getName()) : detailSplit[1];
                    if (!allowDetail) {
                        context.warnings.add(String.format("科目「%s」不支持明细，明细「%s」已合并到科目", config.getName(), detailName));
                        detailName = null;
                    }
                    if (detailNode.getAmount() != null || detailNode.getExecAmount() != null) {
                        anyAmount = true;
                    }
                    addRow(group, config, detailName, detailNode.getAmount(), detailNode.getExecAmount(),
                            detailNode.getRowNo(), blockContext, context);
                    projectAmount = projectAmount.add(BudgetAmountUtil.nullToZero(detailNode.getAmount()));
                }
                if (!anyAmount && subjectNode.getAmount() != null && allowDetail) {
                    // 明细行都没金额时，把科目行金额挂到“无明细”行
                    addRow(group, config, null, subjectNode.getAmount(), subjectNode.getExecAmount(),
                            subjectNode.getRowNo(), blockContext, context);
                    projectAmount = projectAmount.add(BudgetAmountUtil.nullToZero(subjectNode.getAmount()));
                }
            }
        }
        // 项目行合计校验
        if (projectNode.getAmount() != null
                && projectAmount.subtract(projectNode.getAmount()).abs().compareTo(SUM_TOLERANCE) > 0) {
            context.warnings.add(String.format("项目 %s 表内合计 %s 与科目合计 %s 不一致，已按科目明细导入",
                    excelProjectName, projectNode.getAmount().stripTrailingZeros().toPlainString(),
                    projectAmount.stripTrailingZeros().toPlainString()));
        }
    }

    /**
     * 写入一行
     */
    private void addRow(ProjectImportGroup group, BBudgetConfig config, String detailName,
                        BigDecimal amount, BigDecimal execAmount, Integer rowNo,
                        BudgetExcelBlockContext blockContext, ImportContext context) {
        if (amount == null && execAmount == null) {
            // 表里这一项没有任何金额，不生成明细；前端需要时自行添加
            log.debug("预算导入空行跳过：{} {} {}", group.projectName, config.getName(), detailName);
            return;
        }
        BudgetImportRowVO row = BudgetImportRowVO.builder()
                .rowNo(rowNo)
                .projectName(group.excelProjectName)
                .projectId(group.projectId)
                .projectCode(group.projectNumber)
                .systemProjectName(group.projectName)
                .subjectName(config.getName())
                .configId(config.getId())
                .configName(config.getName())
                .detailName(detailName)
                .amount(amount == null ? null : amount.setScale(AMOUNT_SCALE, java.math.RoundingMode.HALF_UP))
                .execAmount(execAmount == null ? null : execAmount.setScale(AMOUNT_SCALE, java.math.RoundingMode.HALF_UP))
                .matched(true)
                .build();
        group.rows.add(row);
        context.rows.add(row);
        context.totalAmount = context.totalAmount.add(BudgetAmountUtil.nullToZero(row.getAmount()));
        context.totalExecAmount = context.totalExecAmount.add(BudgetAmountUtil.nullToZero(row.getExecAmount()));
    }

    /**
     * 预算单名称：项目名去掉年份前缀后拼年度，避免出现「2026年 MD-1 2026年度预算」
     */
    private String buildSchemeName(ProjectImportGroup group, int budgetYear) {
        String base = StrUtil.blankToDefault(group.projectName, group.projectNumber);
        if (StrUtil.isNotBlank(base)) {
            base = base.replaceFirst("^(20\\d{2}|\\d{2})\\s*年(度)?\\s*", "");
        }
        if (StrUtil.isBlank(base)) {
            base = String.valueOf(group.projectId);
        }
        return String.format("%s %s年度预算", base.trim(), budgetYear);
    }

    /**
     * 项目匹配：编号/名称精确 → 名称模糊兜底
     * <p>Excel 里项目名常带财务编号前缀（XH22002-DJCP-2 / YY21001-JKW），
     * 会同时用「原名称」和「去掉 YY21001- 这类前缀后的名称」去精确匹配。</p>
     * <p>模糊兜底只比对<b>项目名称</b>，且两端长度都要够长、长度差不能太大：
     * 编号不参与包含匹配，否则像 project_number='2' 这类脏数据会把全表项目都吸到同一个项目上。</p>
     */
    private ProjectMatch matchProject(String excelName, ImportContext context) {
        String normalized = BudgetNameUtil.normalizeWithoutYear(excelName);
        if (StrUtil.isBlank(normalized)) {
            return null;
        }
        List<String> candidates = new ArrayList<>();
        candidates.add(normalized);
        String stripped = BudgetNameUtil.stripProjectCodePrefix(normalized);
        if (StrUtil.isNotBlank(stripped) && !stripped.equals(normalized)) {
            candidates.add(stripped);
        }
        for (String candidate : candidates) {
            BProjects project = context.projectByNumber.get(candidate);
            if (project == null) {
                project = context.projectByName.get(candidate);
            }
            if (project != null) {
                return new ProjectMatch(project, false);
            }
        }
        for (BProjects item : context.allProjects) {
            String name = BudgetNameUtil.normalizeWithoutYear(item.getProjectName());
            String nameStripped = BudgetNameUtil.stripProjectCodePrefix(name);
            for (String candidate : candidates) {
                if (fuzzyMatches(candidate, name) || fuzzyMatches(candidate, nameStripped)) {
                    return new ProjectMatch(item, true);
                }
            }
        }
        return null;
    }

    /**
     * 名称模糊匹配：短的一方要够长、长短比例不能过于悬殊，才认为是同一个项目的不同写法
     */
    private boolean fuzzyMatches(String source, String target) {
        if (StrUtil.isBlank(source) || StrUtil.isBlank(target)) {
            return false;
        }
        int max = Math.max(source.length(), target.length());
        int min = Math.min(source.length(), target.length());
        if (min < MIN_FUZZY_NAME_LENGTH || (double) max / min > MAX_FUZZY_NAME_RATIO) {
            return false;
        }
        return source.contains(target) || target.contains(source);
    }

    /**
     * 统计节点下真正有金额的数据行数（与 {@link #addRow} 的过滤口径一致）
     */
    private int countDataRows(BudgetExcelNode node) {
        List<BudgetExcelNode> children = node.getChildren();
        if (CollectionUtil.isEmpty(children)) {
            return node.getAmount() == null && node.getExecAmount() == null ? 0 : 1;
        }
        int count = 0;
        for (BudgetExcelNode child : children) {
            count += countDataRows(child);
        }
        return count;
    }

    /**
     * 差异统计
     */
    private DiffStat calcDiff(ImportContext context) {
        DiffStat stat = new DiffStat();
        Map<Long, List<BudgetImportRowVO>> groupRows = context.rows.stream()
                .filter(item -> item.getProjectId() != null)
                .collect(Collectors.groupingBy(BudgetImportRowVO::getProjectId));
        for (Map.Entry<Long, List<BudgetImportRowVO>> entry : groupRows.entrySet()) {
            Map<String, BBudgetSchemeItem> exists = budgetSchemeItemService
                    .listByProjectYear(entry.getKey(), context.budgetYear)
                    .stream()
                    .collect(Collectors.toMap(this::itemKey, item -> item, (a, b) -> b));
            Set<String> incomingKeys = new LinkedHashSet<>();
            for (BudgetImportRowVO row : entry.getValue()) {
                String key = row.getConfigId() + "|" + (row.getDetailName() == null ? "" : row.getDetailName());
                incomingKeys.add(key);
                BBudgetSchemeItem exist = exists.get(key);
                if (exist == null) {
                    stat.newRows++;
                } else if (!amountEquals(exist.getAmount(), row.getAmount())
                        || !amountEquals(exist.getExecAmount(), row.getExecAmount())) {
                    stat.updateRows++;
                }
            }
            if (BudgetImportModeEnum.MERGE.equals(context.importMode)) {
                continue;
            }
            for (String key : exists.keySet()) {
                if (!incomingKeys.contains(key)) {
                    stat.deleteRows++;
                }
            }
        }
        return stat;
    }

    private String itemKey(BBudgetSchemeItem item) {
        return item.getConfigId() + "|" + (item.getDetailName() == null ? "" : item.getDetailName());
    }

    private boolean amountEquals(BigDecimal source, BigDecimal target) {
        return BudgetAmountUtil.nullToZero(source).compareTo(BudgetAmountUtil.nullToZero(target)) == 0;
    }

    /**
     * 结果文案
     */
    private String buildMessage(ImportContext context, BudgetImportStatusEnum status) {
        StringBuilder builder = new StringBuilder();
        builder.append(String.format("%s：解析数据行 %s 行，可写入 %s 行，跳过 %s 行",
                status.getLabel(), context.totalRows(), context.rows.size(), context.skippedRows));
        if (CollectionUtil.isNotEmpty(context.unmatchedProjects)) {
            builder.append("；以下项目系统内不存在，请先新建项目后再导入：")
                    .append(String.join("、", context.unmatchedProjects));
        }
        if (CollectionUtil.isNotEmpty(context.unmatchedSubjects)) {
            builder.append("；以下科目不在模板内，已忽略：")
                    .append(String.join("、", context.unmatchedSubjects));
        }
        if (CollectionUtil.isNotEmpty(context.errors)) {
            builder.append("；").append(String.join("；", context.errors));
        }
        return builder.toString();
    }

    /**
     * 导入上下文
     */
    private class ImportContext {
        private BudgetExcelParseResult parseResult;
        private int budgetYear;
        private String fileName;
        private String fileMd5;
        private BudgetImportModeEnum importMode;
        private final List<BudgetImportRowVO> rows = new ArrayList<>();
        private final Map<Long, ProjectImportGroup> projects = new LinkedHashMap<>();
        private final List<String> unmatchedProjects = new ArrayList<>();
        private final List<String> unmatchedSubjects = new ArrayList<>();
        private final List<String> warnings = new ArrayList<>();
        private final List<String> errors = new ArrayList<>();
        private final Map<ProjectTypeEnum, Long> templateIdByType = new LinkedHashMap<>();
        private final Map<Long, List<BBudgetConfig>> configCache = new LinkedHashMap<>();
        private final Map<Long, ConfigMatcher> matcherCache = new LinkedHashMap<>();
        private final List<BProjects> allProjects = new ArrayList<>();
        private final Map<String, BProjects> projectByNumber = new LinkedHashMap<>();
        private final Map<String, BProjects> projectByName = new LinkedHashMap<>();
        private int skippedRows;
        private BigDecimal totalAmount = BigDecimal.ZERO;
        private BigDecimal totalExecAmount = BigDecimal.ZERO;

        /**
         * 数据行总数：可写入行 + 跳过行，保证「总行 = 可写 + 跳过」自洽
         */
        private int totalRows() {
            return rows.size() + skippedRows;
        }

        private List<BBudgetConfig> configs(Long templateId) {
            return configCache.computeIfAbsent(templateId, key -> budgetConfigService.lambdaQuery()
                    .eq(BBudgetConfig::getBudgetTemplateId, key)
                    .list());
        }

        private ConfigMatcher matcher(Long templateId) {
            return matcherCache.computeIfAbsent(templateId, key -> new ConfigMatcher(configs(key)));
        }

        private Map<String, Object> errorMap() {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("unmatchedProjects", unmatchedProjects);
            map.put("unmatchedSubjects", unmatchedSubjects);
            map.put("warnings", warnings);
            map.put("errors", errors);
            return map;
        }
    }

    /**
     * 项目匹配结果
     */
    private static class ProjectMatch {
        private final BProjects project;
        private final boolean fuzzy;

        private ProjectMatch(BProjects project, boolean fuzzy) {
            this.project = project;
            this.fuzzy = fuzzy;
        }
    }

    /**
     * 项目导入分组
     */
    private static class ProjectImportGroup {
        private Long projectId;
        private String projectName;
        private String projectNumber;
        private String excelProjectName;
        private ProjectTypeEnum projectType;
        private Long templateId;
        private final Set<String> excelProjectNames = new LinkedHashSet<>();
        private final List<BudgetImportRowVO> rows = new ArrayList<>();
    }

    /**
     * 单个块的上下文
     */
    private static class BudgetExcelBlockContext {
        private BudgetExcelBlock block;
    }

    /**
     * 差异统计
     */
    private static class DiffStat {
        private int newRows;
        private int updateRows;
        private int deleteRows;

        private Map<String, Object> toMap() {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("newRows", newRows);
            map.put("updateRows", updateRows);
            map.put("deleteRows", deleteRows);
            return map;
        }
    }

    /**
     * 科目匹配器：编码 → 名称 → 别名 → 去“费”后缀 → 包含
     */
    private static class ConfigMatcher {

        private final List<BBudgetConfig> configs;
        private final Map<String, BBudgetConfig> byName = new LinkedHashMap<>();
        private final Map<String, BBudgetConfig> byAlias = new LinkedHashMap<>();
        private final Map<String, BBudgetConfig> byCode = new LinkedHashMap<>();
        private final Map<String, BBudgetConfig> byNoFee = new LinkedHashMap<>();

        private ConfigMatcher(List<BBudgetConfig> configs) {
            this.configs = configs.stream()
                    .filter(item -> ObjectUtil.isNull(item.getParentId()) || item.getParentId() <= 0L)
                    .toList();
            for (BBudgetConfig config : this.configs) {
                String name = BudgetNameUtil.normalize(config.getName());
                byName.putIfAbsent(name, config);
                byNoFee.putIfAbsent(BudgetNameUtil.removeFeeSuffix(name), config);
                if (StrUtil.isNotBlank(config.getCode())) {
                    byCode.putIfAbsent(BudgetNameUtil.normalize(config.getCode()), config);
                }
                if (StrUtil.isNotBlank(config.getMatchAlias())) {
                    for (String alias : StrUtil.split(config.getMatchAlias(), '|')) {
                        if (StrUtil.isNotBlank(alias)) {
                            byAlias.putIfAbsent(BudgetNameUtil.normalize(alias), config);
                        }
                    }
                }
            }
        }

        private BBudgetConfig match(String subjectName) {
            String normalized = BudgetNameUtil.normalize(subjectName);
            if (StrUtil.isBlank(normalized)) {
                return null;
            }
            BBudgetConfig config = byCode.get(normalized);
            if (config == null) {
                config = byName.get(normalized);
            }
            if (config == null) {
                config = byAlias.get(normalized);
            }
            if (config == null) {
                config = byNoFee.get(BudgetNameUtil.removeFeeSuffix(normalized));
            }
            // 不再做「包含」模糊匹配：科目名里带项目前缀（如「MD-1 外协费」）时会误吞其它科目，
            // 变体名称一律通过 match_alias 维护。
            return config;
        }
    }

}
