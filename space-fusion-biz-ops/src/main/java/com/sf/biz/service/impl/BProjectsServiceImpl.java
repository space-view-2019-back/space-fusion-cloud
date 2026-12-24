package com.sf.biz.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollectionUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sf.biz.dao.mapper.BProjectsMapper;
import com.sf.biz.model.bo.DiffJsonData;
import com.sf.biz.model.bo.ProjectAmountBO;
import com.sf.biz.model.dto.process.RemoveProcessDTO;
import com.sf.biz.model.dto.project.ProjectCloseDTO;
import com.sf.biz.model.dto.project.ProjectCreateDTO;
import com.sf.biz.model.dto.project.ProjectPageQueryDTO;
import com.sf.biz.model.dto.project.ProjectUpdateDTO;
import com.sf.biz.model.dto.project.ProjectWeeklyProgressDTO;
import com.sf.biz.model.entity.BDataVersion;
import com.sf.biz.model.entity.BProjects;
import com.sf.biz.model.enums.DataVersionEnum;
import com.sf.biz.model.enums.OperationTypeEnum;
import com.sf.biz.model.enums.ProjectCodeRule;
import com.sf.biz.model.enums.ProjectStatusEnum;
import com.sf.biz.model.enums.ProjectTypeEnum;
import com.sf.biz.model.enums.ProjectWeeklyProgressSourceEnum;
import com.sf.biz.model.vo.ProjectPageVO;
import com.sf.biz.model.vo.ProjectVO;
import com.sf.biz.service.IBDataVersionService;
import com.sf.biz.service.IBProjectsService;
import com.sf.biz.service.IBProjectsWeeklyProgressService;
import com.sf.biz.service.IRDataProcessService;
import com.sf.biz.service.feign.SpaceFusionBasicFeignService;
import com.sf.biz.util.ServiceUtil;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.user.LoginUserInfo;
import com.sf.core.model.enums.DeleteFlagEnum;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import com.sf.core.model.vo.VueSelectVO;
import com.sf.core.utils.StrUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * <p>
 * 项目信息主表 服务实现类
 * </p>
 * <p>
 * 字段集（V0.5）：项目名称、项目类型、项目分类、用户、项目代号、项目负责人、用户初步诉求、项目状态类型。
 * 项目代号由系统按项目类型对应的编号规则自动生成；入参显式传入代号时以传入代号为准。
 * </p>
 * <p>
 * 本表同时承载「项目」与「在研项目」：项目状态类型为「签约转化」（2）即在研项目，
 * 在研专属字段为合同总额、是否签署合同、交付时间、支出上限额、目标利润，
 * 以及已收款、到期未收款与直接/人工/间接实际支出额。
 * </p>
 *
 * @author Wh
 * @since 2025-09-22
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BProjectsServiceImpl extends ServiceImpl<BProjectsMapper, BProjects> implements IBProjectsService {

    /**
     * 项目代号序号位数
     */
    private static final int SEQUENCE_LENGTH = 3;

    /**
     * 项目代号格式：前缀 + 2 位年份 + 3 位顺序号
     */
    private static final Pattern CODE_PATTERN = Pattern.compile("^[A-Z]{2}\\d{5}$");

    @Autowired
    private IRDataProcessService dataProcessService;

    @Autowired
    private IBDataVersionService dataVersionService;

    @Autowired
    private SpaceFusionBasicFeignService spaceFusionBasicFeignService;

    @Autowired
    private BProjectsMapper projectsMapper;

    @Autowired
    private IBProjectsWeeklyProgressService weeklyProgressService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createProject(ProjectCreateDTO createDTO, LoginUserInfo currentUser) {
        log.info("开始创建项目，项目名称: {}, 项目类型: {}, 项目代号: {}",
                createDTO.getProjectName(), createDTO.getProjectCategory(), createDTO.getProjectNumber());
        String code = StrUtil.isBlank(createDTO.getProjectNumber()) ? null : createDTO.getProjectNumber().trim();

        // 项目代号是同一性判据：命中已有项目 → 同一个项目，复用该记录并转为在研（状态置为「推进中」），不新建记录
        if (Objects.nonNull(code)) {
            BProjects existing = this.lambdaQuery()
                    .eq(BProjects::getProjectNumber, code)
                    .eq(BProjects::getDelFlag, DeleteFlagEnum.NORMAL)
                    .one();
            if (Objects.nonNull(existing)) {
                log.info("项目代号[{}]已存在，判定为同一项目，复用记录并转为在研（状态置为推进中），项目ID: {}",
                        code, existing.getId());
                return convertToResearch(existing, createDTO, currentUser);
            }
        }

        // 新建分支：公共字段与项目状态类型必填
        validateCreateFields(createDTO);

        // 构建项目实体
        BProjects project = BeanUtil.copyProperties(createDTO, BProjects.class);
        // 项目代号：入参已传则沿用，否则按项目类型的编号规则自动生成
        project.setProjectNumber(Objects.isNull(code) ? generateProjectNumber(createDTO.getProjectCategory()) : code);
        // 状态：创建时初始化为「推进中」
        project.setProjectStatus(ProjectStatusEnum.IN_PROGRESS);
        // 创建时间：前端未传则默认取系统当前时间；创建人取当前登录用户
        project.setCreatedAt(Objects.isNull(project.getCreatedAt()) ? LocalDateTime.now() : project.getCreatedAt());
        project.setCreatedBy(currentUser.getUserId());
        project.setUpdatedAt(LocalDateTime.now());
        project.setUpdatedBy(currentUser.getUserId());
        project.resetRequestId();
        project.resetVersion();

        // 保存项目
        try {
            this.save(project);
        } catch (DuplicateKeyException e) {
            log.warn("项目代号[{}]冲突，需重试", project.getProjectNumber());
            throw new InvalidParamException("项目代号生成冲突，请重试");
        }

        DiffJsonData diffJsonData = ServiceUtil.getDiffObjData(null, project);
        project.getDiffJsonData().put(project.getId(), diffJsonData);
        dataVersionService.save(BDataVersion.createVersionEty(project.getVersionId(), project.getRequestId(), DataVersionEnum.PROJECT_INFO,
                project.getId(), project, currentUser));
        // 周进展随项目一并落库（导入模板的动态列）
        saveWeeklyProgress(project, createDTO.getWeeklyProgress(), currentUser);
        //发起审批
/*        dataProcessService.generateCallBack(DataProcessTypeEnum.PROJECT, OperationTypeEnum.UPDATE
                , currentUser, project.getId(), project.getRequestId(), project, project.getDiffJsonData()
                , getCardData(project), createDTO.getNodeVos());*/
        log.info("成功创建项目，项目ID: {}, 项目名称: {}, 项目代号: {}",
                project.getId(), project.getProjectName(), project.getProjectNumber());
        return project.getId();
    }

    /**
     * 新建分支的必填校验
     * <p>命中已有项目代号的分支不校验公共字段——公共字段一律以原记录为准。</p>
     *
     * @param createDTO 项目创建DTO
     */
    private void validateCreateFields(ProjectCreateDTO createDTO) {
        if (Objects.isNull(createDTO.getProjectCategory())) {
            throw new InvalidParamException("项目状态类型不能为空");
        }
        if (Objects.isNull(createDTO.getProductCategory())) {
            throw new InvalidParamException("项目分类不能为空");
        }
        if (StrUtil.isBlank(createDTO.getProjectName())) {
            throw new InvalidParamException("项目名称不能为空");
        }
        if (StrUtil.isBlank(createDTO.getUserName())) {
            throw new InvalidParamException("用户不能为空");
        }
        if (Objects.isNull(createDTO.getProjectLeaderId())) {
            throw new InvalidParamException("项目负责人不能为空");
        }
        if (Objects.isNull(createDTO.getResponsibleDeptId())) {
            throw new InvalidParamException("责任部门不能为空");
        }
        if (Objects.isNull(createDTO.getProjectType())) {
            throw new InvalidParamException("项目类型不能为空");
        }
    }

    /**
     * 复用已有项目记录并转为在研
     * <p>项目代号相同的项目视为同一个项目：公共字段（项目名称、用户、项目类型、项目分类、责任部门、项目负责人、
     * 用户初步诉求）一律以原记录为准，入参同名字段忽略；项目状态类型强制置为「签约转化」（在研）；
     * 项目状态置为「推进中」（转为在研后项目仍在推进中）；在研扩展字段按入参写入，入参为空的字段保持原值。</p>
     * <p>整条记录复用不新建，原有字段一律保留，不做任何清空。</p>
     *
     * @param existing   已存在的项目记录
     * @param createDTO  项目创建DTO
     * @param currentUser 当前登录用户
     * @return 项目ID
     */
    private Long convertToResearch(BProjects existing, ProjectCreateDTO createDTO, LoginUserInfo currentUser) {
        BProjects project = BeanUtil.copyProperties(existing, BProjects.class);
        // 项目状态类型：签约转化即为在研
        project.setProjectType(ProjectTypeEnum.ESTABLISHED);
        // 项目状态：转为在研后项目仍在推进中，置为「推进中」
        project.setProjectStatus(ProjectStatusEnum.IN_PROGRESS);
        // 在研扩展字段：入参为空则保持原值，避免误清空
        if (Objects.nonNull(createDTO.getContractAmount())) {
            project.setContractAmount(createDTO.getContractAmount());
        }
        if (Objects.nonNull(createDTO.getSignedContract())) {
            project.setSignedContract(createDTO.getSignedContract());
        }
        if (Objects.nonNull(createDTO.getDeliveryDate())) {
            project.setDeliveryDate(createDTO.getDeliveryDate());
        }
        if (Objects.nonNull(createDTO.getDirectCostLimit())) {
            project.setDirectCostLimit(createDTO.getDirectCostLimit());
        }
        if (Objects.nonNull(createDTO.getLaborCostLimit())) {
            project.setLaborCostLimit(createDTO.getLaborCostLimit());
        }
        if (Objects.nonNull(createDTO.getIndirectAllocationLimit())) {
            project.setIndirectAllocationLimit(createDTO.getIndirectAllocationLimit());
        }
        if (Objects.nonNull(createDTO.getTargetProfit())) {
            project.setTargetProfit(createDTO.getTargetProfit());
        }
        if (Objects.nonNull(createDTO.getReceivedAmount())) {
            project.setReceivedAmount(createDTO.getReceivedAmount());
        }
        if (Objects.nonNull(createDTO.getDueUnreceivedAmount())) {
            project.setDueUnreceivedAmount(createDTO.getDueUnreceivedAmount());
        }
        if (Objects.nonNull(createDTO.getDirectCostAmount())) {
            project.setDirectCostAmount(createDTO.getDirectCostAmount());
        }
        if (Objects.nonNull(createDTO.getLaborCostAmount())) {
            project.setLaborCostAmount(createDTO.getLaborCostAmount());
        }
        if (Objects.nonNull(createDTO.getIndirectAllocationAmount())) {
            project.setIndirectAllocationAmount(createDTO.getIndirectAllocationAmount());
        }
        project.setUpdatedAt(LocalDateTime.now());
        project.setUpdatedBy(currentUser.getUserId());
        project.resetRequestId();
        project.resetVersion();

        DiffJsonData diffJsonData = ServiceUtil.getDiffObjData(existing, project);
        project.getDiffJsonData().put(project.getId(), diffJsonData);
        dataVersionService.save(BDataVersion.updateVersionEty(project.getVersionId(), project.getRequestId(),
                DataVersionEnum.PROJECT_INFO, project.getId(), project, diffJsonData, currentUser));
        updateById(project);

        // 周进展随项目一并落库（导入模板的动态列）
        saveWeeklyProgress(project, createDTO.getWeeklyProgress(), currentUser);

        log.info("项目[{}]已转为在研，项目状态置为推进中，项目代号: {}", project.getId(), project.getProjectNumber());
        return project.getId();
    }

    /**
     * 保存项目周进展
     * <p>以「项目ID + 周期截止日」为唯一标识幂等写入，同周期重复提交只覆盖内容。</p>
     *
     * @param project      项目记录
     * @param weeklyProgress 周进展列表
     * @param currentUser  当前登录用户
     */
    private void saveWeeklyProgress(BProjects project, List<ProjectWeeklyProgressDTO> weeklyProgress,
                                    LoginUserInfo currentUser) {
        if (CollectionUtil.isEmpty(weeklyProgress)) {
            return;
        }
        weeklyProgressService.saveWeeklyProgress(project.getId(), project.getProjectNumber(), weeklyProgress,
                ProjectWeeklyProgressSourceEnum.IMPORT.getCode(), currentUser);
    }

    /**
     * 生成项目代号
     * <p>规则：前缀 + 2 位年份号 + 3 位顺序号；顺序号以自然年为周期，从 001 起按同一分类依次编排。</p>
     * <p>并发场景由 {@code uk_b_projects_project_number} 唯一索引兜底，冲突时提示重试。</p>
     *
     * @param rule 项目类型（编号规则）
     * @return 项目代号，如 XH21015
     */
    private String generateProjectNumber(ProjectCodeRule rule) {
        int year = LocalDate.now().getYear();
        String head = rule.getPrefix() + String.format("%02d", year % 100);
        List<String> numbers = this.lambdaQuery()
                .select(BProjects::getProjectNumber)
                .likeRight(BProjects::getProjectNumber, head)
                .eq(BProjects::getDelFlag, DeleteFlagEnum.NORMAL)
                .list()
                .stream()
                .map(BProjects::getProjectNumber)
                .filter(Objects::nonNull)
                .filter(n -> CODE_PATTERN.matcher(n).matches())
                .toList();

        int max = 0;
        for (String number : numbers) {
            Matcher matcher = CODE_PATTERN.matcher(number);
            if (!matcher.matches()) {
                continue;
            }
            String sequence = number.substring(number.length() - SEQUENCE_LENGTH);
            try {
                max = Math.max(max, Integer.parseInt(sequence));
            } catch (NumberFormatException ignored) {
                // 非法序号忽略
            }
        }
        return rule.build(year, max + 1);
    }


    public Map<String, String> getCardData(BProjects data) {
        Map<String, String> cardData = new HashMap<>();
        cardData.put("project_name", data.getProjectName());
        cardData.put("project_number", data.getProjectNumber());
        cardData.put("project_leader", spaceFusionBasicFeignService.getBasicInfoAll().getInfo().get(data.getProjectLeaderId()).getNickname());
        return cardData;
    }


    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateProject(ProjectUpdateDTO updateDTO,  LoginUserInfo currentUser) {
        log.info("开始更新项目，项目ID: {}, 项目名称: {}", updateDTO.getId(), updateDTO.getProjectName());

        // 检查项目是否存在
        BProjects existingProject = validProcess(updateDTO.getId());

        // 更新项目信息
        BProjects project = BeanUtil.copyProperties(updateDTO, BProjects.class);
        // 项目代号一经生成不可修改，分类变更时保持原编号
        project.setProjectNumber(existingProject.getProjectNumber());
        // 状态不随编辑变更，保持原状态
        project.setProjectStatus(existingProject.getProjectStatus());
        // 未传入的公共字段与在研字段保持原值，避免编辑时被清空
        if (Objects.isNull(updateDTO.getProjectName())) {
            project.setProjectName(existingProject.getProjectName());
        }
        if (Objects.isNull(updateDTO.getProjectCategory())) {
            project.setProjectCategory(existingProject.getProjectCategory());
        }
        if (Objects.isNull(updateDTO.getProductCategory())) {
            project.setProductCategory(existingProject.getProductCategory());
        }
        if (Objects.isNull(updateDTO.getUserName())) {
            project.setUserName(existingProject.getUserName());
        }
        if (Objects.isNull(updateDTO.getProjectLeaderId())) {
            project.setProjectLeaderId(existingProject.getProjectLeaderId());
        }
        if (Objects.isNull(updateDTO.getResponsibleDeptId())) {
            project.setResponsibleDeptId(existingProject.getResponsibleDeptId());
        }
        if (Objects.isNull(updateDTO.getUserInitialDemand())) {
            project.setUserInitialDemand(existingProject.getUserInitialDemand());
        }
        if (Objects.isNull(updateDTO.getProjectType())) {
            project.setProjectType(existingProject.getProjectType());
        }
        if (Objects.isNull(updateDTO.getContractAmount())) {
            project.setContractAmount(existingProject.getContractAmount());
        }
        if (Objects.isNull(updateDTO.getSignedContract())) {
            project.setSignedContract(existingProject.getSignedContract());
        }
        if (Objects.isNull(updateDTO.getDeliveryDate())) {
            project.setDeliveryDate(existingProject.getDeliveryDate());
        }
        if (Objects.isNull(updateDTO.getDirectCostLimit())) {
            project.setDirectCostLimit(existingProject.getDirectCostLimit());
        }
        if (Objects.isNull(updateDTO.getLaborCostLimit())) {
            project.setLaborCostLimit(existingProject.getLaborCostLimit());
        }
        if (Objects.isNull(updateDTO.getIndirectAllocationLimit())) {
            project.setIndirectAllocationLimit(existingProject.getIndirectAllocationLimit());
        }
        if (Objects.isNull(updateDTO.getTargetProfit())) {
            project.setTargetProfit(existingProject.getTargetProfit());
        }
        if (Objects.isNull(updateDTO.getReceivedAmount())) {
            project.setReceivedAmount(existingProject.getReceivedAmount());
        }
        if (Objects.isNull(updateDTO.getDueUnreceivedAmount())) {
            project.setDueUnreceivedAmount(existingProject.getDueUnreceivedAmount());
        }
        if (Objects.isNull(updateDTO.getDirectCostAmount())) {
            project.setDirectCostAmount(existingProject.getDirectCostAmount());
        }
        if (Objects.isNull(updateDTO.getLaborCostAmount())) {
            project.setLaborCostAmount(existingProject.getLaborCostAmount());
        }
        if (Objects.isNull(updateDTO.getIndirectAllocationAmount())) {
            project.setIndirectAllocationAmount(existingProject.getIndirectAllocationAmount());
        }
        if (updateDTO.getProjectCategory() != null
                && updateDTO.getProjectCategory() != existingProject.getProjectCategory()) {
            log.info("项目[{}]项目类型由[{}]变更为[{}]，项目代号保持不变：{}",
                    existingProject.getProjectNumber(),
                    existingProject.getProjectCategory() == null ? null : existingProject.getProjectCategory().getLabel(),
                    updateDTO.getProjectCategory().getLabel(),
                    existingProject.getProjectNumber());
        }
        project.setUpdatedAt(LocalDateTime.now());
        project.setUpdatedBy(currentUser.getUserId());

        project.resetRequestId();
        project.resetVersion();

        DiffJsonData diffJsonData = ServiceUtil.getDiffObjData(existingProject, project);
        project.getDiffJsonData().put(project.getId(), diffJsonData);

        dataVersionService.save(BDataVersion.updateVersionEty(project.getVersionId(), project.getRequestId(), DataVersionEnum.PROJECT_INFO,
                project.getId(), project,diffJsonData, currentUser));

        updateById(project);

        //发起审批
/*        dataProcessService.generateCallBack(DataProcessTypeEnum.PROJECT, OperationTypeEnum.UPDATE
                , currentUser, project.getId(), project.getRequestId(), project, project.getDiffJsonData()
                , getCardData(project), updateDTO.getNodeVos());*/

    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void applyDevelopmentToEstablished(Long projectId, LoginUserInfo currentUser) {
        log.info("开始开拓转立项申请，项目ID: {}", projectId);

        BProjects existingProject = validProcess(projectId);
        if (DeleteFlagEnum.REMOVE.equals(existingProject.getDelFlag())) {
            throw new InvalidParamException("项目已删除，不可申请转立项：" + projectId);
        }
        if (!ProjectTypeEnum.DEVELOPMENT.equals(existingProject.getProjectType())) {
            String currentType = Objects.isNull(existingProject.getProjectType())
                    ? "未设置" : existingProject.getProjectType().getLabel();
            throw new InvalidParamException("仅开拓项目可申请转立项，当前项目状态类型：" + currentType);
        }

        // 当前未接入新审批流：提交即完成转换，项目状态类型由开拓项目变更为立项项目
        BProjects project = BeanUtil.copyProperties(existingProject, BProjects.class);
        project.setProjectType(ProjectTypeEnum.ESTABLISHED);
        project.setUpdatedAt(LocalDateTime.now());
        project.setUpdatedBy(currentUser.getUserId());

        project.resetRequestId();
        project.resetVersion();

        DiffJsonData diffJsonData = ServiceUtil.getDiffObjData(existingProject, project);
        project.getDiffJsonData().put(project.getId(), diffJsonData);

        dataVersionService.save(BDataVersion.updateVersionEty(project.getVersionId(), project.getRequestId(),
                DataVersionEnum.PROJECT_INFO, project.getId(), project, diffJsonData, currentUser));

        updateById(project);

        log.info("开拓转立项完成，项目ID: {}, 项目代号: {}", project.getId(), project.getProjectNumber());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void closeProject(ProjectCloseDTO closeDTO, LoginUserInfo currentUser) {
        ProjectStatusEnum closeType = closeDTO.getCloseType();
        if (!ProjectStatusEnum.ORDER_TRANSFERRED.equals(closeType)
                && !ProjectStatusEnum.CLOSED.equals(closeType)) {
            throw new InvalidParamException("关闭类型仅支持：2-转订单、3-关闭");
        }

        BProjects existingProject = validProcess(closeDTO.getProjectId());
        if (DeleteFlagEnum.REMOVE.equals(existingProject.getDelFlag())) {
            throw new InvalidParamException("项目已删除，不可关闭：" + closeDTO.getProjectId());
        }
        if (!ProjectStatusEnum.IN_PROGRESS.equals(existingProject.getProjectStatus())) {
            String currentStatus = Objects.isNull(existingProject.getProjectStatus())
                    ? "未设置" : existingProject.getProjectStatus().getLabel();
            throw new InvalidParamException("项目当前状态为「" + currentStatus + "」，无需关闭");
        }

        // 转订单金额：仅「转订单」必填，「关闭」沿用原值（通常为空）
        BigDecimal orderAmount = existingProject.getOrderAmount();
        if (ProjectStatusEnum.ORDER_TRANSFERRED.equals(closeType)) {
            BigDecimal transferAmount = closeDTO.getTransferAmount();
            if (Objects.isNull(transferAmount)) {
                throw new InvalidParamException("转订单金额不能为空");
            }
            if (transferAmount.compareTo(BigDecimal.ZERO) < 0) {
                throw new InvalidParamException("转订单金额不能小于0");
            }
            orderAmount = transferAmount;
        }

        BProjects project = BeanUtil.copyProperties(existingProject, BProjects.class);
        project.setProjectStatus(closeType);
        project.setOrderAmount(orderAmount);
        project.setUpdatedAt(LocalDateTime.now());
        project.setUpdatedBy(currentUser.getUserId());

        project.resetRequestId();
        project.resetVersion();

        DiffJsonData diffJsonData = ServiceUtil.getDiffObjData(existingProject, project);
        project.getDiffJsonData().put(project.getId(), diffJsonData);

        dataVersionService.save(BDataVersion.updateVersionEty(project.getVersionId(), project.getRequestId(),
                DataVersionEnum.PROJECT_INFO, project.getId(), project, diffJsonData, currentUser));

        updateById(project);

        log.info("项目关闭完成，项目ID: {}, 项目代号: {}, 关闭类型: {}, 转订单金额: {}",
                project.getId(), project.getProjectNumber(), closeType.getLabel(), orderAmount);
    }

    @Override
    public Page<ProjectPageVO> listPage(ProjectPageQueryDTO queryDTO) {
        Page<ProjectPageVO> page = projectsMapper.listPage(queryDTO);
        if (CollectionUtil.isNotEmpty(page.getRecords())) {
            Map<Long, UserBasicInfoVo> userMap = getUserMap();
            Map<Long, String> deptMap = getDeptMap();
            page.getRecords().forEach(vo -> {
                UserBasicInfoVo leader = userMap.get(vo.getProjectLeaderId());
                if (Objects.nonNull(leader)) {
                    vo.setProjectLeaderName(leader.getNickname());
                }
                vo.setResponsibleDeptName(deptMap.get(vo.getResponsibleDeptId()));
            });
            // 已收款 / 到期未收款：按合同节点与收款单实时聚合回填（单次查询，无 N+1）
            fillProjectAmount(page.getRecords());
        }
        return page;
    }

    /**
     * 回填项目的「已收款」与「到期未收款」
     * <p>
     * 口径：
     * <ul>
     *     <li>已收款：节点收款单中「已确认」（confirm_status = 'CONFIRMED'）的单据金额合计；</li>
     *     <li>到期未收款：计划时间已到的收款合同节点，取「节点金额 − 该节点已确认收款额」的净额（下限 0）。</li>
     * </ul>
     * <p>
     * 聚合结果覆盖当页全部项目，无业务数据的项目金额为 0；
     * 直接成本支出 / 人工支出 / 间接分摊支出暂无取数口径，本期保持为空。
     * </p>
     *
     * @param records 项目分页记录
     */
    private void fillProjectAmount(List<ProjectPageVO> records) {
        List<Long> projectIds = records.stream()
                .map(ProjectPageVO::getId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        if (CollectionUtil.isEmpty(projectIds)) {
            return;
        }
        List<ProjectAmountBO> amountList = projectsMapper.sumProjectAmount(projectIds, LocalDate.now());
        if (CollectionUtil.isEmpty(amountList)) {
            return;
        }
        Map<Long, ProjectAmountBO> amountMap = amountList.stream()
                .filter(item -> Objects.nonNull(item.getProjectId()))
                .collect(Collectors.toMap(ProjectAmountBO::getProjectId, item -> item, (a, b) -> a));
        records.forEach(vo -> {
            ProjectAmountBO amount = amountMap.get(vo.getId());
            if (Objects.nonNull(amount)) {
                vo.setReceivedAmount(amount.getReceivedAmount());
                vo.setDueUnreceivedAmount(amount.getDueUnreceivedAmount());
            }
            // 直接成本支出 / 人工支出 / 间接分摊支出暂无取数口径，本期返回空
            vo.setDirectCostAmount(null);
            vo.setLaborCostAmount(null);
            vo.setIndirectAllocationAmount(null);
        });
    }

    @Override
    public ProjectVO getDetail(Long projectId) {
        BProjects project = this.getById(projectId);
        if (Objects.isNull(project) || DeleteFlagEnum.REMOVE.equals(project.getDelFlag())) {
            throw new InvalidParamException("ID不存在" + projectId);
        }
        ProjectVO vo = BeanUtil.copyProperties(project, ProjectVO.class);

        // 人员姓名回填
        Map<Long, UserBasicInfoVo> userMap = getUserMap();
        if (CollectionUtil.isNotEmpty(userMap)) {
            UserBasicInfoVo leader = userMap.get(project.getProjectLeaderId());
            if (Objects.nonNull(leader)) {
                vo.setProjectLeaderName(leader.getNickname());
            }
            UserBasicInfoVo creator = userMap.get(project.getCreatedBy());
            if (Objects.nonNull(creator)) {
                vo.setCreatedByName(creator.getNickname());
            }
            UserBasicInfoVo updater = userMap.get(project.getUpdatedBy());
            if (Objects.nonNull(updater)) {
                vo.setUpdatedByName(updater.getNickname());
            }
        }
        // 责任部门名称回填
        vo.setResponsibleDeptName(getDeptMap().get(project.getResponsibleDeptId()));
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteProject(RemoveProcessDTO removeProcessDTO, LoginUserInfo currentUser) {
        log.info("开始删除项目，项目ID: {}", removeProcessDTO.getDataId());

        // 检查项目是否存在
        BProjects project = validProcess(removeProcessDTO.getDataId());

        project.resetVersion();
        project.setDelFlag(DeleteFlagEnum.REMOVE);
        project.getDiffJsonData().put(project.getId(), DiffJsonData.makeDelete());

        updateById(project);

        dataVersionService.save(BDataVersion.removeVersionEntity(project.getVersionId(), project.getRequestId(), DataVersionEnum.PROJECT_INFO,
                project.getId(), project, currentUser));

        // 5. 审批流回调（按需，如果有的话），类似 create
        /*dataProcessService.generateCallBack(
                DataProcessTypeEnum.REVENUE_SCHEME,
                OperationTypeEnum.DELETE,
                currentUser,
                project.getId(),
                project.getRequestId(),
                project,
                project.getDiffJsonData(),
                getCardData(project),
                removeProcessDTO.getNodeVos()
        );*/
    }

    @Override
    public Map<Long, String> getProjects(Boolean isAll, Set<Long> projectIds) {
       return lambdaQuery().select(BProjects::getId,BProjects::getProjectNumber)
               .in(CollectionUtil.isNotEmpty(projectIds), BProjects::getId, projectIds)
                .eq(!isAll,BProjects::getDelFlag,DeleteFlagEnum.NORMAL)
                .orderByDesc(BProjects::getProjectNumber).list().stream().collect(Collectors.toMap(BProjects::getId, BProjects::getProjectNumber));

    }

    /**
     * 项目下拉选项列表
     * <p>label=项目名称，value=项目ID，key=项目代号；已删除项目不返回。</p>
     */
    @Override
    public List<VueSelectVO> options() {
        return this.lambdaQuery()
                .select(BProjects::getId, BProjects::getProjectName, BProjects::getProjectNumber)
                .eq(BProjects::getDelFlag, DeleteFlagEnum.NORMAL)
                .orderByDesc(BProjects::getId)
                .list()
                .stream()
                .map(item -> VueSelectVO.makeVo(item.getProjectName(), item.getId(), item.getProjectNumber()))
                .collect(Collectors.toList());
    }

    public BProjects validProcess(Long dataId) {
        BProjects cacheData = this.getById(dataId);
        if (Objects.isNull(cacheData)) {
            throw new InvalidParamException("ID不存在" + dataId);
        }
//        dataProcessService.validProcess(cacheData.getRequestId());
        return cacheData;
    }

    /**
     * 获取人员基础信息，失败时降级为空集合（不影响项目详情主数据返回）
     */
    private Map<Long, UserBasicInfoVo> getUserMap() {
        try {
            Map<Long, UserBasicInfoVo> infoMap = spaceFusionBasicFeignService.getBasicInfoAll().getInfo();
            return Objects.isNull(infoMap) ? Collections.emptyMap() : infoMap;
        } catch (Exception e) {
            log.warn("获取人员基础信息失败，详情页人员姓名降级处理", e);
            return Collections.emptyMap();
        }
    }

    /**
     * 获取部门名称映射，失败时降级为空集合（不影响项目主数据返回）
     */
    private Map<Long, String> getDeptMap() {
        try {
            Map<Long, String> deptMap = spaceFusionBasicFeignService.nameMapped().getInfo();
            return Objects.isNull(deptMap) ? Collections.emptyMap() : deptMap;
        } catch (Exception e) {
            log.warn("获取部门基础信息失败，责任部门名称降级处理", e);
            return Collections.emptyMap();
        }
    }
}
