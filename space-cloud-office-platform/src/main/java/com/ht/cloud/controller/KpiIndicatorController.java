package com.ht.cloud.controller;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.enums.ExamProcessNodeEnum;
import com.ht.cloud.enums.KpiExaminePlanStatusEnum;
import com.ht.cloud.enums.KpiVersionTypeEnum;
import com.ht.cloud.model.dto.kpi.*;
import com.ht.cloud.model.entity.*;
import com.ht.cloud.model.vo.kpi.KpiIndicatorTemplatePageVo;
import com.ht.cloud.service.*;
import com.ht.cloud.service.feign.SpaceFusionBasicFeignService;
import com.sf.core.annotation.SatPermission;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.enums.DeleteFlagEnum;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import com.sf.core.utils.EntityValidateUtil;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;

/**
 * KPI绩效考核
 */
@Slf4j
@RestController
@RequestMapping("/kpiInd")
@SatPermission(apiDesc = "KPI绩效考核")
public class KpiIndicatorController {

    @Autowired
    private IBKpiIndicatorService kpiIndicatorService;

    @Autowired
    private IBKpiIndicatorTemplateService kpiIndicatorTemplateService;

    @Autowired
    private IBKpiExaminePlanService kpiExaminePlanService;

    @Autowired
    private IBKpiExamineRangeService kpiExamineRangeService;

    @Autowired
    private IBKpiExamineProcessService kpiExamineProcessService;

    @Autowired
    private IDCustomDictService customDictService   ;

    @Autowired
    private SpaceFusionBasicFeignService spaceFusionBasicFeignService;

    @Autowired
    private IBLevelDictService levelDictService;

    /**
     * 文件远程上传
     *
     * @param systemId
     * @param file
     * @return
     */
    @PostMapping("/addRemoteFile")
    @SatPermission(apiDesc = "远程文件上传")
    public CommonResponse<String> addFile(
            @RequestParam Long systemId,
            @RequestParam MultipartFile file) {
        //这里后面要根据系统部署在不同位置，要进行不同的存储

        return CommonResponse.success();
    }


    /**
     * KPI考核指标添加
     *
     * @param kpiIndicatorDTO KPI指标数据
     * @return 添加结果
     */
    @SatPermission(apiDesc = "KPI考核指标添加")
    @PostMapping("/save")
    public CommonResponse<Long> save(@RequestBody @Valid KpiIndicatorDTO kpiIndicatorDTO) {
        log.info("添加KPI考核指标: {}", kpiIndicatorDTO);
        kpiIndicatorService.saveKpiIndicator(kpiIndicatorDTO);
        return CommonResponse.success();
    }

    /**
     * KPI考核指标删除
     *
     * @param id KPI指标ID
     * @return 删除结果
     */
    @SatPermission(apiDesc = "KPI考核指标删除")
    @PostMapping("/remove")
    public CommonResponse<Boolean> remove(@RequestParam Long id) {
        log.info("删除KPI考核指标, ID: {}", id);
        // 先查询
        BKpiIndicator indicator = kpiIndicatorService.lambdaQuery().eq(BKpiIndicator::getId, id).eq(BKpiIndicator::getDelFlag, DeleteFlagEnum.NORMAL).one();
        if (indicator == null) {
            log.error("KPI考核指标不存在, ID: {}", id);
            return CommonResponse.error("KPI考核指标不存在");
        }
        // 复制的数据不能被删除
        if (KpiVersionTypeEnum.COPY.equals(indicator.getVersionType())) {
            log.error("KPI考核指标不能被删除, ID: {}", id);
            return CommonResponse.error("系统复制的KPI考核指标不能被删除");
        }
        // 执行删除操作
        boolean result = kpiIndicatorService.lambdaUpdate()
                .eq(BKpiIndicator::getId, id)
                .set(BKpiIndicator::getDelFlag, DeleteFlagEnum.REMOVE)
                .update();
        if (result) {
            log.info("KPI考核指标删除成功, ID: {}", id);
            return CommonResponse.success();
        } else {
            log.error("KPI考核指标删除失败, ID: {}", id);
            return CommonResponse.error("删除失败");
        }
    }

    /**
     * KPI考核指标禁/启用
     *
     * @param statusDTO 状态变更数据
     * @return 操作结果
     */
    @SatPermission(apiDesc = "KPI考核指标禁/启用")
    @PostMapping("/changeStatus")
    public CommonResponse<Boolean> changeStatus(@RequestBody @Valid KpiIndicatorStatusDTO statusDTO) {
        log.info("变更KPI考核指标状态: {}", statusDTO);
        boolean result = kpiIndicatorService.changeIndicatorStatus(statusDTO);
        if (result) {
            return CommonResponse.success(true);
        } else {
            return CommonResponse.error("变更失败，指标可能不存在");
        }
    }

    /**
     * 分页查询KPI考核指标
     *
     * @param queryDto 查询条件，包含分页参数和筛选条件
     * @return 分页KPI考核指标列表
     */
    @SatPermission(apiDesc = "KPI考核指标分页查询")
    @PostMapping("/listPage")
    public CommonResponse<Page<BKpiIndicator>> listPage(@RequestBody @Valid QueryKpiIndicatorDTO queryDto) {
        log.info("分页查询KPI考核指标: {}", queryDto);
        boolean isCommonUser = SpaceFusionStpUtil.isCommonUser();
        if(isCommonUser){
            queryDto.setUserId(SpaceFusionStpUtil.getLoginId());
        }else {
            queryDto.setUserId(null);
        }
        Page<BKpiIndicator> dataPage = kpiIndicatorService.listPage(queryDto);
        Map<Long, String> deptNameMap = spaceFusionBasicFeignService.nameMapped().getInfo();
        dataPage.getRecords().forEach(data -> {
            data.setDeptList(
                JacksonUtil.jsonToList(data.getDeptIds(),Long.class).stream().map(deptNameMap::get).toList()
            );
        });
        return CommonResponse.success(dataPage);
    }


    /**
     * KPI考核模板添加
     *
     * @param kpiIndicatorDTO KPI指标数据
     * @return 添加结果
     */
    @SatPermission(apiDesc = "KPI考核模板添加")
    @PostMapping("/saveTemplate")
    public CommonResponse<Long> saveTemplate(@RequestBody @Valid KpiIndicatorTemplateDTO kpiIndicatorDTO) {

        kpiIndicatorDTO.setUserId(SpaceFusionStpUtil.getLoginId());

        log.info("KPI考核模板添加: {}", kpiIndicatorDTO);
        if(kpiIndicatorDTO.getWeightList().size() > 1){
            if(kpiIndicatorDTO.isIndicatorWeightMustBe100() && kpiIndicatorDTO.isPerCategoryWeightMustBe100()){
                return CommonResponse.error("不允许【所有指标权重之和为100%】和【每个分类下指标权重之和为100%】同时勾选");
            }
        }

        /*这里避免错误数据传入*/
        if(kpiIndicatorDTO.isCategoryWeightMustBe100() || kpiIndicatorDTO.isPerCategoryWeightMustBe100()){
            kpiIndicatorDTO.setCategoryWeight(true);
        }
        if(kpiIndicatorDTO.isIndicatorWeightMustBe100()){
            kpiIndicatorDTO.setIndicatorWeight(true);
        }
        /*
         * 这里进行数据校验
         * 计分方式一共有4种：
         * 0.Sum(指标分数) 【默认】
         * 1.Sum(指标分数*指标权重)，选择指标权重设置【显示】
         * 2.Sum(指标分数*指标所在分类权重)，选择指标分类权重设置【显示】
         * 3.Sum(指标分数*指标权重*指标所在分类权重)，选择指标分类权重设置【显示】
         */
        switch (kpiIndicatorDTO.getScoringMethod()){
            case INDEX_WEIGHTED_SUM -> {
                if (!kpiIndicatorDTO.isIndicatorWeight()) {
                    return CommonResponse.error("当前计分方式需要启用【指标权重设置】");
                }
            }
            case CATEGORY_WEIGHTED_SUM -> {
                if (!kpiIndicatorDTO.isCategoryWeight()) {
                    return CommonResponse.error("当前计分方式需要启用【指标分类权重设置】");
                }
            }
            case FULL_WEIGHTED_SUM -> {
                if (!kpiIndicatorDTO.isIndicatorWeight() || !kpiIndicatorDTO.isCategoryWeight()) {
                    return CommonResponse.error("当前计分方式需要启用【指标分类权重设置】");
                }
            }
        }

        EntityValidateUtil.valid(kpiIndicatorDTO.getWeightList());
        kpiIndicatorDTO.getWeightList().forEach(weight -> EntityValidateUtil.valid(weight.getDetailList()));

        // 校验分类和指标
        kpiIndicatorDTO.validateCategory();

        // 校验传入id
        List<KpiIndicatorTemplateWeightDTO> allCategoryList = kpiIndicatorDTO.getWeightList();
        List<KpiIndicatorTemplateWeightDTO> allWeightList = new ArrayList<>();
        if(CollectionUtil.isNotEmpty(allCategoryList)){
            List<Long> allLevelDictIdList = allCategoryList.stream().map(KpiIndicatorTemplateWeightDTO::getRefId).distinct().toList();
            List<BLevelDict> levelDictList = levelDictService.lambdaQuery().in(BLevelDict::getId, allLevelDictIdList).list();
            // 数量不一致则返回错误
            if(levelDictList.size() != allLevelDictIdList.size()){
                // 获取没有的id
                List<Long> errorIdList = allLevelDictIdList.stream().filter(id -> !levelDictList.stream().map(BLevelDict::getId).toList().contains(id)).toList();
                log.error("模板中分类id传入错误，不存在的id：{}", CollectionUtil.join(errorIdList, ","));
                return CommonResponse.error("模板中分类id传入错误，请检查");
            }
            allCategoryList.forEach(weight -> {
                // id不能等于refId
                if(Objects.nonNull(weight.getId()) && weight.getId().equals(weight.getRefId())){
                    throw new InvalidParamException("模板中分类id不能等于refId，请联系管理员！");
                }
                if(CollectionUtil.isNotEmpty(weight.getDetailList())){
                    allWeightList.addAll(weight.getDetailList());
                }
            });
        }
        if(CollectionUtil.isNotEmpty(allWeightList)){
            allWeightList.forEach(weight -> {
                if(Objects.nonNull(weight.getId()) && weight.getId().equals(weight.getRefId())){
                    throw new InvalidParamException("模板中指标id不能等于指标refId，请联系管理员！");
                }
            });
            List<Long> allWeightIdList = allWeightList.stream().map(KpiIndicatorTemplateWeightDTO::getRefId).distinct().toList();
            List<BKpiIndicator> kpiIndicatorList = kpiIndicatorService.lambdaQuery().in(BKpiIndicator::getId, allWeightIdList).list();
            // 数量不一致则返回错误
            if(kpiIndicatorList.size() != allWeightIdList.size()){
                // 获取没有的id
                List<Long> errorIdList = allWeightIdList.stream().filter(id -> !kpiIndicatorList.stream().map(BKpiIndicator::getId).toList().contains(id)).toList();
                log.error("模板中指标id传入错误，不存在的id：{}", CollectionUtil.join(errorIdList, ","));
                throw new InvalidParamException("模板中指标id传入错误，不存在的id：" + CollectionUtil.join(errorIdList, ","));
            }
            kpiIndicatorList.forEach(indicator -> {
                if(indicator.getDelFlag().equals(DeleteFlagEnum.REMOVE)){
                    throw new InvalidParamException("模板中指标id传入错误，已删除的指标id：" + indicator.getId());
                }
                // 不能是复制的
                if(indicator.getVersionType().equals(KpiVersionTypeEnum.COPY)){
                    throw new InvalidParamException("模板中指标id传入错误，复制的指标id：" + indicator.getId());
                }
            });
        }

        if(kpiIndicatorDTO.isIndicatorWeightMustBe100()){
            AtomicReference<Double> indicatorWeightAtomicReference = new AtomicReference<>(0.0);
            kpiIndicatorDTO.getWeightList().forEach(weight -> {
                double categoryWeightSum =  weight.getDetailList().stream().mapToDouble(KpiIndicatorTemplateWeightDTO::getWeight).sum();
                indicatorWeightAtomicReference.set(indicatorWeightAtomicReference.get()+categoryWeightSum);
            });
            if(indicatorWeightAtomicReference.get() != 100.0){
                return CommonResponse.error("【指标权重】之和应为100，当前:"+indicatorWeightAtomicReference.get());
            }
        }

        if(kpiIndicatorDTO.isCategoryWeightMustBe100()){
          double categoryWeightSum =  kpiIndicatorDTO.getWeightList().stream().mapToDouble(KpiIndicatorTemplateWeightDTO::getWeight).sum();
          if(categoryWeightSum != 100.0){
              return CommonResponse.error("【所有分类权重】之和应为100，当前:"+categoryWeightSum);
          }
        }

        if(kpiIndicatorDTO.isPerCategoryWeightMustBe100()){
            kpiIndicatorDTO.getWeightList().forEach(weight -> {
                double categoryWeightSum =  weight.getDetailList().stream().mapToDouble(KpiIndicatorTemplateWeightDTO::getWeight).sum();
                if(categoryWeightSum != 100.0){
                    throw new InvalidParamException("【所有分类权重】之和应为100，当前:"+categoryWeightSum);
                }
            });
        }

        //找到需要删除的分类做物理删除
        List<Long> removesCategoryIds =  kpiIndicatorDTO.getWeightList().stream().filter(item-> ObjectUtil.isNotNull(item.getId()) &&  DeleteFlagEnum.REMOVE.equals(item.getDelFlag()))
                .map(KpiIndicatorTemplateWeightDTO::getId).toList();
        //找到需要删除的指标做物理删除
        List<Long> removesIndicatorIds =  new ArrayList<>();
        kpiIndicatorDTO.getWeightList().forEach(weight -> {
            List<Long> removesIds  = weight.getDetailList().stream().filter(item-> ObjectUtil.isNotNull(item.getId()) &&  DeleteFlagEnum.REMOVE.equals(item.getDelFlag()))
                    .map(KpiIndicatorTemplateWeightDTO::getId).toList();
            if(CollectionUtil.isNotEmpty(removesIds)){
                removesIndicatorIds.addAll(removesIds);
            }
        });
        kpiIndicatorTemplateService.saveTemplate(kpiIndicatorDTO,removesCategoryIds,removesIndicatorIds);
        return CommonResponse.success();
    }


    /**
     * KPI考核模板删除
     *
     * @param id KPI指标模板ID
     * @return 删除结果
     */
    @SatPermission(apiDesc = "KPI考核模板删除")
    @GetMapping("/removeTemplate")
    public CommonResponse<?> removeTemplate(@RequestParam Long id) {
        // 查询是否存在
        BKpiIndicatorTemplate kpiIndicatorTemplate = kpiIndicatorTemplateService.lambdaQuery().eq(BKpiIndicatorTemplate::getId, id).eq(BKpiIndicatorTemplate::getDelFlag, DeleteFlagEnum.NORMAL).one();
        if(kpiIndicatorTemplate == null){
            return CommonResponse.error("KPI考核模板不存在！");
        }
        // 如果是复制的模板，则不能删除
        if(KpiVersionTypeEnum.COPY.equals(kpiIndicatorTemplate.getVersionType())){
            return CommonResponse.error("系统复制的KPI考核模板不能删除！");
        }
        return kpiIndicatorTemplateService.deleteData(id);
    }

    /**
     * KPI考核模板分页查询
     */
    @SatPermission(apiDesc = "KPI考核模板分页查询")
    @PostMapping("/listIndicatorTemplatePage")
    public CommonResponse<Page<KpiIndicatorTemplatePageVo>> listIndicatorTemplatePage(@RequestBody @Valid QueryKpiIndicatorTemplateDTO queryDto) {
        boolean isCommonUser = SpaceFusionStpUtil.isCommonUser();
        if(isCommonUser){
            queryDto.setUserId(SpaceFusionStpUtil.getLoginId());
        }else {
            queryDto.setUserId(null);
        }
        return CommonResponse.success(kpiIndicatorTemplateService.listPage(queryDto));
    }

    /**
     * KPI考核模板分页查询（不区分权限）
     */
    @SatPermission(apiDesc = "KPI考核模板分页查询（不区分权限）")
    @PostMapping("/listIndicatorTemplatePageAllVisit")
    public CommonResponse<Page<KpiIndicatorTemplatePageVo>> listIndicatorTemplatePageAllVisit(@RequestBody @Valid QueryKpiIndicatorTemplateDTO queryDto) {
        return CommonResponse.success(kpiIndicatorTemplateService.listPage(queryDto));
    }


    /**
     * KPI考核计划添加
     *
     * @param kpiExamPlanDTO KPI考核计划数据
     * @return 添加结果
     */
    @SatPermission(apiDesc = "KPI考核计划添加")
    @PostMapping("/saveExamPlan")
    public CommonResponse<Long> saveExamPlan(@RequestBody @Valid KpiExamPlanDTO kpiExamPlanDTO) {
        log.info("KPI考核计划添加: {}", kpiExamPlanDTO);
        //找到需要删除的分类做物理删除
        kpiExamPlanDTO.getOwnerIds().addAll(
            JacksonUtil.jsonToList(customDictService.getValue("KPI_EXAM_PERSON_USER"),Long.class)
        );
        kpiExamPlanDTO.setOwnerIds(kpiExamPlanDTO.getOwnerIds().stream().distinct().toList());
        Map<Long, UserBasicInfoVo> userBasicInfoVoMap = spaceFusionBasicFeignService.userBasicMap().getInfo();
        kpiExamPlanDTO.getOwnerIds().forEach(item->{
          if (!userBasicInfoVoMap.containsKey(item)) {
              throw new InvalidParamException("异常负责人ID："+item);
          }
        });
        if(ObjectUtil.isNotNull(kpiExamPlanDTO.getId())){
            BKpiExaminePlan cacheData =  kpiExaminePlanService.getById(kpiExamPlanDTO.getId());
            if(ObjectUtil.isNull(cacheData) || cacheData.getPushStatus() == KpiExaminePlanStatusEnum.PUBLISHED){
                return CommonResponse.errorID();
            }
        }
        BKpiExaminePlan kpiExaminePlan = kpiExamPlanDTO.transEty(SpaceFusionStpUtil.getLoginId());
        boolean saveOrUpdate = kpiExaminePlanService.saveOrUpdate(kpiExaminePlan);
        if(!saveOrUpdate){
            throw new InvalidParamException("保存失败");
        }
        return CommonResponse.success(kpiExaminePlan.getId());
    }

    /**
     * KPI考核计划范围确定
     *
     * @param kpiExamPlanRangeDTO KPI考核计划数据
     * @return 添加结果
     */
    @SatPermission(apiDesc = "KPI考核计划范围确定")
    @PostMapping("/examPlanRange")
    public CommonResponse<Long> examPlanRange(@RequestBody @Valid KpiExamPlanRangeDTO kpiExamPlanRangeDTO) {
        log.info("KPI考核计划范围确定: {}", kpiExamPlanRangeDTO);
        Map<Long, UserBasicInfoVo> userBasicInfoVoMap = spaceFusionBasicFeignService.userBasicMap().getInfo();
        List<Long> indicatorTemplateIdList = kpiExamPlanRangeDTO.getExamPlanDetails().stream().map(KpiExamPlanRangeDetailDTO::getIndicatorTemplateId).toList();
        // 查询模板
        List<BKpiIndicatorTemplate> kpiIndicatorTemplateList = kpiIndicatorTemplateService.lambdaQuery().in(BKpiIndicatorTemplate::getId, indicatorTemplateIdList).list();
        kpiIndicatorTemplateList.forEach(kpiIndicatorTemplate -> {
            if(KpiVersionTypeEnum.COPY.equals(kpiIndicatorTemplate.getVersionType())){
                throw new InvalidParamException("复制的模板，请勿选择，请联系管理员！id:" + kpiIndicatorTemplate.getId());
            }
        });
        kpiExamPlanRangeDTO.getExamPlanDetails().forEach(items->{
            EntityValidateUtil.valid(items);
            // 校验用户
            items.getAssignInfo().stream().filter(KpiExamPlanRangeInfoDTO::isUser).map(KpiExamPlanRangeInfoDTO::getDataIds).forEach(dataIds->{
                dataIds.forEach(userId->{
                    if (!userBasicInfoVoMap.containsKey(userId)) {
                        throw new InvalidParamException("异常用户人ID："+userId);
                    }
                });
                List<Long> dataIdsDistinctList = dataIds.stream().distinct().toList();
                // 判断是否重复id
                if(dataIdsDistinctList.size() != dataIds.size()){
                    throw new InvalidParamException("重复用户ID，请联系管理员！");
                }
            });

            // 校验部门
            items.getAssignInfo().stream().filter(kpiExamPlanRangeInfoDTO -> !kpiExamPlanRangeInfoDTO.isUser()).map(KpiExamPlanRangeInfoDTO::getDataIds).forEach(dataIds->{
                List<Long> dataIdsDistinctList = dataIds.stream().distinct().toList();
                // 判断是否重复id
                if(dataIdsDistinctList.size() != dataIds.size()){
                    throw new InvalidParamException("重复的部门id，请联系管理员！");
                }
            });
        });

        // 校验部门下用户和只是用户的冲突
        List<KpiExamPlanRangeInfoDTO> kpiExamPlanRangeInfoDTOList = kpiExamPlanRangeDTO.getExamPlanDetails().stream().map(range -> {
            return range.getAssignInfo();
        }).flatMap(List::stream).toList();
        // 处理kpiExamPlanRangeInfoDTOList，用户的话获取用户id，部门的话获取部门id
        List<Long> userIds = kpiExamPlanRangeInfoDTOList.stream().filter(kpiExamPlanRangeInfoDTO -> kpiExamPlanRangeInfoDTO.isUser()).map(KpiExamPlanRangeInfoDTO::getDataIds).flatMap(List::stream).toList();
        List<Long> deptIds = kpiExamPlanRangeInfoDTOList.stream().filter(kpiExamPlanRangeInfoDTO -> !kpiExamPlanRangeInfoDTO.isUser()).map(KpiExamPlanRangeInfoDTO::getDataIds).flatMap(List::stream).toList();
        CommonResponse<Map<Long, List<UserBasicInfoVo>>> deptIdEmployeesInfo = spaceFusionBasicFeignService.getDeptIdEmployeesInfo(deptIds);
        Map<Long, List<UserBasicInfoVo>> deptUserMap = deptIdEmployeesInfo.getInfo();

        // 先校验用户重复
        long userCount = userIds.stream().distinct().count();
        if(userCount != userIds.size()){
            throw new InvalidParamException("用户重复，请检查！");
        }
        // 检查部门重复
        long deptCount = deptIds.stream().distinct().count();
        if(deptCount != deptIds.size()){
            throw new InvalidParamException("部门重复，请检查！");
        }

        // 根据部门获取所有用户
        List<UserBasicInfoVo> userBasicInfoVoDeptList = deptIds.stream().map(deptId -> deptUserMap.get(deptId)).flatMap(List::stream).filter(Objects::nonNull).toList();
        List<Long> allDeptUserIds = new ArrayList<>();
        if(CollectionUtil.isNotEmpty(userBasicInfoVoDeptList)){
            allDeptUserIds = userBasicInfoVoDeptList.stream().map(UserBasicInfoVo::getId).toList();
            allDeptUserIds.forEach(userId->{
                if (!userBasicInfoVoMap.containsKey(userId)) {
                    throw new InvalidParamException("部门异常用户人ID："+userId);
                }
            });
            // 检测部门重复用户
            List<Long> allDeptUserDistinctIds = allDeptUserIds.stream().distinct().toList();
            if(allDeptUserDistinctIds.size() != allDeptUserIds.size()){
                throw new InvalidParamException("部门重复用户ID，请检查是否有交叉的部门！");
            }
            boolean anyMatchDeptUserHasUser = allDeptUserIds.stream().anyMatch(item -> userIds.contains(item));
            if(anyMatchDeptUserHasUser){
                // 获取出包含的用户id
                List<Long> userIdsInDept = allDeptUserIds.stream().filter(item -> userIds.contains(item)).toList();
                // 获取名字
                List<String> userNames = userIdsInDept.stream().map(item -> userBasicInfoVoMap.get(item).getNickname()).toList();
                String msg = String.format("设置部门之外已有单独设置用户：[%s]", String.join(",", userNames));
                throw new InvalidParamException(msg);
            }
        }

        BKpiExaminePlan cacheData =  kpiExaminePlanService.getById(kpiExamPlanRangeDTO.getExamPlanId());
        if(ObjectUtil.isNull(cacheData)){
            return CommonResponse.error("考核计划ID");
        }

        List<Long> updateIds =  kpiExamPlanRangeDTO.getExamPlanDetails().stream().map(KpiExamPlanRangeDetailDTO::getId).filter(ObjectUtil::isNotNull).toList();
        List<Long> cacheIds = new ArrayList<>(kpiExamineRangeService.lambdaQuery().select(BKpiExamineRange::getId).eq(BKpiExamineRange::getExamPlanId, kpiExamPlanRangeDTO.getExamPlanId()).list().stream().map(BKpiExamineRange::getId).toList());
        if(CollectionUtil.isNotEmpty(updateIds)){
            updateIds.forEach(item->{
                if (!cacheIds.contains(item)) {
                    throw new InvalidParamException("异常范围ID："+item);
                }
            });
        }
        cacheIds.removeIf(item -> updateIds.contains(item));
        kpiExamineRangeService.saveData(kpiExamPlanRangeDTO,cacheIds);
        return CommonResponse.success();
    }

    /**
     * KPI考核计划流程确定
     *
     * @param kpiExamPlanProcessDTO KPI考核计划数据
     * @return 添加结果
     */
    @SatPermission(apiDesc = "KPI考核计划流程确定")
    @PostMapping("/examPlanProcess")
    public CommonResponse<Long> examPlanProcess(@RequestBody @Valid KpiExamPlanProcessDTO kpiExamPlanProcessDTO) {
        log.info("KPI考核计划流程确定: {}", kpiExamPlanProcessDTO);
        kpiExamPlanProcessDTO.getExamPlanDetails().forEach(EntityValidateUtil::valid);
        Map<Long, UserBasicInfoVo> userBasicInfoVoMap = spaceFusionBasicFeignService.userBasicMap().getInfo();
        kpiExamPlanProcessDTO.getExamPlanDetails().forEach(kpiExamPlanProcessDetailDTO -> {
            kpiExamPlanProcessDetailDTO.valid();
            if (kpiExamPlanProcessDetailDTO.getNodeType() == ExamProcessNodeEnum.ASSESS_USER_ID) {
                UserBasicInfoVo userBasicInfoVo = userBasicInfoVoMap.get(kpiExamPlanProcessDetailDTO.getAssessUserId());
                if (ObjectUtil.isNull(userBasicInfoVo)) {
                    throw new InvalidParamException("异常AssessUserId用户ID："+kpiExamPlanProcessDetailDTO.getAssessUserId());
                }
            }
        });

        // 业务校验
        kpiExamPlanProcessDTO.valid();

        BKpiExaminePlan cacheData =  kpiExaminePlanService.getById(kpiExamPlanProcessDTO.getExamPlanId());
        if(ObjectUtil.isNull(cacheData)){
            return CommonResponse.error("考核计划ID");
        }

        if(!KpiExaminePlanStatusEnum.UNPUBLISHED.equals(cacheData.getPushStatus())
                && !KpiExaminePlanStatusEnum.WITHDRAWN.equals(cacheData.getPushStatus())
                && !KpiExaminePlanStatusEnum.RELEASE_FAILED.equals(cacheData.getPushStatus())){
            throw new InvalidParamException("考核计划状态必须是未发布或者撤回或者发布失败才能编辑！");
        }

        List<Long> updateIds =  kpiExamPlanProcessDTO.getExamPlanDetails().stream().map(KpiExamPlanProcessDetailDTO::getId).filter(ObjectUtil::isNotNull).toList();
        List<Long> cacheIds = new ArrayList<>(kpiExamineProcessService.lambdaQuery().select(BKpiExamineProcess::getId).eq(BKpiExamineProcess::getExamPlanId, kpiExamPlanProcessDTO.getExamPlanId()).list().stream().map(BKpiExamineProcess::getId).toList());
        if(CollectionUtil.isNotEmpty(updateIds)){
            updateIds.forEach(item->{
                if (!cacheIds.contains(item)) {
                    throw new InvalidParamException("异常范围ID："+item);
                }
            });
        }
        cacheIds.removeIf(item -> updateIds.contains(item));
        kpiExamineProcessService.saveData(kpiExamPlanProcessDTO,cacheIds);
        // 更新考核计划
        boolean update = kpiExaminePlanService.lambdaUpdate().eq(BKpiExaminePlan::getId, kpiExamPlanProcessDTO.getExamPlanId())
                .set(BKpiExaminePlan::getCommentStartDate, kpiExamPlanProcessDTO.getCommentStartDate())
                .set(BKpiExaminePlan::getCommentEndDate, kpiExamPlanProcessDTO.getCommentEndDate())
                .set(BKpiExaminePlan::getPushStatus, KpiExaminePlanStatusEnum.UNPUBLISHED)
                .set(BKpiExaminePlan::getPushTime, kpiExamPlanProcessDTO.getPushTime()).update();
        if(!update){
            throw new InvalidParamException("考核计划更新异常！");
        }
        return CommonResponse.success();
    }

    /**
     * KPI考核计划编辑（目前仅支持编辑评估起止时间）
     */
    @SatPermission(apiDesc = "KPI考核计划编辑")
    @PostMapping("/planEdit")
    public CommonResponse<?> planEdit(@RequestBody @Valid KpiExamPlanEditDTO dto) {
        dto.setUserId(SpaceFusionStpUtil.getLoginId());
        return kpiExaminePlanService.planEdit(dto);
    }


}