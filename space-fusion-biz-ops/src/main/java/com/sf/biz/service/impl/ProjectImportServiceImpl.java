package com.sf.biz.service.impl;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.ObjectUtil;
import com.sf.biz.model.dto.project.ProjectBatchSaveRowDTO;
import com.sf.biz.model.dto.project.ProjectCreateDTO;
import com.sf.biz.model.dto.project.ProjectWeeklyProgressDTO;
import com.sf.biz.model.enums.ProjectTypeEnum;
import com.sf.biz.model.vo.project.ProjectImportRowVO;
import com.sf.biz.service.IBProjectsService;
import com.sf.biz.service.IProjectImportService;
import com.sf.biz.service.feign.SpaceFusionBasicFeignService;
import com.sf.biz.util.NameNormalizer;
import com.sf.biz.util.ProjectExcelParser;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.user.LoginUserInfo;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import com.sf.core.utils.StrUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * 项目导入服务实现
 * <p>只做 Excel 解析，不写库；数据返回前端填充草稿后走创建接口。
 * 解析字段与项目创建 DTO 一致（含项目代号与在研扩展字段）。</p>
 * <p><b>两个分类字段的中文名已互换</b>：模板「项目类型」列（型号/单机产品销售/协外/预先研究/自主研发）
 * 解析为 {@code projectCategory}，模板「项目分类」列（整星/平台、单机产品/软件、地面设备/服务）
 * 解析为 {@code productCategory}；批量保存时两者均必填。</p>
 * <p><b>状态类型区分</b>：一次导入只对应一种项目状态类型——取请求参数 {@code type}
 * （前端「项目属性-状态类型」的选择）。新版模板不再含该列，{@code type} 未传时按报错处理。
 * 在研（签约转化，{@code projectType=2}）需额外填写合同/成本/利润等在研扩展字段，
 * 市场开拓（{@code projectType=1}）忽略这些字段；两者同属一张项目表。</p>
 * <p><b>项目代号</b>：导入时选填，作为同一性判据——填了则命中已有项目时复用该记录并转为在研
 * （项目状态置为推进中，原记录数据保留），未命中则以该代号新建；留空则由系统按项目类型的编号规则自动生成
 * （此时无同一性判据，重复导入同一份文件会产生重复项目）。</p>
 * <p>另提供批量保存：把解析出的行一次性落库，逐行校验后统一写入，
 * 任一行不合法则整批不落库并汇总错误返回。</p>
 * <p>模板中的责任部门、项目负责人填写的是中文名称，解析后由本服务映射为对应主数据 ID：
 * <ul>
 *     <li>匹配前统一归一化（NFKC + 去空白/全角空格/换行/零宽字符）；</li>
 *     <li>匹配顺序：归一化精确 → 多值拆分取首个 → 唯一包含匹配；</li>
 *     <li>责任部门未命中时，用负责人所属部门兜底；</li>
 *     <li>主数据获取失败时直接报错，不静默返回空 ID。</li>
 * </ul>
 * 单条名称确实匹配不到时 ID 置空，并在日志中汇总未匹配名称。</p>
 *
 * @author Wh
 * @since 2026-11-20
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ProjectImportServiceImpl implements IProjectImportService {

    private static final List<String> ACCESS_IMPORT_SUFFIX = List.of("xls", "xlsx");

    /**
     * 负责人多值分隔符（中英文逗号、分号、顿号、斜杠、竖线）
     */
    private static final Pattern MULTI_VALUE_SEPARATOR = Pattern.compile("[、,，;；/\\\\|]");

    private final ProjectExcelParser projectExcelParser;

    private final SpaceFusionBasicFeignService spaceFusionBasicFeignService;

    private final IBProjectsService projectsService;

    /**
     * 项目名称最大长度
     */
    private static final int MAX_PROJECT_NAME_LENGTH = 200;

    /**
     * 项目代号最大长度
     */
    private static final int MAX_PROJECT_NUMBER_LENGTH = 100;

    /**
     * 用户（委托方/客户单位名称）最大长度
     */
    private static final int MAX_USER_NAME_LENGTH = 200;

    /**
     * 用户初步诉求最大长度
     */
    private static final int MAX_USER_INITIAL_DEMAND_LENGTH = 1000;

    /**
     * 周进展内容最大长度
     */
    private static final int MAX_WEEKLY_CONTENT_LENGTH = 2000;

    @Override
    public List<ProjectImportRowVO> parse(MultipartFile file, ProjectTypeEnum type) {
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
            // 一次导入只对应一种类型：请求级类型优先，覆盖模板中的状态类型
            applyImportType(rows, type);
            // 新版模板不含状态类型列：既无 type 参数又无行内类型时无法确定类型，直接报错
            if (Objects.isNull(type) && rows.stream().allMatch(row -> Objects.isNull(row.getProjectType()))) {
                throw new InvalidParamException("请指定导入类型（type）：1-市场开拓，2-在研；"
                        + "新版导入模板已不再包含类型列，类型由接口参数指定");
            }
            // 中文名称 -> 主数据 ID
            fillMainDataIds(rows);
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
     * 套用导入类型
     * <p>传入类型时整批按该类型解析，行内状态类型被覆盖；
     * 不传类型时保留行内解析的结果（新版模板无该列，即为空）。</p>
     *
     * @param rows 解析出的行
     * @param type 导入类型，为空则不处理
     */
    private void applyImportType(List<ProjectImportRowVO> rows, ProjectTypeEnum type) {
        if (Objects.isNull(type)) {
            return;
        }
        for (ProjectImportRowVO row : rows) {
            if (Objects.nonNull(row.getProjectType()) && row.getProjectType() != type) {
                log.warn("项目导入：第{}行项目状态类型[{}]与导入类型[{}]不一致，以导入类型为准",
                        row.getRowNum(), row.getProjectType().getLabel(), type.getLabel());
            }
            row.setProjectType(type);
        }
        log.info("项目导入：整批按导入类型[{}]解析，共{}行", type.getLabel(), rows.size());
    }

    /**
     * 批量保存导入解析出的项目行
     * <p>先逐行校验、再统一落库：</p>
     * <ul>
     *     <li>除「用户初步诉求」「项目代号」外全部必填；项目代号留空时由系统按项目类型自动生成；</li>
     *     <li>项目状态类型为「在研」（签约转化，2）时，在研扩展字段必填；「市场开拓」（1）时忽略这些字段；</li>
     *     <li>负责人与责任部门只接受 ID，并校验 ID 在主数据中存在；</li>
     *     <li>批次内项目名称、项目代号重复视为非法；</li>
     *     <li>任一行不合法则整批不落库，错误按行汇总后一次返回。</li>
     * </ul>
     * <p><b>类型</b>：一次保存只对应一种项目状态类型。传入 {@code type} 时整批按该类型落库
     * （覆盖行内 {@code projectType}）；不传时按行内 {@code projectType} 逐行处理。</p>
     *
     * @param rows       导入解析行（前端可原样回传）
     * @param type       保存类型（在研/市场开拓），为空则取行内项目类型
     * @param currentUser 当前登录用户
     * @return 落库后的项目ID列表（与入参行序一致）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<Long> batchSave(List<ProjectBatchSaveRowDTO> rows, ProjectTypeEnum type, LoginUserInfo currentUser) {
        if (Objects.isNull(rows) || rows.isEmpty()) {
            throw new InvalidParamException("导入数据不能为空");
        }
        // 一次保存只对应一种类型：请求级类型优先，覆盖行内状态类型
        applyBatchType(rows, type);
        // 新版模板不含状态类型列：既无 type 参数又无行内类型时无法确定类型，直接报错
        if (Objects.isNull(type) && rows.stream()
                .allMatch(row -> Objects.isNull(row) || Objects.isNull(row.getProjectType()))) {
            throw new InvalidParamException("请指定保存类型（type）：1-市场开拓，2-在研；"
                    + "新版导入模板已不再包含类型列，类型由接口参数指定");
        }
        // 主数据：部门ID -> 名称、人员ID -> 基础信息，用于校验传入ID是否有效
        Map<Long, String> deptMap = loadDeptIdNameMap();
        Map<Long, UserBasicInfoVo> userMap = loadUserBasicInfoMap();

        // 先全量校验，任一行不通过则整批不落库
        List<String> errors = new ArrayList<>();
        validateRows(rows, deptMap, userMap, errors);
        if (!errors.isEmpty()) {
            log.warn("项目批量保存校验未通过，共{}处错误：{}", errors.size(), errors);
            throw new InvalidParamException("批量保存失败，共 " + errors.size() + " 处错误：\n"
                    + String.join("\n", errors));
        }

        List<Long> ids = new ArrayList<>(rows.size());
        for (int index = 0; index < rows.size(); index++) {
            ProjectBatchSaveRowDTO row = rows.get(index);
            try {
                ids.add(projectsService.createProject(toCreateDTO(row), currentUser));
            } catch (RuntimeException e) {
                String label = rowLabel(row, index);
                log.error("项目批量保存失败，{}：{}", label, e.getMessage(), e);
                throw new InvalidParamException(label + "保存失败："
                        + (StrUtil.isBlank(e.getMessage()) ? e.getClass().getSimpleName() : e.getMessage()));
            }
        }
        log.info("项目批量保存完成，共保存{}条", ids.size());
        return ids;
    }

    /**
     * 套用批量保存类型
     * <p>传入类型时整批按该类型落库，行内 {@code projectType} 被覆盖；
     * 不传类型时保留行内类型（逐行区分在研/市场开拓）。</p>
     *
     * @param rows 待保存行
     * @param type 保存类型，为空则不处理
     */
    private void applyBatchType(List<ProjectBatchSaveRowDTO> rows, ProjectTypeEnum type) {
        if (Objects.isNull(type)) {
            return;
        }
        for (int index = 0; index < rows.size(); index++) {
            ProjectBatchSaveRowDTO row = rows.get(index);
            if (Objects.isNull(row)) {
                continue;
            }
            if (Objects.nonNull(row.getProjectType()) && row.getProjectType() != type) {
                log.warn("项目批量保存：第{}行项目状态类型[{}]与保存类型[{}]不一致，以保存类型为准",
                        rowLabel(row, index), row.getProjectType().getLabel(), type.getLabel());
            }
            row.setProjectType(type);
        }
        log.info("项目批量保存：整批按保存类型[{}]处理，共{}行", type.getLabel(), rows.size());
    }

    /**
     * 逐行校验（含批次内重复校验）
     *
     * @param rows    待校验行
     * @param deptMap 部门主数据（ID -> 名称）
     * @param userMap 人员主数据（ID -> 基础信息）
     * @param errors  错误收集器
     */
    private void validateRows(List<ProjectBatchSaveRowDTO> rows, Map<Long, String> deptMap,
                              Map<Long, UserBasicInfoVo> userMap, List<String> errors) {
        Map<String, String> nameFirstLabel = new HashMap<>();
        Map<String, String> numberFirstLabel = new HashMap<>();
        for (int index = 0; index < rows.size(); index++) {
            ProjectBatchSaveRowDTO row = rows.get(index);
            if (Objects.isNull(row)) {
                errors.add(rowLabel(null, index) + "：数据为空");
                continue;
            }
            String label = rowLabel(row, index);
            validateRow(row, label, deptMap, userMap, errors);

            String projectName = StrUtil.trimToNull(row.getProjectName());
            if (Objects.nonNull(projectName)) {
                String first = nameFirstLabel.putIfAbsent(projectName, label);
                if (Objects.nonNull(first)) {
                    errors.add(label + "：项目名称与" + first + "重复");
                }
            }
            String projectNumber = StrUtil.trimToNull(row.getProjectNumber());
            if (Objects.nonNull(projectNumber)) {
                String first = numberFirstLabel.putIfAbsent(projectNumber, label);
                if (Objects.nonNull(first)) {
                    errors.add(label + "：项目代号与" + first + "重复");
                }
            }
        }
    }

    /**
     * 单行必填与格式校验
     *
     * @param row     待校验行
     * @param label   行标签（用于错误提示）
     * @param deptMap 部门主数据（ID -> 名称）
     * @param userMap 人员主数据（ID -> 基础信息）
     * @param errors  错误收集器
     */
    private void validateRow(ProjectBatchSaveRowDTO row, String label, Map<Long, String> deptMap,
                             Map<Long, UserBasicInfoVo> userMap, List<String> errors) {
        if (StrUtil.isNotBlank(row.getProjectNumber())
                && StrUtil.trim(row.getProjectNumber()).length() > MAX_PROJECT_NUMBER_LENGTH) {
            errors.add(label + "：项目代号长度不能超过100字符");
        }
        if (StrUtil.isBlank(row.getProjectName())) {
            errors.add(label + "：项目名称不能为空");
        } else if (StrUtil.trim(row.getProjectName()).length() > MAX_PROJECT_NAME_LENGTH) {
            errors.add(label + "：项目名称长度不能超过200字符");
        }
        if (Objects.isNull(row.getProjectCategory())) {
            errors.add(label + "：项目类型不能为空");
        }
        if (Objects.isNull(row.getProductCategory())) {
            errors.add(label + "：项目分类不能为空");
        }
        if (StrUtil.isBlank(row.getUserName())) {
            errors.add(label + "：用户不能为空");
        } else if (StrUtil.trim(row.getUserName()).length() > MAX_USER_NAME_LENGTH) {
            errors.add(label + "：用户长度不能超过200字符");
        }
        if (Objects.isNull(row.getProjectLeaderId())) {
            errors.add(label + "：项目负责人ID不能为空");
        } else if (!userMap.containsKey(row.getProjectLeaderId())) {
            errors.add(label + "：项目负责人ID不存在：" + row.getProjectLeaderId());
        }
        if (Objects.isNull(row.getResponsibleDeptId())) {
            errors.add(label + "：责任部门ID不能为空");
        } else if (!deptMap.containsKey(row.getResponsibleDeptId())) {
            errors.add(label + "：责任部门ID不存在：" + row.getResponsibleDeptId());
        }
        if (Objects.nonNull(row.getUserInitialDemand())
                && row.getUserInitialDemand().trim().length() > MAX_USER_INITIAL_DEMAND_LENGTH) {
            errors.add(label + "：用户初步诉求长度不能超过1000字符");
        }
        if (Objects.isNull(row.getProjectType())) {
            errors.add(label + "：项目状态类型不能为空（1-市场开拓，2-在研）");
        } else if (ProjectTypeEnum.ESTABLISHED == row.getProjectType()) {
            // 在研扩展字段仅「签约转化」项目必填
            validateAmount(row.getContractAmount(), true, "合同总额", label, errors);
            if (Objects.isNull(row.getSignedContract())) {
                errors.add(label + "：是否签署合同不能为空");
            }
            if (Objects.isNull(row.getDeliveryDate())) {
                errors.add(label + "：交付时间不能为空");
            }
            validateAmount(row.getDirectCostLimit(), true, "直接成本支出上限额", label, errors);
            validateAmount(row.getLaborCostLimit(), true, "人工支出上限额", label, errors);
            validateAmount(row.getIndirectAllocationLimit(), true, "间接分摊支出上限额", label, errors);
            validateAmount(row.getTargetProfit(), true, "目标利润", label, errors);
            // 实际发生额与回款额：非必填，仅做格式校验
            validateAmount(row.getReceivedAmount(), false, "已收款", label, errors);
            validateAmount(row.getDueUnreceivedAmount(), false, "到期未收款", label, errors);
            validateAmount(row.getDirectCostAmount(), false, "直接成本支出", label, errors);
            validateAmount(row.getLaborCostAmount(), false, "人工支出", label, errors);
            validateAmount(row.getIndirectAllocationAmount(), false, "间接分摊支出", label, errors);
        }
        validateWeeklyProgress(row, label, errors);
    }

    /**
     * 金额字段校验：必填、最多两位小数、不小于0
     *
     * @param value     金额值
     * @param required  是否必填
     * @param fieldName 字段中文名
     * @param label     行标签
     * @param errors    错误收集器
     */
    private void validateAmount(BigDecimal value, boolean required, String fieldName, String label,
                                List<String> errors) {
        if (Objects.isNull(value)) {
            if (required) {
                errors.add(label + "：" + fieldName + "不能为空");
            }
            return;
        }
        if (value.stripTrailingZeros().scale() > 2) {
            errors.add(label + "：" + fieldName + "最多两位小数");
        }
        if (value.compareTo(BigDecimal.ZERO) < 0) {
            errors.add(label + "：" + fieldName + "不能小于0");
        }
    }

    /**
     * 周进展校验：周期截止日必填、内容长度限制
     *
     * @param row    待校验行
     * @param label  行标签
     * @param errors 错误收集器
     */
    private void validateWeeklyProgress(ProjectBatchSaveRowDTO row, String label, List<String> errors) {
        List<ProjectWeeklyProgressDTO> items = row.getWeeklyProgress();
        if (Objects.isNull(items) || items.isEmpty()) {
            return;
        }
        for (int index = 0; index < items.size(); index++) {
            ProjectWeeklyProgressDTO item = items.get(index);
            String itemLabel = label + " 周进展第" + (index + 1) + "条";
            if (Objects.isNull(item)) {
                errors.add(itemLabel + "：数据为空");
                continue;
            }
            if (Objects.isNull(item.getPeriodEndDate())) {
                errors.add(itemLabel + "：周期截止日不能为空");
            }
            if (Objects.nonNull(item.getContent())
                    && item.getContent().trim().length() > MAX_WEEKLY_CONTENT_LENGTH) {
                errors.add(itemLabel + "：周进展内容长度不能超过2000字符");
            }
        }
    }

    /**
     * 行标签：优先取导入解析返回的 Excel 行号，缺失时用提交序号
     *
     * @param row   行数据
     * @param index 提交序号（从 0 起）
     * @return 行标签，如「第3行」
     */
    private String rowLabel(ProjectBatchSaveRowDTO row, int index) {
        if (Objects.nonNull(row) && Objects.nonNull(row.getRowNum())) {
            return "第" + row.getRowNum() + "行";
        }
        return "第" + (index + 1) + "行";
    }

    /**
     * 批量保存行 -> 项目创建DTO
     * <p>在研扩展字段仅在「签约转化」时写入；开拓项目保持为空。</p>
     *
     * @param row 批量保存行
     * @return 项目创建DTO
     */
    private ProjectCreateDTO toCreateDTO(ProjectBatchSaveRowDTO row) {
        ProjectCreateDTO dto = new ProjectCreateDTO();
        dto.setProjectNumber(StrUtil.trimToNull(row.getProjectNumber()));
        dto.setProjectName(StrUtil.trim(row.getProjectName()));
        dto.setProjectCategory(row.getProjectCategory());
        dto.setProductCategory(row.getProductCategory());
        dto.setUserName(StrUtil.trim(row.getUserName()));
        dto.setProjectLeaderId(row.getProjectLeaderId());
        dto.setResponsibleDeptId(row.getResponsibleDeptId());
        dto.setUserInitialDemand(StrUtil.trimToNull(row.getUserInitialDemand()));
        dto.setProjectType(row.getProjectType());
        dto.setWeeklyProgress(row.getWeeklyProgress());
        if (ProjectTypeEnum.ESTABLISHED == row.getProjectType()) {
            dto.setContractAmount(row.getContractAmount());
            dto.setSignedContract(row.getSignedContract());
            dto.setDeliveryDate(row.getDeliveryDate());
            dto.setDirectCostLimit(row.getDirectCostLimit());
            dto.setLaborCostLimit(row.getLaborCostLimit());
            dto.setIndirectAllocationLimit(row.getIndirectAllocationLimit());
            dto.setTargetProfit(row.getTargetProfit());
            dto.setReceivedAmount(row.getReceivedAmount());
            dto.setDueUnreceivedAmount(row.getDueUnreceivedAmount());
            dto.setDirectCostAmount(row.getDirectCostAmount());
            dto.setLaborCostAmount(row.getLaborCostAmount());
            dto.setIndirectAllocationAmount(row.getIndirectAllocationAmount());
        }
        return dto;
    }

    /**
     * 取部门主数据（ID -> 名称）
     * <p>主数据服务不可用时直接失败，避免把无效部门ID写进库。</p>
     */
    private Map<Long, String> loadDeptIdNameMap() {
        Map<Long, String> map;
        try {
            map = spaceFusionBasicFeignService.nameMapped().getInfo();
        } catch (Exception e) {
            log.error("项目批量保存：获取部门主数据失败", e);
            throw new InvalidParamException("获取部门主数据失败，请稍后重试");
        }
        if (Objects.isNull(map) || map.isEmpty()) {
            log.error("项目批量保存：部门名称映射为空或无权限");
            throw new InvalidParamException("获取部门主数据失败，请稍后重试");
        }
        return map;
    }

    /**
     * 责任部门名、项目负责人姓名 -> 主数据 ID
     * <p>部门按「名称 -> ID」映射；人员按昵称反查，重名取首个并告警。
     * 远程调用失败时抛出异常提示，不静默置空，避免前端拿到空 ID 却在创建时才报错。</p>
     *
     * @param rows 解析出的行数据
     */
    private void fillMainDataIds(List<ProjectImportRowVO> rows) {
        Map<String, Long> deptMap = loadDeptNameMap();
        Map<Long, String> deptNameById = new HashMap<>();
        deptMap.forEach((name, id) -> deptNameById.put(id, name));

        Map<Long, UserBasicInfoVo> userBasicInfoMap = loadUserBasicInfoMap();
        Map<String, Long> userMap = new HashMap<>();
        userBasicInfoMap.forEach((id, user) -> {
            if (ObjectUtil.isNull(user)) {
                return;
            }
            String nickname = NameNormalizer.normalize(user.getNickname());
            if (ObjectUtil.isNull(nickname) || nickname.isEmpty()) {
                return;
            }
            userMap.putIfAbsent(nickname, id);
        });

        Set<String> unmatchedDept = new LinkedHashSet<>();
        Set<String> unmatchedUser = new LinkedHashSet<>();
        log.info("项目导入：部门主数据共{}条，名称样例：{}；人员主数据共{}条，昵称样例：{}",
                deptMap.size(), sample(deptMap.keySet()),
                userMap.size(), sample(userMap.keySet()));
        for (ProjectImportRowVO row : rows) {
            Long leaderId = resolveUserId(userMap, row.getProjectLeaderName(), unmatchedUser);
            row.setProjectLeaderId(leaderId);

            Long deptId = resolveDeptId(deptMap, row.getResponsibleDeptName(), unmatchedDept);
            if (Objects.isNull(deptId) && Objects.nonNull(leaderId)) {
                deptId = resolveDeptByLeader(deptNameById, userBasicInfoMap.get(leaderId),
                        row.getResponsibleDeptName());
            }
            row.setResponsibleDeptId(deptId);
            log.info("项目导入：第{}行 负责人[{}]=>ID[{}]，责任部门[{}]=>ID[{}]",
                    row.getRowNum(),
                    row.getProjectLeaderName(), row.getProjectLeaderId(),
                    row.getResponsibleDeptName(), row.getResponsibleDeptId());
        }

        if (!unmatchedDept.isEmpty()) {
            log.warn("项目导入：以下责任部门名称未匹配到部门主数据，responsibleDeptId 为空：{}", unmatchedDept);
        }
        if (!unmatchedUser.isEmpty()) {
            log.warn("项目导入：以下负责人姓名未匹配到人员主数据，projectLeaderId 为空：{}", unmatchedUser);
        }
    }

    /**
     * 取集合样例（便于排查主数据内容）
     *
     * @param values 名称集合
     * @return 前 10 条组成的字符串
     */
    private String sample(java.util.Collection<String> values) {
        if (Objects.isNull(values) || values.isEmpty()) {
            return "[]";
        }
        return values.stream().limit(10).toList().toString();
    }

    /**
     * 取部门名称 -> ID 映射
     * <p>主数据服务不可用时直接失败，避免解析出一堆空 ID。</p>
     */
    private Map<String, Long> loadDeptNameMap() {
        Map<String, Long> map;
        try {
            map = spaceFusionBasicFeignService.deptNameMapped().getInfo();
        } catch (Exception e) {
            log.error("项目导入：获取部门名称映射失败", e);
            throw new InvalidParamException("获取部门主数据失败，请稍后重试");
        }
        if (Objects.isNull(map)) {
            log.error("项目导入：部门名称映射为空或无权限");
            throw new InvalidParamException("获取部门主数据失败，请稍后重试");
        }
        return map;
    }

    /**
     * 取人员基础信息（含离职人员）
     */
    private Map<Long, UserBasicInfoVo> loadUserBasicInfoMap() {
        Map<Long, UserBasicInfoVo> map;
        try {
            map = spaceFusionBasicFeignService.getBasicInfoAll().getInfo();
        } catch (Exception e) {
            log.error("项目导入：获取人员基础信息失败", e);
            throw new InvalidParamException("获取人员主数据失败，请稍后重试");
        }
        if (Objects.isNull(map)) {
            log.error("项目导入：人员基础信息为空或无权限");
            throw new InvalidParamException("获取人员主数据失败，请稍后重试");
        }
        return map;
    }

    /**
     * 负责人姓名 -> 人员 ID
     * <p>匹配顺序：归一化精确 → 多值拆分取首个命中 → 唯一包含匹配。
     * 多个候选时取首个并告警，避免静默取错人。</p>
     *
     * @param userMap     归一化昵称 -> 人员 ID
     * @param rawName     模板中的姓名原文
     * @param unmatched   未匹配名称收集器
     * @return 人员 ID，匹配不到返回 null
     */
    private Long resolveUserId(Map<String, Long> userMap, String rawName, Set<String> unmatched) {
        String name = NameNormalizer.normalize(rawName);
        if (NameNormalizer.isBlank(name)) {
            return null;
        }
        Long id = userMap.get(name);
        if (Objects.nonNull(id)) {
            return id;
        }
        // 多负责人：拆分后取首个命中
        for (String part : MULTI_VALUE_SEPARATOR.split(rawName)) {
            String key = NameNormalizer.normalize(part);
            if (NameNormalizer.isBlank(key)) {
                continue;
            }
            id = userMap.get(key);
            if (Objects.nonNull(id)) {
                log.info("项目导入：负责人[{}]为多值，按首个命中人员[{}]取值", rawName, key);
                return id;
            }
        }
        // 唯一包含匹配：命中多个时取首个并告警
        List<Map.Entry<String, Long>> candidates = new ArrayList<>();
        for (Map.Entry<String, Long> entry : userMap.entrySet()) {
            if (entry.getKey().contains(name) || name.contains(entry.getKey())) {
                candidates.add(entry);
            }
        }
        if (!candidates.isEmpty()) {
            log.warn("项目导入：负责人[{}]匹配到多个候选人员：{}", rawName,
                    candidates.stream().map(Map.Entry::getKey).toList());
            return candidates.get(0).getValue();
        }
        unmatched.add(rawName);
        return null;
    }

    /**
     * 责任部门名 -> 部门 ID
     * <p>匹配顺序：归一化精确 → 唯一包含匹配（模板常带公司前缀或后缀）。</p>
     *
     * @param deptMap   部门名称 -> 部门 ID
     * @param rawName   模板中的部门名称原文
     * @param unmatched 未匹配名称收集器
     * @return 部门 ID，匹配不到返回 null
     */
    private Long resolveDeptId(Map<String, Long> deptMap, String rawName, Set<String> unmatched) {
        String name = NameNormalizer.normalize(rawName);
        if (NameNormalizer.isBlank(name)) {
            return null;
        }
        for (Map.Entry<String, Long> entry : deptMap.entrySet()) {
            if (NameNormalizer.normalize(entry.getKey()).equals(name)) {
                return entry.getValue();
            }
        }
        List<Map.Entry<String, Long>> candidates = new ArrayList<>();
        for (Map.Entry<String, Long> entry : deptMap.entrySet()) {
            String deptName = NameNormalizer.normalize(entry.getKey());
            if (deptName == null || deptName.isEmpty()) {
                continue;
            }
            if (deptName.contains(name) || name.contains(deptName)) {
                candidates.add(entry);
            }
        }
        if (!candidates.isEmpty()) {
            log.warn("项目导入：责任部门[{}]匹配到多个候选部门：{}", rawName,
                    candidates.stream().map(Map.Entry::getKey).toList());
            return candidates.get(0).getValue();
        }
        unmatched.add(rawName);
        return null;
    }

    /**
     * 责任部门未命中时，用负责人所属部门兜底
     *
     * @param deptNameById    部门 ID -> 部门名称
     * @param leader          负责人信息
     * @param rawDeptName     模板中的部门名称原文
     * @return 部门 ID，兜底失败返回 null
     */
    private Long resolveDeptByLeader(Map<Long, String> deptNameById, UserBasicInfoVo leader,
                                     String rawDeptName) {
        if (Objects.isNull(leader) || Objects.isNull(leader.getDeptId())) {
            return null;
        }
        String deptName = deptNameById.get(leader.getDeptId());
        if (Objects.isNull(deptName)) {
            return null;
        }
        if (NameNormalizer.normalize(deptName).equals(NameNormalizer.normalize(rawDeptName))) {
            log.info("项目导入：责任部门[{}]未直接命中，按负责人所属部门兜底", rawDeptName);
            return leader.getDeptId();
        }
        return null;
    }

}
