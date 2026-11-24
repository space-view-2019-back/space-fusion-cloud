package com.sf.biz.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.biz.model.bo.DiffJsonData;
import com.sf.biz.model.dto.process.RemoveProcessDTO;
import com.sf.biz.model.dto.budget.SchemeCreateDTO;
import com.sf.biz.model.dto.budget.SchemeQueryDTO;
import com.sf.biz.model.dto.budget.SchemeUpdateDTO;
import com.sf.biz.model.entity.*;
import com.sf.biz.dao.mapper.BBudgetSchemeMapper;
import com.sf.biz.model.enums.DataProcessTypeEnum;
import com.sf.biz.model.enums.DataVersionEnum;
import com.sf.biz.model.enums.OperationTypeEnum;
import com.sf.biz.model.vo.budget.SchemeQueryVO;
import com.sf.biz.service.IBBudgetConfigService;
import com.sf.biz.service.IBBudgetSchemeItemService;
import com.sf.biz.service.IBBudgetSchemeService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sf.biz.service.IBBudgetTemplateService;
import com.sf.biz.service.IBDataVersionService;
import com.sf.biz.service.IBProjectsService;
import com.sf.biz.service.IRDataProcessService;
import com.sf.biz.util.BudgetSchemeItemParser;
import com.sf.biz.util.ServiceUtil;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.user.LoginUserInfo;
import com.sf.core.model.enums.DeleteFlagEnum;
import com.sf.core.utils.StrUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

/**
 * <p>
 *  服务实现类
 * </p>
 *
 * @author Wh
 * @since 2025-11-20
 */
@Slf4j
@Service
public class BBudgetSchemeServiceImpl extends ServiceImpl<BBudgetSchemeMapper, BBudgetScheme> implements IBBudgetSchemeService {

    @Autowired
    private BBudgetSchemeMapper budgetSchemeMapper;

    @Autowired
    private IBProjectsService projectsService;

    @Autowired
    private IBDataVersionService dataVersionService;

    @Autowired
    private IRDataProcessService dataProcessService;

    @Autowired
    private IBBudgetTemplateService budgetTemplateService;

    @Autowired
    private IBBudgetConfigService budgetConfigService;

    @Autowired
    private IBBudgetSchemeItemService budgetSchemeItemService;

    private static final int DEFAULT_DATA_SCOPE = 1;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(SchemeCreateDTO createDTO, LoginUserInfo currentUser) {
        if (ObjectUtil.isNull(createDTO.getProjectId())) {
            throw new InvalidParamException("项目ID异常");
        }
        if (ObjectUtil.isNull(budgetTemplateService.getById(createDTO.getBudgetTemplateId()))) {
            throw new InvalidParamException("预算模板不存在");
        }
        int budgetYear = ObjectUtil.isNull(createDTO.getBudgetYear())
                ? LocalDate.now().getYear() : createDTO.getBudgetYear();
        long sameYearCount = this.lambdaQuery()
                .eq(BBudgetScheme::getProjectId, createDTO.getProjectId())
                .eq(BBudgetScheme::getBudgetYear, budgetYear)
                .eq(BBudgetScheme::getDelFlag, DeleteFlagEnum.NORMAL)
                .count();
        if (sameYearCount > 0) {
            throw new InvalidParamException(String.format("该项目 %s 年度已存在预算单，请直接编辑", budgetYear));
        }

        List<BDataVersion> versionList = new ArrayList<>();
        log.info("开始收款计划：{}，创建人：{}", createDTO.getSchemeName(), currentUser.getUsername());
        // 1. 创建合同主记录
        BBudgetScheme saveData = BeanUtil.copyProperties(createDTO, BBudgetScheme.class);
        saveData.setBudgetYear(budgetYear);
        saveData.setDataScope(DEFAULT_DATA_SCOPE);
        // 设置创建人和更新人
        saveData.pushCreatedInfo(currentUser.getUserId());

        saveData.setRequestId(IdUtil.getSnowflakeNextId());
        saveData.resetRequestId();
        saveData.resetVersion();
        saveData.setId(IdUtil.getSnowflakeNextId());

        DiffJsonData diffJsonData = ServiceUtil.getDiffObjData(null, saveData);
        versionList.add(BDataVersion.createVersionEty(saveData.getVersionId(), saveData.getRequestId(), DataVersionEnum.BUDGET_SCHEME,
                saveData.getId(), saveData, currentUser));

        saveData.getDiffJsonData().put(saveData.getId(), diffJsonData);

        this.save(saveData);
        log.info("合同主记录创建成功，合同ID：{}", saveData.getId());

        dataVersionService.saveBatch(versionList);
        syncSchemeItems(saveData, currentUser.getUserId());

        //发起审批
/*        dataProcessService.generateCallBack(DataProcessTypeEnum.BUDGET_SCHEME, OperationTypeEnum.CREATE
                , currentUser, saveData.getId(), saveData.getRequestId(), saveData, saveData.getDiffJsonData()
                , getCardData(saveData), createDTO.getNodeVos());*/

        return saveData.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long updateScheme(SchemeUpdateDTO createDTO, LoginUserInfo loginInfo) {
        // 1. 校验主记录是否存在
        BBudgetScheme cacheData = validProcess(createDTO.getId());
        BBudgetScheme revenueScheme = BeanUtil.copyProperties(createDTO, BBudgetScheme.class);
        DiffJsonData diffJsonData = ServiceUtil.getDiffObjData(cacheData, revenueScheme);
        if (ObjectUtil.equals(OperationTypeEnum.NORMAL, diffJsonData.getOperationType())) {
            throw new InvalidParamException("数据未改动过，禁止发起审批");
        }
        Integer originYear = cacheData.getBudgetYear();
        Integer originScope = cacheData.getDataScope();
        ServiceUtil.mergeCopyProperties(createDTO,cacheData);
        List<BDataVersion> versionList = new ArrayList<>();
        cacheData.setUpdatedAt(LocalDateTime.now());
        cacheData.setUpdatedBy(loginInfo.getUserId());
        // 年度与口径不允许通过编辑变更，否则会破坏「项目+年度」唯一
        cacheData.setBudgetYear(ObjectUtil.isNotNull(originYear) ? originYear
                : (ObjectUtil.isNull(createDTO.getBudgetYear()) ? LocalDate.now().getYear() : createDTO.getBudgetYear()));
        cacheData.setDataScope(ObjectUtil.isNotNull(originScope) ? originScope : DEFAULT_DATA_SCOPE);
        cacheData.resetRequestId();
        cacheData.resetVersion();
        this.updateById(cacheData);
        cacheData.getDiffJsonData().put(cacheData.getId(), diffJsonData);
        versionList.add(BDataVersion.updateVersionEty(cacheData.getVersionId(), cacheData.getRequestId(), DataVersionEnum.BUDGET_SCHEME,
                cacheData.getId(), cacheData, diffJsonData, loginInfo));
        dataVersionService.saveBatch(versionList);
        syncSchemeItems(cacheData, loginInfo.getUserId());

        // 5. 审批流回调（按需，如果有的话），类似 create
/*        dataProcessService.generateCallBack(
                DataProcessTypeEnum.BUDGET_SCHEME,
                OperationTypeEnum.UPDATE,
                loginInfo,
                cacheData.getId(),
                cacheData.getRequestId(),
                cacheData,
                cacheData.getDiffJsonData(),
                getCardData(cacheData),
                createDTO.getNodeVos()
        );*/
        return cacheData.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void removeScheme(RemoveProcessDTO removeProcessDTO, LoginUserInfo loginInfo) {
        BBudgetScheme revenueScheme = validProcess(removeProcessDTO.getDataId());

        List<BDataVersion> versionList = new ArrayList<>();
        revenueScheme.getDiffJsonData().put(revenueScheme.getId(), DiffJsonData.makeDelete());
        revenueScheme.resetVersion();
        revenueScheme.resetRequestId();
        versionList.add(BDataVersion.removeVersionEntity(revenueScheme.getVersionId(), revenueScheme.getRequestId(), DataVersionEnum.BUDGET_SCHEME,
                revenueScheme.getId(), revenueScheme, loginInfo));

        dataVersionService.saveBatch(versionList);
        budgetSchemeItemService.remove(Wrappers.<BBudgetSchemeItem>lambdaQuery()
                .eq(BBudgetSchemeItem::getSchemeId, revenueScheme.getId()));
        revenueScheme.setDelFlag(DeleteFlagEnum.REMOVE);
        revenueScheme.resetRequestId();
        // 5. 审批流回调（按需，如果有的话），类似 create
       /* dataProcessService.generateCallBack(
                DataProcessTypeEnum.BUDGET_SCHEME,
                OperationTypeEnum.DELETE,
                loginInfo,
                revenueScheme.getId(),
                revenueScheme.getRequestId(),
                revenueScheme,
                revenueScheme.getDiffJsonData(),
                getCardData(revenueScheme),
                removeProcessDTO.getNodeVos()
        );*/
        updateById(revenueScheme);
    }

    @Override
    public Page<SchemeQueryVO> listPage(SchemeQueryDTO queryDTO) {
        return budgetSchemeMapper.listPage(queryDTO);
    }

    /**
     * 将手工保存的整表 JSON 还原为明细行
     * <p>只对配置了 projectType 的新模板生效；老模板 JSON 结构不同，不做还原，避免误写。</p>
     *
     * @param scheme 预算单
     * @param userId 当前用户
     */
    private void syncSchemeItems(BBudgetScheme scheme, Long userId) {
        if (scheme == null || scheme.getBudgetTemplateId() == null || StrUtil.isBlank(scheme.getSchemeJson())) {
            return;
        }
        BBudgetTemplate template = budgetTemplateService.getById(scheme.getBudgetTemplateId());
        if (ObjectUtil.isNull(template)) {
            return;
        }
        List<BBudgetConfig> configs = budgetConfigService.lambdaQuery()
                .eq(BBudgetConfig::getBudgetTemplateId, scheme.getBudgetTemplateId())
                .list();
        List<BBudgetSchemeItem> items = BudgetSchemeItemParser.parse(scheme, configs, userId);
        budgetSchemeItemService.remove(Wrappers.<BBudgetSchemeItem>lambdaQuery()
                .eq(BBudgetSchemeItem::getSchemeId, scheme.getId()));
        if (!items.isEmpty()) {
            budgetSchemeItemService.saveBatch(items);
        }
    }

    public Map<String, String> getCardData(BBudgetScheme revenueScheme) {
        Map<String, String> cardData = new HashMap<>();
        BBudgetTemplate template = budgetTemplateService.getById(revenueScheme.getBudgetTemplateId());
        cardData.put("budget_type", ObjectUtil.isNull(template) ? "" : template.getName());
        cardData.put("scheme_name", revenueScheme.getSchemeName());
        return cardData;
    }

    public BBudgetScheme validProcess(Long dataId) {
        BBudgetScheme cacheData = this.getById(dataId);
        if (Objects.isNull(cacheData)) {
            throw new InvalidParamException("收入计划不存在");
        }
//        dataProcessService.validProcess(cacheData.getRequestId());
        return cacheData;
    }
}
