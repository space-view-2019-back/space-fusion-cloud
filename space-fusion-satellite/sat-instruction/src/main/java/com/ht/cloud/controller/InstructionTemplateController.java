package com.ht.cloud.controller;


import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.model.bo.InstructionFactory;
import com.ht.cloud.model.dto.QueryEfTemplateDetailDto;
import com.ht.cloud.model.dto.QuerySatelliteDTO;
import com.ht.cloud.model.dto.template.*;
import com.ht.cloud.model.entity.*;
import com.ht.cloud.model.enums.BlockCategoryTypeEnum;
import com.ht.cloud.model.vo.ef.*;
import com.ht.cloud.service.*;
import com.ht.cloud.utils.SatStpUtil;
import com.sf.api.feign.SpaceFusionBasicFeignService;
import com.sf.core.annotation.SatPermission;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import com.sf.core.utils.EntityValidateUtil;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.StrUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 指令模板
 */
@Tag(name = "instructionTemplateController", description = "提供指令模板的查询、保存、删除、生成等功能")
@Slf4j
@RestController
@RequestMapping("/instructionTemplate")
@SatPermission(satellite = true,apiDesc = "指令模板")
public class InstructionTemplateController {
    @Autowired
    public IBInstructionTemplateService instructionTemplateService;

    @Autowired
    public IRTemplateBlockCategoryService templateBlockCategoryService;

    @Autowired
    public IBInstructionBlockCategoryDetailService instructionBlockCategoryDetailService;

    @Autowired
    public IBBlockCategoryService blockCategoryService;

    @Autowired
    public IRDataBlockInstructionCategoryTypeService dataBlockInstructionCategoryTypeService;

    @Autowired
    public IBDataBlockTypeService dataBlockTypeService;

    @Autowired
    public IBDataBlockTypeDetailService dataBlockTypeDetailService;

    @Autowired
    public SpaceFusionBasicFeignService spaceFusionBasicFeignService;

    @Autowired
    public IBSatelliteService satelliteService;

    /**
     * 根据卫星ID获取指令模板及模板详情
     */
    @Operation(summary = "根据卫星ID获取指令模板及模板详情", description = "根据卫星ID查询指令模板列表，包含指令模板块类详情、数据块类型详情等完整信息")
    @SatPermission(satellite = true,apiDesc = "根据卫星ID获取指令模板及模板详情")
    @PostMapping("/getInstructionTemplateDetails")
    public CommonResponse< List<BInstructionTemplate>> getInstructionTemplateDetails(@RequestBody @Valid QueryTemplateDetailDTO templateDetailDto) {

        /* 获取卫星的所有指令模板 */
        List<BInstructionTemplate> instructionTemplates = this.instructionTemplateService.lambdaQuery()
                .eq(BInstructionTemplate::getSatelliteId, templateDetailDto.getSatelliteId())
                .eq(ObjectUtil.isNotEmpty(templateDetailDto.getTemplateType()), BInstructionTemplate::getType, templateDetailDto.getTemplateType())
                .orderByAsc(BInstructionTemplate::getSort)
                .list();

        // 获取用户基本信息映射，用于填充处理人详情
        Map<Long, UserBasicInfoVo> userBasicInfoVoMap = spaceFusionBasicFeignService.userBasicMap().getInfo();

        /* 获取指令模板的具体详情 */
        instructionTemplates.forEach(instructionTemplate -> {
            /* 获取指令模板块类详情 */
            List<Long> blockCategoryIdList = this.templateBlockCategoryService.lambdaQuery()
                    .eq(RTemplateBlockCategory::getInstructionTemplateId, instructionTemplate.getId())
                    .orderByAsc(RTemplateBlockCategory::getSort)
                    .list()
                    .stream()
                    .map(RTemplateBlockCategory::getBlockCategoryId)
                    .collect(Collectors.toList());
            // 确保数组顺序与blockCategorySort一致
            List<BBlockCategory> blockCategoryList = new ArrayList<>();
            Map<Long, BBlockCategory> idBlockCategoryMap =
                    this.blockCategoryService.lambdaQuery()
                            .in(BBlockCategory::getId, blockCategoryIdList)
                            .list()
                            .stream()
                            .collect(Collectors.toMap(BBlockCategory::getId, e -> e));
            blockCategoryIdList.forEach(blockCategoryId -> {
                blockCategoryList.add(idBlockCategoryMap.get(blockCategoryId));
            });

            instructionTemplate.setBlockCategoryList(blockCategoryList);

            /* 获取模板更新人，模板创建人 */
            Long createUserId = instructionTemplate.getCreateUserId();
            if (ObjectUtil.isNotNull(createUserId)) {
                instructionTemplate.setCreateUser(userBasicInfoVoMap.get(instructionTemplate.getCreateUserId()));
            }
            Long updateUserId = instructionTemplate.getUpdateUserId();
            if (ObjectUtil.isNotNull(updateUserId)) {
                instructionTemplate.setUpdateUser(userBasicInfoVoMap.get(instructionTemplate.getUpdateUserId()));
            }

            /* 获取块类型中的指令详情 或 数据块类型详情 */
            blockCategoryList.forEach(blockCategory -> {
                Long categoryId = blockCategory.getId();
                switch (blockCategory.getType()) {
                    case INSTRUCTION_BLOCK:
                        List<BInstructionBlockCategoryDetail> instructionBlockCategoryDetails =
                                this.instructionBlockCategoryDetailService.lambdaQuery()
                                        .eq(BInstructionBlockCategoryDetail::getCategoryId, categoryId)
                                        .orderByAsc(BInstructionBlockCategoryDetail::getOffsetTimeType, BInstructionBlockCategoryDetail::getOffsetTime)
                                        .list();
                        blockCategory.setInstructionBlockCategoryDetailList(instructionBlockCategoryDetails);
                        break;
                    case DATA_BLOCK:
                        List<RDataBlockInstructionCategoryType> dataBlockInstructionCategoryTypes =
                                this.dataBlockInstructionCategoryTypeService.lambdaQuery()
                                        .eq(RDataBlockInstructionCategoryType::getCategoryId, categoryId)
                                        .orderByAsc(RDataBlockInstructionCategoryType::getSort).list();
                        blockCategory.setDataBlockInstructionCategoryTypeList(dataBlockInstructionCategoryTypes);
                        /* 再获取数据块条数据类型 */
                        dataBlockInstructionCategoryTypes.forEach(dataBlockInstructionCategoryType -> {
                            BDataBlockType dataBlockType = this.dataBlockTypeService.lambdaQuery()
                                    .eq(BDataBlockType::getId, dataBlockInstructionCategoryType.getTypeId())
                                    .one();
                            dataBlockInstructionCategoryType.setDataBlockType(dataBlockType);
                            /* 在获取数据块条数据类型详情数据 */
                            List<BDataBlockTypeDetail> dataBlockTypeDetails = dataBlockTypeDetailService.lambdaQuery()
                                    .eq(BDataBlockTypeDetail::getDataBlockTypeId, dataBlockType.getId())
                                    .orderByAsc(BDataBlockTypeDetail::getByteOffset)
                                    .list();
                            dataBlockType.setDataBlockTypeDetailList(dataBlockTypeDetails);
                        });
                        break;
                    default:
                }
            });
        });
        return CommonResponse.success(instructionTemplates);
    }

    /**
     * 添加或更新指令模板
     *
     * @param templateDTO BInstructionTemplate对象
     */
    @Operation(summary = "添加或更新指令模板", description = "保存或更新指令模板，如果模板ID存在则更新，否则创建新模板")
    @SatPermission(satellite = true,apiDesc = "添加或更新指令模板")
    @PostMapping("/saveOrUpdateInstructionTemplate")
    public CommonResponse<String> saveOrUpdateInstructionTemplate(@RequestBody @Valid SaveInstructionTemplateDTO templateDTO) {
        /* 删除指令模板详情r_template_block_category相关数据 */
        if (ObjectUtil.isNotNull(templateDTO.getId())) {
            this.templateBlockCategoryService.lambdaUpdate()
                    .eq(RTemplateBlockCategory::getInstructionTemplateId, templateDTO.getId())
                    .remove();
        }
        BInstructionTemplate instructionTemplate = templateDTO.transEty(SatStpUtil.getLoginId());
        templateDTO.setId(instructionTemplate.getId());
        /* 添加指令模板详情数据到r_template_block_category */
        this.templateBlockCategoryService.saveBatch(templateDTO.transList());
        /* 添加指令模板到 */
        this.instructionTemplateService.saveOrUpdate(instructionTemplate);
        return CommonResponse.success();
    }

    /**
     * 根据卫星ID获取数据块模板及详情
     */
    @Operation(summary = "根据卫星ID获取数据块模板及详情", description = "根据卫星ID查询数据块模板列表，包含数据块类型详情")
    @PostMapping("/getDataBlockTemplateDetails")
    @SatPermission(satellite = true,apiDesc = "根据卫星ID获取数据块模板及详情")
    public CommonResponse<List<BBlockCategory>> getDataBlockTemplateDetails(@Valid @RequestBody QuerySatelliteDTO satelliteDTO) {
        List<BBlockCategory> blockCategories = this.blockCategoryService.lambdaQuery()
                .eq(BBlockCategory::getSatelliteId, satelliteDTO.getSatelliteId())
                .eq(BBlockCategory::getType, BlockCategoryTypeEnum.DATA_BLOCK)
                .orderByAsc(BBlockCategory::getSort)
                .list();

        blockCategories.forEach(blockCategory -> {
            Long categoryId = blockCategory.getId();
            List<RDataBlockInstructionCategoryType> dataBlockInstructionCategoryTypes = this.dataBlockInstructionCategoryTypeService.lambdaQuery()
                    .eq(RDataBlockInstructionCategoryType::getCategoryId, categoryId)
                    .orderByAsc(RDataBlockInstructionCategoryType::getSort).list();
            blockCategory.setDataBlockInstructionCategoryTypeList(dataBlockInstructionCategoryTypes);
            /* 再获取数据块条数据类型 */
            dataBlockInstructionCategoryTypes.forEach(dataBlockInstructionCategoryType -> {
                BDataBlockType dataBlockType = this.dataBlockTypeService.lambdaQuery()
                        .eq(BDataBlockType::getId, dataBlockInstructionCategoryType.getTypeId()).one();
                dataBlockInstructionCategoryType.setDataBlockType(dataBlockType);
                /* 在获取数据块条数据类型详情数据 */
                List<BDataBlockTypeDetail> dataBlockTypeDetails = dataBlockTypeDetailService.lambdaQuery()
                        .eq(BDataBlockTypeDetail::getDataBlockTypeId, dataBlockType.getId())
                        .orderByAsc(BDataBlockTypeDetail::getByteOffset)
                        .list();
                dataBlockType.setDataBlockTypeDetailList(dataBlockTypeDetails);
            });
        });
        return CommonResponse.success(blockCategories);
    }

    /**
     * 添加或更新数据块模板
     */
    @Operation(summary = "添加或更新数据块模板", description = "保存或更新数据块模板，如果模板ID存在则更新，否则创建新模板")
    @SatPermission(satellite = true,apiDesc = "添加或更新数据块模板")
    @PostMapping("/saveOrUpdateDataBlockTemplate")
    public CommonResponse<String> saveOrUpdateDataBlockTemplate(@RequestBody @Valid SaveDataBlockCategoryDTO saveDataBlockCategoryDTO) {
        EntityValidateUtil.valid(saveDataBlockCategoryDTO.getDataBlockInstructionCategoryTypeList());
        BBlockCategory blockCategory = saveDataBlockCategoryDTO.transEty();

        /* 若为更新数据块模板，先删除数据块模板在r_data_block_instruction_category_type的数据 */
        if (ObjectUtil.isNotNull(saveDataBlockCategoryDTO.getId())) {
            this.dataBlockInstructionCategoryTypeService.lambdaUpdate()
                    .eq(RDataBlockInstructionCategoryType::getCategoryId, saveDataBlockCategoryDTO.getId())
                    .remove();
        }
        saveDataBlockCategoryDTO.setId(blockCategory.getId());
        /* 添加数据块模板详情 */
        this.dataBlockInstructionCategoryTypeService.saveBatch(saveDataBlockCategoryDTO.transListEty());
        /* 添加或更新数据块模板 */
        this.blockCategoryService.saveOrUpdate(blockCategory);

        return CommonResponse.success();
    }

    @Operation(summary = "改变对外开放类型", description = "修改指令模板的对外开放状态")
    @SatPermission(satellite = true,apiDesc = "改变对外开放类型")
    @PostMapping("/changeOpenApiStatus")
    public CommonResponse<String> changeOpenApiStatus(@RequestBody @Valid ChangeTemplateOpenStatusDTO openStatusDTO) {
        if (ObjectUtil.isNull(instructionTemplateService.getById(openStatusDTO.getId()))) {
            return CommonResponse.errorID();
        }
        instructionTemplateService.lambdaUpdate().eq(BInstructionTemplate::getId, openStatusDTO.getId())
                .set(BInstructionTemplate::isOpenApi, openStatusDTO.isOpenApi()).update();
        return CommonResponse.success();
    }

    /**
     * 根据卫星ID获取数据块数据域模板及详情
     */
    @Operation(summary = "根据卫星ID获取数据块数据域模板及详情", description = "根据卫星ID查询数据块数据域模板列表，包含数据域详情")
    @SatPermission(satellite = true,apiDesc = "根据卫星ID获取数据块数据域模板及详情")
    @PostMapping("/getDataBlockContentTemplateDetails")
    public CommonResponse<List<BDataBlockType>> getDataBlockContentTemplateDetails(@RequestBody @Valid QuerySatelliteDTO satelliteDTO) {
        List<BDataBlockType> dataBlockTypes = this.dataBlockTypeService.lambdaQuery()
                .eq(BDataBlockType::getSatelliteId, satelliteDTO.getSatelliteId())
                .list();
        /* 在获取数据块条数据类型详情数据 */
        dataBlockTypes.forEach(dataBlockType -> {
            List<BDataBlockTypeDetail> dataBlockTypeDetails = dataBlockTypeDetailService.lambdaQuery()
                    .eq(BDataBlockTypeDetail::getDataBlockTypeId, dataBlockType.getId())
                    .orderByAsc(BDataBlockTypeDetail::getByteOffset)
                    .list();
            dataBlockType.setDataBlockTypeDetailList(dataBlockTypeDetails);
        });

        return CommonResponse.success(dataBlockTypes);
    }

    /**
     * 添加或更新数据块数据域模板
     *
     * @param dataBlockTypeDTO BDataBlockType对象
     */
    @Operation(summary = "添加或更新数据块数据域模板", description = "保存或更新数据块数据域模板，如果模板ID存在则更新，否则创建新模板")
    @SatPermission(satellite = true,apiDesc = "根据卫星ID获取数据块数据域模板及详情")
    @PostMapping("/saveOrUpdateDataBlockContentTemplate")
    public CommonResponse<String> saveOrUpdateDataBlockContentTemplate(@RequestBody SaveDataBlockTypeDTO dataBlockTypeDTO) {
        EntityValidateUtil.valid(dataBlockTypeDTO.getDataBlockTypeDetailList());
        /* 删除数据块数据域详情 */
        if (ObjectUtil.isNotNull(dataBlockTypeDTO.getId())) {
            this.dataBlockTypeDetailService.lambdaUpdate()
                    .eq(BDataBlockTypeDetail::getDataBlockTypeId, dataBlockTypeDTO.getId())
                    .remove();
        }
        BDataBlockType bDataBlockType = dataBlockTypeDTO.transEty();
        dataBlockTypeDTO.setId(bDataBlockType.getId());
        /* 新建数据块数据域详情 */
        this.dataBlockTypeDetailService.saveBatch(dataBlockTypeDTO.transListEty());

        /* 新建或更新数据块数据域模板 */
        this.dataBlockTypeService.saveOrUpdate(bDataBlockType);
        return CommonResponse.success();
    }

    /**
     * 根据卫星ID获取指令块模板及详情
     */
    @Operation(summary = "根据卫星ID获取指令块模板及详情", description = "根据卫星ID查询指令块模板列表，包含指令块详情")
    @SatPermission(satellite = true,apiDesc = "根据卫星ID获取指令块模板及详情")
    @PostMapping("/getInstructionBlockTemplateDetails")
    public CommonResponse<List<BBlockCategory>> getInstructionBlockTemplateDetails(@RequestBody @Valid QuerySatelliteDTO satelliteDTO) {
        List<BBlockCategory> blockCategories = this.blockCategoryService.lambdaQuery()
                .eq(BBlockCategory::getSatelliteId, satelliteDTO.getSatelliteId())
                .eq(BBlockCategory::getType, BlockCategoryTypeEnum.INSTRUCTION_BLOCK)
                .orderByAsc(BBlockCategory::getSort)
                .list();
        /* 获取块类型中的指令详情 或 数据块类型详情 */
        blockCategories.forEach(blockCategory -> {
            Long categoryId = blockCategory.getId();
            List<BInstructionBlockCategoryDetail> instructionBlockCategoryDetails =
                    instructionBlockCategoryDetailService.lambdaQuery()
                            .eq(BInstructionBlockCategoryDetail::getCategoryId, categoryId)
                            .orderByAsc(BInstructionBlockCategoryDetail::getOffsetTimeType, BInstructionBlockCategoryDetail::getOffsetTime)
                            .list();
            blockCategory.setInstructionBlockCategoryDetailList(instructionBlockCategoryDetails);
        });
        return CommonResponse.success(blockCategories);
    }

    /**
     * 添加或更新指令块模板
     */
    @Operation(summary = "添加或更新指令块模板", description = "保存或更新指令块模板，如果模板ID存在则更新，否则创建新模板")
    @SatPermission(satellite = true,apiDesc = "添加或更新指令块模板")
    @PostMapping("/saveOrUpdateInstructionBlockTemplate")
    public CommonResponse<String> saveOrUpdateInstructionBlockTemplate(@RequestBody @Valid SaveInstructionBlockCategoryDTO saveBlockCategoryDTO) {
        EntityValidateUtil.valid(saveBlockCategoryDTO.getInstructionBlockCategoryDetailList());
        BBlockCategory blockCategory = saveBlockCategoryDTO.transEty();
        /* 若为更新指令块模板，先删除指令块模板在b_instruction_block_category_detail的数据 */
        if (ObjectUtil.isNotNull(saveBlockCategoryDTO.getId())) {
            this.instructionBlockCategoryDetailService.lambdaUpdate()
                    .eq(BInstructionBlockCategoryDetail::getCategoryId, saveBlockCategoryDTO.getId())
                    .remove();
        }
        saveBlockCategoryDTO.setId(blockCategory.getId());
        /* 添加指令块模板详情 */
        this.instructionBlockCategoryDetailService.saveBatch(saveBlockCategoryDTO.transListEty());
        /* 添加或更新指令块模板 */
        this.blockCategoryService.saveOrUpdate(blockCategory);
        return CommonResponse.success();
    }

    /**
     * 根据指令模板生成模板指令
     */
    @Operation(summary = "根据指令模板生成模板指令", description = "根据指令模板和参数生成指令列表")
    @SatPermission(satellite = true,apiDesc = "根据指令模板生成模板指令")
    @PostMapping("/generateTemplateInstruction")
    public CommonResponse< List<String> > generateTemplateInstruction(@RequestBody @Valid GenerateTempInstructionDTO templateParam) {
        try {

            List<String> instructions = new InstructionFactory(templateParam.getSatelliteId())
                    .generateTemplateInstruction(templateParam.getTemplateId(), templateParam.getStartTime(), templateParam.getEndTime()
                            , templateParam.getIdSelectedOptionMap());
            return CommonResponse.success(instructions);
        } catch (Exception e) {
            log.error("模板指令生成错误！", e);
            return CommonResponse.error(e.getMessage());
        }
    }

    /**
     * 根据指令模板生成自定义指令
     *
     * @param templateParam 指令模板生成所用入参对象
     */
    @Operation(summary = "根据指令模板生成自定义指令", description = "根据自定义的指令模板参数生成指令列表")
    @SatPermission(satellite = true,apiDesc = "根据指令模板生成自定义指令")
    @PostMapping("/generateCustomTemplateInstruction")
    public CommonResponse<List<String>> generateCustomTemplateInstruction(@RequestBody @Valid GenerateTempCustomInstructionDTO templateParam) {
        try {

            BInstructionTemplate instructionTemplate = templateParam.getInstructionTemplate();
            List<BBlockCategory> blockCategories = instructionTemplate.getBlockCategoryList();
            blockCategories.forEach(item -> item.setApplicationId(templateParam.getApplicationId()));

            List<String> instructions = new InstructionFactory(templateParam.getSatelliteId())
                    .generateTemplateInstruction(blockCategories, templateParam.getStartTime(), templateParam.getEndTime(), templateParam.getIdSelectedOptionMap());
            return CommonResponse.success(instructions);
        } catch (Exception e) {
            log.error("模板指令生成错误！", e);
            return CommonResponse.error(e.getMessage());
        }
    }

    /**
     * 删除指令模板
     */
    @Operation(summary = "删除指令模板", description = "删除指定类型的指令模板，支持删除指令模板、指令块模板、数据块模板、数据块数据域模板")
    @SatPermission(satellite = true,apiDesc = "根据指令模板生成自定义指令")
    @PostMapping("/remove")
    public CommonResponse<String> remove(@RequestBody @Valid RemoveTemplateDTO dto) {
        Long id = dto.getId();
        switch (dto.getType()) {
            case INSTRUCTION_TEMPLATE: {
                /* 删除 指令模板 */
                // 删除r_template_block_category关联数据
                this.templateBlockCategoryService.lambdaUpdate()
                        .eq(RTemplateBlockCategory::getInstructionTemplateId, id)
                        .remove();
                // 删除b_instruction_template表模板数据
                this.instructionTemplateService.removeById(id);
                return CommonResponse.success();
            }
            case INSTRUCTION_BLOCK_TEMPLATE: {
                /* 删除 指令块模板 */
                // 校验此指令块模板是否正被使用
                List<RTemplateBlockCategory> templateBlockCategories =
                        this.templateBlockCategoryService.lambdaQuery()
                                .eq(RTemplateBlockCategory::getBlockCategoryId, id)
                                .list();
                if (CollectionUtil.isNotEmpty(templateBlockCategories)) {
                    // 指令块模板正在被使用，返回并报警提示
                    BInstructionTemplate template = this.instructionTemplateService.getById(templateBlockCategories.get(0).getInstructionTemplateId());
                    return CommonResponse.error(String.format("当前删除的指令块正在被指令模板%s使用，无法删除！", template.getName()));
                }
                // 删除b_instruction_block_category_detail关联数据
                this.instructionBlockCategoryDetailService.lambdaUpdate()
                        .eq(BInstructionBlockCategoryDetail::getCategoryId, id)
                        .remove();
                // 删除b_block_category表数据
                this.blockCategoryService.removeById(id);
                return CommonResponse.success();
            }
            case DATA_BLOCK_TEMPLATE: {
                /* 删除 数据块模板 */
                // 校验此数据块模板是否正被使用
                List<RTemplateBlockCategory> templateBlockCategories =
                        this.templateBlockCategoryService.lambdaQuery()
                                .eq(RTemplateBlockCategory::getBlockCategoryId, id)
                                .list();
                if (CollectionUtil.isNotEmpty(templateBlockCategories)) {
                    // 数据块模板正在被使用，返回并报警提示
                    BInstructionTemplate template = this.instructionTemplateService.getById(templateBlockCategories.get(0).getInstructionTemplateId());
                    return CommonResponse.error(String.format("当前删除的数据块正在被指令模板%s使用，无法删除！", template.getName()));
                }
                // 删除b_instruction_block_category_detail关联数据
                this.dataBlockInstructionCategoryTypeService.lambdaUpdate()
                        .eq(RDataBlockInstructionCategoryType::getCategoryId, id)
                        .remove();
                // 删除b_block_category表数据
                this.blockCategoryService.removeById(id);
                return CommonResponse.success();
            }
            case DATA_BLOCK_FIELD_TEMPLATE: {
                /* 删除 数据块数据域模板 */
                // 校验此数据域模板是否正则被使用
                List<RDataBlockInstructionCategoryType> dataBlockContentTemplates =
                        this.dataBlockInstructionCategoryTypeService.lambdaQuery()
                                .eq(RDataBlockInstructionCategoryType::getTypeId, id)
                                .list();
                if (CollectionUtil.isNotEmpty(dataBlockContentTemplates)) {
                    // 数据块数据域模板正在被使用，返回并报警提示
                    BBlockCategory blockCategory = this.blockCategoryService.getById(dataBlockContentTemplates.get(0).getCategoryId());
                    return CommonResponse.error(String.format("当前删除的数据块数据域模板正在被数据块模板%s使用，无法删除！", blockCategory.getName()));
                }
                // 删除b_data_block_type_detail表关联数据
                this.dataBlockTypeDetailService.lambdaUpdate()
                        .eq(BDataBlockTypeDetail::getDataBlockTypeId, id)
                        .remove();
                // 删除b_data_block_type表数据
                this.dataBlockTypeService.removeById(id);
                return CommonResponse.success();
            }
            default:
                return CommonResponse.error("传入type错误!");
        }
    }

    @Operation(summary = "获取分配列表", description = "根据条件查询对外开放的指令模板列表，用于外部系统调用")
    @PostMapping("/getAssignList")
    public CommonResponse<List<EfInsTempVo>> getAssignList(@RequestBody @Valid QueryEfTemplateDetailDto templateDetailDto) {
        // 统一转大写
        Long satelliteId = null;
        if (StrUtil.isNotBlank(templateDetailDto.getSatelliteIdentify())) {
            templateDetailDto.setSatelliteIdentify(templateDetailDto.getSatelliteIdentify().toUpperCase());
            satelliteId = satelliteService.getAssignSatellite(templateDetailDto.getSatelliteIdentify());
            if (ObjectUtil.isNull(satelliteId)) {
                return CommonResponse.errorMsg("未分配权限：" + templateDetailDto.getSatelliteIdentify());
            }
        }
        /* 获取卫星的所有指令模板 */
        List<BInstructionTemplate> instructionTemplates = this.instructionTemplateService.lambdaQuery()
                .eq(ObjectUtil.isNotNull(satelliteId), BInstructionTemplate::getSatelliteId, satelliteId)
                .in(CollectionUtil.isNotEmpty(templateDetailDto.getTemplateIdSet()), BInstructionTemplate::getId, templateDetailDto.getTemplateIdSet())
                .eq(BInstructionTemplate::isOpenApi, Boolean.TRUE)
                .eq(ObjectUtil.isNotNull(templateDetailDto.getType()), BInstructionTemplate::getType, templateDetailDto.getType())
                .orderByAsc(BInstructionTemplate::getSort)
                .list();
        List<EfInsTempVo> insTempVoList = new ArrayList<>();
        if (CollectionUtil.isNotEmpty(templateDetailDto.getTemplateIdSet())) {
            instructionTemplates.forEach(item -> {
                templateDetailDto.getTemplateIdSet().remove(item.getId());
            });
            if (CollectionUtil.isNotEmpty(templateDetailDto.getTemplateIdSet())) {
                throw new InvalidParamException("未授权的模板ID：" + JacksonUtil.toJsonString(templateDetailDto.getTemplateIdSet()));
            }
        }
        /* 获取指令模板的具体详情 */
        instructionTemplates.forEach(instructionTemplate -> {

            EfInsTempVo efInsTempVo = EfInsTempVo.makeVo(instructionTemplate);
            insTempVoList.add(efInsTempVo);

            /* 获取指令模板块类详情 */
            List<Long> blockCategoryIdList = this.templateBlockCategoryService.lambdaQuery()
                    .eq(RTemplateBlockCategory::getInstructionTemplateId, instructionTemplate.getId())
                    .orderByAsc(RTemplateBlockCategory::getSort)
                    .list()
                    .stream()
                    .map(RTemplateBlockCategory::getBlockCategoryId)
                    .collect(Collectors.toList());
            // 确保数组顺序与blockCategorySort一致
            List<BBlockCategory> blockCategoryList = new ArrayList<>();
            Map<Long, BBlockCategory> idBlockCategoryMap =
                    this.blockCategoryService.lambdaQuery()
                            .in(BBlockCategory::getId, blockCategoryIdList)
                            .list()
                            .stream()
                            .collect(Collectors.toMap(BBlockCategory::getId, e -> e));
            blockCategoryIdList.forEach(blockCategoryId -> {
                blockCategoryList.add(idBlockCategoryMap.get(blockCategoryId));
            });

            /* 获取块类型中的指令详情 或 数据块类型详情 */
            blockCategoryList.forEach(blockCategory -> {
                EfBlockCategoryVo efBlockCategoryVo = EfBlockCategoryVo.makeVo(blockCategory);
                efInsTempVo.getTemplateDetailList().add(efBlockCategoryVo);
                Long categoryId = blockCategory.getId();
                switch (blockCategory.getType()) {
                    case INSTRUCTION_BLOCK:
                        List<BInstructionBlockCategoryDetail> instructionBlockCategoryDetails =
                                this.instructionBlockCategoryDetailService.lambdaQuery()
                                        .eq(BInstructionBlockCategoryDetail::getCategoryId, categoryId)
                                        .eq(BInstructionBlockCategoryDetail::isOpenApi, Boolean.TRUE)
                                        .orderByAsc(BInstructionBlockCategoryDetail::getOffsetTimeType, BInstructionBlockCategoryDetail::getOffsetTime)
                                        .list();
                        instructionBlockCategoryDetails.forEach(item -> {
                            efBlockCategoryVo.getInstructionBlockList().add(EfInstructionBlockVo.makeVo(item));
                        });
                        break;
                    case DATA_BLOCK:
                        List<RDataBlockInstructionCategoryType> dataBlockInstructionCategoryTypes =
                                this.dataBlockInstructionCategoryTypeService.lambdaQuery()
                                        .eq(RDataBlockInstructionCategoryType::getCategoryId, categoryId)
                                        .orderByAsc(RDataBlockInstructionCategoryType::getSort).list();

                        /* 再获取数据块条数据类型 */
                        dataBlockInstructionCategoryTypes.forEach(dataBlockInstructionCategoryType -> {
                            EfDataBlockDetailVo efDataBlockDetailVo = EfDataBlockDetailVo.makeVo(dataBlockInstructionCategoryType);
                            efBlockCategoryVo.getDataBlockList().add(efDataBlockDetailVo);

                            BDataBlockType dataBlockType = this.dataBlockTypeService.lambdaQuery()
                                    .eq(BDataBlockType::getId, dataBlockInstructionCategoryType.getTypeId())
                                    .one();
                            EfDataBlockTypeVo efDataBlockTypeVo = EfDataBlockTypeVo.makeVo(dataBlockType);
                            efDataBlockDetailVo.setDataBlockType(efDataBlockTypeVo);

                            /* 在获取数据块条数据类型详情数据 */
                            List<BDataBlockTypeDetail> dataBlockTypeDetails = dataBlockTypeDetailService.lambdaQuery()
                                    .eq(BDataBlockTypeDetail::getDataBlockTypeId, dataBlockType.getId())
                                    .eq(BDataBlockTypeDetail::isOpenApi, Boolean.TRUE)
                                    .orderByAsc(BDataBlockTypeDetail::getByteOffset)
                                    .list();
                            dataBlockTypeDetails.forEach(item -> {
                                efDataBlockTypeVo.getDataBlockTypeDetailList().add(EfDataBlockTypeDetailVo.makeVo(item));
                            });
                        });
                        break;
                    default:
                }
            });
        });
        return CommonResponse.success(insTempVoList);
    }

}
