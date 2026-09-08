package com.ht.cloud.controller;

import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.extra.pinyin.PinyinUtil;
import cn.hutool.poi.excel.ExcelReader;
import cn.hutool.poi.excel.ExcelUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.constant.SatRedisGlobalConstant;
import com.ht.cloud.constant.SatCustomDictGlobalConstant;
import com.ht.cloud.model.bo.excel.IndirectInstructionBo;
import com.ht.cloud.model.bo.sync.SyncInsBo;
import com.ht.cloud.model.bo.sync.SyncInsGroupBo;
import com.ht.cloud.model.bo.sync.SyncSatelliteInsBo;
import com.ht.cloud.model.dto.InstructionApplyInfoDTO;
import com.ht.cloud.model.dto.QueryInstructionRecordDTO;
import com.ht.cloud.model.dto.QuerySatelliteDTO;
import com.ht.cloud.model.dto.ins.*;
import com.ht.cloud.model.dto.seq.BatchSaveInstructionSeqDTO;
import com.ht.cloud.model.dto.telemetry.QueryTelemetryListDto;
import com.ht.cloud.model.entity.*;
import com.ht.cloud.model.enums.ApplyStatus;
import com.ht.cloud.model.enums.InstructionTypeEnum;
import com.ht.cloud.model.enums.OperateType;
import com.ht.cloud.model.vo.ins.InstructionApplyLog;
import com.ht.cloud.model.vo.ins.InstructionJoinParamVo;
import com.ht.cloud.model.vo.ins.InstructionLogVo;
import com.ht.cloud.model.vo.ins.InstructionRecordVo;
import com.ht.cloud.model.vo.telemetry.TelemetryVO;
import com.ht.cloud.service.*;
import com.ht.cloud.service.feign.SatInstructionFeignService;
import com.ht.cloud.utils.ExcelUtils;
import com.ht.cloud.utils.JsonUtil;
import com.ht.cloud.utils.SatStpUtil;
import com.sf.api.feign.SpaceFusionBasicFeignService;
import com.sf.core.annotation.SatPermission;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.bo.permission.PermissionHandleDto;
import com.sf.core.model.bo.permission.UserPermissionBO;
import com.sf.core.model.bo.user.LoginUserInfo;
import com.sf.core.model.enums.ApiTypeEnum;
import com.sf.core.model.vo.VueBigSelectVO;
import com.sf.core.model.vo.VueSelectVO;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import com.sf.core.service.IRedisService;
import com.sf.core.utils.EntityValidateUtil;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.MD5Utils;
import com.sf.core.utils.Sm4Util;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.apache.ibatis.annotations.Param;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

import static com.ht.cloud.utils.ExcelUtils.setHeaderAlias;

/**
 * 指令管理
 */
@Slf4j
@Tag(name = "instructionController", description = "指令管理相关的接口，包括指令的创建、更新、删除、查询、审批等功能")
@RestController
@SatPermission(satellite = true, apiDesc = "指令管理")
@RequestMapping("instruction")
    public class InstructionController {

    @Autowired
    private IBInstructionGroupService instructionGroupService;

    @Autowired
    private IBInstructionService instructionService;

    @Autowired
    private ISInstructionUpdateLogService instructionUpdateLogService;

    @Autowired
    private SpaceFusionBasicFeignService spaceFusionBasicFeignService;

    @Autowired
    private IRTelemetryPlanInstructionService telemetryPlanInstructionService;

    @Autowired
    private IRedisService redisService;

    @Autowired
    private IBSatelliteService satelliteService;

    @Autowired
    private SatInstructionFeignService satInstructionFeignService;

    @Autowired
    private IDCustomDictService customDictService;

    /**
     * 添加或更新指令
     *
     * @param dataDto
     * @return
     */
    @Operation(summary = "添加或更新指令", description = "添加新指令或更新现有指令信息，包括指令的基本信息、审核流程等")
    @PostMapping("/saveOrUpdate")
    @SatPermission(satellite = true, apiDesc = "添加或更新指令")
    public CommonResponse<?> saveOrUpdate(@Valid @RequestBody SaveInsDTO dataDto) {
        BSatellite satellite = satelliteService.getById(dataDto.getSatelliteId());
        if (StrUtil.isBlank(satellite.getChiefDesigner())) {
            return CommonResponse.error("当前卫星未配置【主任设计师】");
        }
        LoginUserInfo user = SatStpUtil.getLoginInfo();
        Long curUserId = user.getUserId();
        LocalDateTime now = LocalDateTime.now();
        boolean isAdd = ObjectUtil.isEmpty(dataDto.getId());
        BInstruction instruction = new BInstruction();
        List<InstructionApplyInfoDTO> applyList = JacksonUtil.jsonToList(satellite.getChiefDesigner(),Long.class).stream().map(item -> new InstructionApplyInfoDTO(Long.valueOf(item), ApplyStatus.APPLY)).collect(Collectors.toList());;
        List<InstructionApplyInfoDTO> verifyList = new ArrayList<>();
        String beforeJson = null, afterJson = null;
        CommonResponse<?> response = checkInsCode(dataDto.getId(), dataDto.getSatelliteId(), dataDto.getCode());
        if (!response.isStatus()) {
            return response;
        }
        instruction.setVerifyId(dataDto.getVerifyId());
        if (isAdd) {
            instruction.setOperateType(OperateType.ADD);
            BeanUtil.copyProperties(dataDto, instruction);
            afterJson = JacksonUtil.toJsonString(instructionService.copyInsCoreData(instruction));
        } else {
            List<Long> ygUserList = getYgUserList();
            /* 校验通过后，才能更新修改内容 */
            instruction = instructionService.getById(dataDto.getId());
            if (ObjectUtil.isNull(instruction)) {
                return CommonResponse.error("指令ID错误！！！");
            }
            if (ApplyStatus.VERIFY.equals(instruction.getStatus())
                    || ApplyStatus.APPLY.equals(instruction.getStatus())) {
                return CommonResponse.error("当前指令正在审核，禁止更新");
            }
            instruction.setOperateType(OperateType.UPDATE);
            beforeJson = JacksonUtil.toJsonString(instructionService.copyInsCoreData(instruction));
            BInstruction newIns = new BInstruction();
            BeanUtil.copyProperties(dataDto, newIns);

            String changeJson = JacksonUtil.toJsonString(instructionService.copyInsCoreData(newIns));
            afterJson = JsonUtil.getChangeJson(beforeJson, changeJson);
        }
        instruction.resetVersion();
        instruction.setApplyInfo(JacksonUtil.toJsonString(applyList));
        instruction.setVerifyInfo(JacksonUtil.toJsonString(List.of(new InstructionApplyInfoDTO(instruction.getVerifyId(), ApplyStatus.VERIFY))));
        instruction.setCommitUserId(curUserId);
        instruction.setUpdateTime(now);
        instruction.setStatus(ApplyStatus.VERIFY);

        SInstructionUpdateLog log = instruction.newLog(now, curUserId, Boolean.FALSE);
        log.setBeforeInsInfo(beforeJson);
        log.setAfterInsInfo(afterJson);

        instructionService.saveOrUpdate(instruction);
        log.setInsId(instruction.getId());
        instructionUpdateLogService.save(log);
        return CommonResponse.success();
    }

    public CommonResponse<?> checkInsCode(Long insId, Long satelliteId, String insCode) {
        if (instructionService.lambdaQuery()
                .eq(BInstruction::getCode, insCode)
                .eq(BInstruction::getSatelliteId, satelliteId)
                .ne(ObjectUtil.isNotNull(insId), BInstruction::getId, insId).count() > 0) {
            return CommonResponse.error("指令代号已存在 ： " + insCode);
        }
        return CommonResponse.success();
    }

    @Operation(summary = "根据指令模板生成自定义指令", description = "通过Excel模板批量导入指令数据，生成自定义指令")
    @PostMapping("/exportExcel")
    @SatPermission(satellite = true, apiDesc = "根据指令模板生成自定义指令")
    public CommonResponse<?> exportExcel(MultipartFile file, @RequestParam Long satelliteId) {
        BSatellite satellite = satelliteService.getById(satelliteId);
        if (ObjectUtil.isNull(satellite)) {
            return CommonResponse.error("卫星ID错误");
        }
        if (StrUtil.isBlank(satellite.getChiefDesigner())) {
            return CommonResponse.error("当前卫星未配置【主任设计师】");
        }
        List<Long> chiefDesignerList = JacksonUtil.jsonToList(satellite.getChiefDesigner(),Long.class);
        String redisKey = String.format("%s_%s", "importExcel", satellite.getCnName());
        Object useObj = redisService.get(redisKey);
        if (ObjectUtil.isNotNull(useObj)) {
            return CommonResponse.error(useObj + "正在导入,请勿稍后操作");
        }
        Map<String, Long> userNameMap = new HashMap<>();
       spaceFusionBasicFeignService.userBasicMap().getInfo().forEach((key,vals)->{
           userNameMap.put(vals.getNickname(), key);
        });

        redisService.set(redisKey, SatStpUtil.getLoginInfo().getUsername());
        try {
            InputStream in = file.getInputStream();
            ExcelReader excelReader = ExcelUtil.getReader(in);

            List<String> sheetNames = excelReader.getSheetNames();
            if (CollectionUtil.isEmpty(sheetNames)) {
                return CommonResponse.error("空标签页");
            }
            ExcelUtils.setHeaderAlias(excelReader, ImportInsExcelDTO.class);
            BatchSaveInsDTO saveInsDTO = new BatchSaveInsDTO(satellite.getId());
            Map<String, String> insGodeMap = new HashMap<>();

            for (String sheetName : sheetNames) {
                excelReader.setSheet(sheetName);

                ImportInsGroupExcelDTO groupExcelDTO = new ImportInsGroupExcelDTO(sheetName);
                saveInsDTO.getDataList().add(groupExcelDTO);


                List<ImportInsExcelDTO> excelDTOList = excelReader.readAll(ImportInsExcelDTO.class);
                groupExcelDTO.setInsList(excelDTOList);

                String errorMsg = EntityValidateUtil.valid(excelDTOList);
                /* 参数校验 */
                if (StrUtil.isNotEmpty(errorMsg)) {
                    return CommonResponse.error(String.format("【%s】 校验错误 [%s]", sheetName, errorMsg));
                }
                Map<String, List<ImportInsExcelDTO>> insGodeGroupMap = excelDTOList.stream().collect(Collectors.groupingBy(ImportInsExcelDTO::getInsCode));
                // 指令代号重复校验
                for (String insCode : insGodeGroupMap.keySet()) {
                    if (insGodeGroupMap.get(insCode).size() > 1) {
                        return CommonResponse.error(String.format("【%s】 存在重复的指令代号 [%s]", sheetName, insCode));
                    }
                    String checkSheetName = insGodeMap.get(insCode);
                    if (StrUtil.isNotBlank(checkSheetName)) {
                        return CommonResponse.error(String.format("【%s】与 【%s】存在重复的指令代号 [%s]", sheetName, checkSheetName, insCode));
                    }
                    insGodeMap.put(insCode, sheetName);
                }

                for (ImportInsExcelDTO excelDTO : excelDTOList) {
                    excelDTO.setInsContent(excelDTO.getInsContent().replaceAll(StrUtil.SPACE, StrUtil.EMPTY));
                    if (!InstructionTypeEnum.checkExcelType(excelDTO.getInsType())) {
                        return CommonResponse.error(String.format("【%s】-%s存在错误的指令类型 [%s]", sheetName, excelDTO.getInsCode(), excelDTO.getInsType()));
                    }

                    Long verifyId = userNameMap.get(excelDTO.getVerifyUser());
                    if (ObjectUtil.isNull(verifyId)) {
                        return CommonResponse.error(String.format("【%s】与 【%s】存在错误的校对人 [%s]", sheetName, excelDTO.getInsCode(), excelDTO.getVerifyUser()));
                    }
                    excelDTO.setVerifyInfoList(Arrays.asList(new InstructionApplyInfoDTO(verifyId, ApplyStatus.VERIFY)));
                    excelDTO.setApplyInfoList(chiefDesignerList.stream().map(item -> (new InstructionApplyInfoDTO(item, ApplyStatus.APPLY))).collect(Collectors.toList()));
                }
            }

            // 加密（卫星ID+内容+用户ID+用户设备）
            String signKey = MD5Utils.toMD5(satellite.getId() + JacksonUtil.toJsonString(saveInsDTO.getDataList()) + StpUtil.getLoginIdAsString());
            saveInsDTO.setSignKey(signKey);
            return CommonResponse.success(saveInsDTO);
        } catch (Exception e) {
            e.printStackTrace();
            return CommonResponse.error("导入失败");
        } finally {
            redisService.del(redisKey);
        }
    }


    /**
     * 获取运管人员信息
     * @return
     */
    @Operation(summary = "获取运管人员信息", description = "获取运管人员下拉选择项")
    @SatPermission(apiDesc = "获取运管人员信息")
    @PostMapping("/ygUser")
    public CommonResponse<List<VueSelectVO>> ygUser( ) {
        List<VueSelectVO> vueSelectVOList = new ArrayList<>();
        Map<Long, UserBasicInfoVo> userBasicInfoVoMap = spaceFusionBasicFeignService.userBasicMap().getInfo();
        getYgUsers().forEach(item->{
            UserBasicInfoVo user = userBasicInfoVoMap.get(item);
            vueSelectVOList.add(VueSelectVO.makeVo(user.getNickname(), user.getId(), user.getAvatar(), String.valueOf(user.getDeptId())));
        });
        return CommonResponse.success(vueSelectVOList);
    }

    private List<Long> getYgUsers() {
        return JacksonUtil.jsonToList(customDictService.getValue(SatCustomDictGlobalConstant.SATELLITE_YG_USERS), Long.class);
    }

    /**
     * 指令序列模板解析
     *
     * @param file
     * @param satelliteId
     * @return
     */
    @Operation(summary = "指令序列模板解析", description = "解析指令序列Excel模板并生成批量保存数据")
    @SatPermission(apiDesc = "指令序列模板解析", satellite = true)
    @PostMapping("/instructionSeqAnalysis")
    public CommonResponse<BatchSaveInstructionSeqDTO> instructionSeqAnalysis(MultipartFile file, @RequestParam Long satelliteId) {
        BSatellite satellite = satelliteService.getById(satelliteId);
        if (ObjectUtil.isNull(satellite)) {
            return CommonResponse.error("卫星ID错误");
        }
        Long loginId = SatStpUtil.getLoginId();
        String redisKey = String.format("%s_%s", "importExcel", loginId);
        Object useObj = redisService.get(redisKey);
        if (ObjectUtil.isNotNull(useObj)) {
            return CommonResponse.error(useObj + "正在导入,请勿稍后操作");
        }
        redisService.set(redisKey, loginId);
        try {
            InputStream in = file.getInputStream();
            ExcelReader excelReader = ExcelUtil.getReader(in);
            List<String> sheetNames = excelReader.getSheetNames();
            if (CollectionUtil.isEmpty(sheetNames)) {
                return CommonResponse.error("空标签页");
            }

            List<BInstruction> instructionList = instructionService.lambdaQuery()
                    .select(BInstruction::getCode
                            , BInstruction::getId
                            , BInstruction::getFileCode
                            , BInstruction::getName
                            , BInstruction::getContent)
                    .eq(BInstruction::getSatelliteId, satelliteId)
                    .eq(BInstruction::getType, InstructionTypeEnum.INDIRECT_INSTRUCTION)
                    .list();

            Map<String, BInstruction> insCodeMap = instructionList.stream().collect(Collectors.toMap(BInstruction::getCode, e -> e));
            Map<String, BInstruction> insFileCodeMap = instructionList.stream().filter(item -> StrUtil.isNotBlank(item.getFileCode())).collect(Collectors.toMap(BInstruction::getFileCode, e -> e));

            setHeaderAlias(excelReader, InstructionSeqDTO.class);
            BatchSaveInstructionSeqDTO saveInsDTO = new BatchSaveInstructionSeqDTO(satellite.getId());
            String insCode = "0" + satellite.getInstructionSatelliteCode();
            for (String sheetName : sheetNames) {

                excelReader.setSheet(sheetName);
                InstructionSeqGroupDTO groupExcelDTO = new InstructionSeqGroupDTO(sheetName + "-批量");
                saveInsDTO.getDataList().add(groupExcelDTO);

                List<InstructionSeqDTO> excelDTOList = excelReader.readAll(InstructionSeqDTO.class);
                groupExcelDTO.setSeqList(excelDTOList);
                String errorMsg = EntityValidateUtil.valid(excelDTOList);

                AtomicInteger sortAtm = new AtomicInteger(1);
                excelDTOList.forEach(item -> {
                    item.setSort(sortAtm.incrementAndGet());
                });
                /* 参数校验 */
                if (StrUtil.isNotEmpty(errorMsg)) {
                    return CommonResponse.error(String.format("【%s】 校验错误 [%s]", sheetName, errorMsg));
                }
                // 间接指令校验
                List<InstructionSeqDTO> insSeqList = excelDTOList.stream().filter(item -> InstructionTypeEnum.INDIRECT_INSTRUCTION.getDesc().equals(item.getInsType())).collect(Collectors.toList());
                if (CollectionUtil.isNotEmpty(insSeqList)) {
                    for (InstructionSeqDTO curDto : insSeqList) {
                        int index = curDto.getSort();
                        if (StrUtil.isAllEmpty(curDto.getFileCode(), curDto.getInsCode())) {
                            return CommonResponse.error(String.format("【%s】 第 %s 行,指令代号和星时代号必填一个", sheetName, index));
                        }
                        BInstruction instruction = null;
                        if (StrUtil.isNotBlank(curDto.getInsCode())) {
                            instruction = insCodeMap.get(curDto.getInsCode());
                            if (ObjectUtil.isNull(instruction)) {
                                return CommonResponse.error(String.format("【%s】 第 %s 行,指令代号【%s】不存在", sheetName, index, curDto.getInsCode()));
                            }
                        }
                        if (StrUtil.isNotBlank(curDto.getFileCode()) && ObjectUtil.isNull(instruction)) {
                            instruction = insFileCodeMap.get(curDto.getFileCode());
                            if (ObjectUtil.isNull(instruction)) {
                                return CommonResponse.error(String.format("【%s】 第 %s 行,星上代号【%s】不存在", sheetName, index, curDto.getFileCode()));
                            }
                        }
                        curDto.setInsId(instruction.getId());
                        curDto.setInsCode(instruction.getCode());
                        curDto.setInsName(instruction.getName());
                        curDto.setFileCode(instruction.getFileCode());
                        curDto.setInsContent(instruction.getContent());
                    }
                }
                List<InstructionSeqDTO> blockSeqList = excelDTOList.stream().filter(item -> !InstructionTypeEnum.INDIRECT_INSTRUCTION.getDesc().equals(item.getInsType())).collect(Collectors.toList());
                if (CollectionUtil.isNotEmpty(blockSeqList)) {
                    for (InstructionSeqDTO curDto : blockSeqList) {
                        int index = curDto.getSort();
                        if (StrUtil.hasEmpty(curDto.getInsName(), curDto.getInsContent())) {
                            return CommonResponse.error(String.format("【%s】 第 %s 行,指令名称和指令内容必填", sheetName, index));
                        }
                        if (!insCode.equals(curDto.getInsContent().substring(0, insCode.length()))
                                || !curDto.getInsContent().matches("([0-9A-Z]{2})+")
                                || !Arrays.asList(9, 57, 121, 249).contains(curDto.getInsContent().length() / 2 - 7)) {
                            return CommonResponse.error(String.format("【%s】 第 %s 行,%s 指令码错误", sheetName, index, curDto.getInsType()));
                        }
                    }
                }
                if (insSeqList.size() + blockSeqList.size() != excelDTOList.size()) {
                    return CommonResponse.error(String.format("【%s】 存在错误的指令类型", sheetName));
                }
            }
            // 加密（卫星ID+内容+用户ID）
            String signKey = MD5Utils.toMD5(satellite.getId() + JacksonUtil.toJsonString(saveInsDTO.getDataList()) + StpUtil.getLoginIdAsString());
            saveInsDTO.setSignKey(signKey);
            return CommonResponse.success(saveInsDTO);
        } catch (Exception e) {
            e.printStackTrace();
            return CommonResponse.error("导入失败");
        } finally {
            redisService.del(redisKey);
        }
    }

    /**
     * 指令批量导入
     *
     * @return
     */
    @Operation(summary = "指令批量导入", description = "批量导入指令数据并保存指令与指令组")
    @SatPermission(apiDesc = "指令批量导入", satellite = true)
    @PostMapping("/excelBatchImport")
    public CommonResponse<?> excelBatchImport(@Valid @RequestBody BatchSaveInsDTO saveInsDTO) {
        BSatellite satellite = satelliteService.getById(saveInsDTO.getSatelliteId());
        if (ObjectUtil.isNull(satellite)) {
            return CommonResponse.error("文件名未读取到卫星标识");
        }

        LoginUserInfo loginInfo = SpaceFusionStpUtil.getLoginInfo();
        String redisKey = String.format("%s_%s_%s", "importExcel", satellite.getCnName(), loginInfo.getUserId());
        if (redisService.hasKey(redisKey)) {
            return CommonResponse.error("正在导入,请勿重复操作");
        }
        redisService.set(redisKey, Boolean.TRUE.toString());
        try {
            Long curUserId = StpUtil.getLoginIdAsLong();
            // 加密校对（卫星ID+内容+用户ID），避免修改参数
            String signKey = MD5Utils.toMD5(satellite.getId() + JacksonUtil.toJsonString(saveInsDTO.getDataList()) + curUserId);
            if (!StrUtil.equals(signKey, saveInsDTO.getSignKey())) {
                return CommonResponse.error("签名错误");
            }

            Map<String, BInstructionGroup> insGroupMap =
                    instructionGroupService.lambdaQuery().select(BInstructionGroup::getCode,BInstructionGroup::getName, BInstructionGroup::getId).eq(BInstructionGroup::getSatelliteId, saveInsDTO.getSatelliteId())
                            .list().stream().collect(Collectors.toMap(BInstructionGroup::showCode, e -> e));

            Map<String, Long> insCodeMap =
                    instructionService.lambdaQuery().select(BInstruction::getCode, BInstruction::getId).eq(BInstruction::getSatelliteId, saveInsDTO.getSatelliteId())
                            .list().stream().collect(Collectors.toMap(BInstruction::getCode, BInstruction::getId));

            LocalDateTime now = LocalDateTime.now();
            String desc = SatStpUtil.getLoginInfo().getUsername() + "-导入";
            List<BInstructionGroup> addGroupList = new ArrayList<>();
            List<BInstruction> addInsList = new ArrayList<>();
            List<SInstructionUpdateLog> addLogList = new ArrayList<>();

            for (ImportInsGroupExcelDTO groupInfo : saveInsDTO.getDataList()) {
                Set<String> errorInsCodeSet = groupInfo.getInsList().stream().filter(insDto -> insCodeMap.containsKey(insDto.getInsCode())).map(item -> item.getInsCode()).collect(Collectors.toSet());
                if (CollectionUtil.isNotEmpty(errorInsCodeSet)) {
                    return CommonResponse.error("指令代号重复：" + JacksonUtil.toJsonString(errorInsCodeSet));
                }
            }

            saveInsDTO.getDataList().forEach(groupInfo -> {
                BInstructionGroup instructionGroup = insGroupMap.getOrDefault(groupInfo.getGroupName(), new BInstructionGroup());
                if (ObjectUtil.isNull(instructionGroup.getId())) {
                    instructionGroup.setId(IdUtil.getSnowflakeNextId());
                    instructionGroup.setCreateUserId(curUserId);
                    instructionGroup.setCreateTime(now);
                    instructionGroup.setSatelliteId(satellite.getId());
                    instructionGroup.setCode(PinyinUtil.getFirstLetter(groupInfo.getGroupName(), StrUtil.EMPTY).toUpperCase());
                    instructionGroup.setName(groupInfo.getGroupName());
                    instructionGroup.setDescription(desc);
                    addGroupList.add(instructionGroup);
                }
                groupInfo.getInsList().stream().filter(insDto -> !insCodeMap.containsKey(insDto.getInsCode())).forEach(insExcelDTO -> {
                    BInstruction instruction = new BInstruction();
                    instruction.setId(IdUtil.getSnowflakeNextId());
                    instruction.setVersionId(instruction.getId());
                    instruction.setCode(insExcelDTO.getInsCode());
                    instruction.setName(insExcelDTO.getInsName());
                    instruction.setSatelliteId(satellite.getId());
                    instruction.setGroupId(instructionGroup.getId());
                    instruction.setStatus(ApplyStatus.VERIFY);
                    instruction.setOperateType(OperateType.ADD);
                    instruction.setIsDisable(!"是".equals(insExcelDTO.getEnable()));
                    instruction.setContent(insExcelDTO.getInsContent());
                    instruction.setType(InstructionTypeEnum.getEnum(insExcelDTO.getInsType()));
                    instruction.setFileCode(insExcelDTO.getFileCode());
                    instruction.setUpdateTime(now);
                    instruction.setCommitUserId(curUserId);
                    addInsList.add(instruction);

                    instruction.setVerifyId(insExcelDTO.getVerifyInfoList().get(0).getUserId());
                    instruction.setVerifyInfo(JacksonUtil.toJsonString(insExcelDTO.getVerifyInfoList()));
                    instruction.setApplyInfo(JacksonUtil.toJsonString(insExcelDTO.getApplyInfoList()));

                    SInstructionUpdateLog addLog = instruction.newLog(now, curUserId, Boolean.FALSE);
                    addLog.setOperateType(OperateType.ADD);
                    addLog.setAfterInsInfo(JacksonUtil.toJsonString(instructionService.copyInsCoreData(instruction)));

                    addLogList.add(addLog);
                });
            });

            if (CollectionUtil.isNotEmpty(addGroupList)) {
                instructionGroupService.saveBatch(addGroupList);
            }

            if (CollectionUtil.isNotEmpty(addInsList)) {
                instructionService.saveBatch(addInsList);
                instructionUpdateLogService.saveBatch(addLogList);
            }
        } catch (Exception e) {
            log.error("导入失败", e);
            return CommonResponse.error("导入失败");
        } finally {
            redisService.del(redisKey);
        }
        return CommonResponse.success();
    }

    /**
     * 指令审批
     *
     * @param dataDto
     * @return
     */
    @Operation(summary = "指令审批", description = "对指令进行审批操作，更新指令状态")
    @SatPermission(apiDesc = "指令审批", satellite = true)
    @PostMapping("/operateIns")
    public CommonResponse<?> operateIns(@Valid @RequestBody OperateInsDTO dataDto) {
        Long curUserId = StpUtil.getLoginIdAsLong();
        dataDto.setLoginId(curUserId);
        List<BInstruction> instructionList = instructionService.getOperateInsList(dataDto);
        if (CollectionUtil.isEmpty(instructionList)
                || instructionList.size() != dataDto.getInsList().size()) {
            return CommonResponse.error("不存在可以操作的指令！请重新选择");
        }
        LocalDateTime now = LocalDateTime.now();
        // 批量状态设置
        setUserOperateInfo(instructionList, dataDto.getSuccess(), curUserId, now, dataDto.getDescription());
        List<BInstruction> batchUpdateInsList = new ArrayList<>();
        List<SInstructionUpdateLog> addLogList = new ArrayList<>();
        instructionList.forEach(bInstruction -> {
            switch (bInstruction.getStatus()) {
                case VERIFY_FAIL:
                    log.info("校验失败...{} ", bInstruction.getId());
                    normalOperate(curUserId, now, bInstruction, ApplyStatus.VERIFY_FAIL, batchUpdateInsList, addLogList);
                    break;
                case APPLY:
                    log.info("校验成功...审核中{} ", bInstruction.getId());
                    normalOperate(curUserId, now, bInstruction, ApplyStatus.APPLY, batchUpdateInsList, addLogList);
                    break;
                case APPLY_FAIL:
                    log.info("审核失败...{} ", bInstruction.getId());
                    normalOperate(curUserId, now, bInstruction, ApplyStatus.APPLY_FAIL, batchUpdateInsList, addLogList);
                    break;
                case APPLY_SUCCESS:
                    log.info("审核成功...{} ", bInstruction.getId());
                    normalOperate(curUserId, now, bInstruction, ApplyStatus.APPLY_SUCCESS, batchUpdateInsList, addLogList);
                    break;
                default:
                    log.error("暂不支持{} ", bInstruction.getId());
                    break;
            }
        });

        List<BInstruction> applyFinishList = instructionList.stream().filter(item -> ApplyStatus.APPLY_SUCCESS.equals(item.getStatus())).collect(Collectors.toList());
        if (CollectionUtil.isNotEmpty(applyFinishList)) {
            applySuccess(applyFinishList);
            satInstructionFeignService.syncInstruction(new SyncInstructionDTO(applyFinishList));
        }

        if (CollectionUtil.isNotEmpty(batchUpdateInsList)) {
            instructionService.updateBatchApply(batchUpdateInsList);
        }
        addLogList.forEach(item -> {
            item.setDescription(dataDto.getDescription());
        });
        instructionUpdateLogService.saveBatch(addLogList);
        return CommonResponse.success();
    }

    public void changeApplyStatus(List<InstructionApplyInfoDTO> applyInfoDTOList, Long userId, ApplyStatus status
            , LocalDateTime now, String desc) {
        applyInfoDTOList.stream().filter(item -> item.getUserId().equals(userId)).forEach(item -> {
            item.setStatus(status);
            item.setApplyTime(now);
            item.setDesc(desc);
        });
    }


    public void applySuccess(List<BInstruction> applyFinishList) {
        List<BInstruction> updateInsList = applyFinishList.stream().filter(item -> OperateType.UPDATE.equals(item.getOperateType())).collect(Collectors.toList());
        List<BInstruction> removeInsList = applyFinishList.stream().filter(item -> OperateType.DELETE.equals(item.getOperateType())).collect(Collectors.toList());
        List<BInstruction> disableInsList = applyFinishList.stream().filter(item -> OperateType.DISABLE.equals(item.getOperateType())).collect(Collectors.toList());
        List<BInstruction> enableInsList = applyFinishList.stream().filter(item -> OperateType.ENABLE.equals(item.getOperateType())).collect(Collectors.toList());

        /* 删除 */
        if (CollectionUtil.isNotEmpty(removeInsList)) {
            instructionService.removeBatchByIds(removeInsList.stream().map(BInstruction::getId).collect(Collectors.toList()));
        }

        if (CollectionUtil.isNotEmpty(disableInsList)) {
            instructionService.lambdaUpdate()
                    .set(BInstruction::getIsDisable, Boolean.TRUE)
                    .in(BInstruction::getId, disableInsList.stream().map(BInstruction::getId).collect(Collectors.toList()))
                    .update();
        }

        if (CollectionUtil.isNotEmpty(enableInsList)) {
            instructionService.lambdaUpdate()
                    .set(BInstruction::getIsDisable, Boolean.FALSE)
                    .in(BInstruction::getId, enableInsList.stream().map(BInstruction::getId).collect(Collectors.toList()))
                    .update();
        }
        if (CollectionUtil.isNotEmpty(updateInsList)) {
            List<BInstruction> instructionList = instructionUpdateLogService
                    .getLastVersionList(updateInsList.stream().map(BInstruction::getVersionId).collect(Collectors.toList()))
                    .stream().map(item -> {
                        BInstruction ins = JacksonUtil.parseObject(item.getAfterInsInfo(), BInstruction.class);
                        ins.setId(item.getInsId());
                        return ins;
                    }).collect(Collectors.toList());
            instructionService.updateBatchById(instructionList);
        }
    }

    private void setUserOperateInfo(List<BInstruction> instructionList, Boolean success, Long curUserId, LocalDateTime now, String desc) {
        instructionList.forEach(instruction -> {
            instruction.initApplyInfo();
            if (ApplyStatus.APPLY.equals(instruction.getStatus())) {
                instruction.setStatus(success ? ApplyStatus.APPLY_SUCCESS : ApplyStatus.APPLY_FAIL);
                changeApplyStatus(instruction.getApplyInfoList(), curUserId, instruction.getStatus(), now, desc);
            } else {
                instruction.setStatus(success ? ApplyStatus.APPLY : ApplyStatus.VERIFY_FAIL);
                changeApplyStatus(instruction.getVerifyInfoList(), curUserId, instruction.getStatus(), now, desc);
            }
            instruction.setApplyInfo(JacksonUtil.toJsonString(instruction.getApplyInfoList()));
            instruction.setVerifyInfo(JacksonUtil.toJsonString(instruction.getVerifyInfoList()));
            instruction.setUpdateTime(now);
        });
    }

    /**
     * 获取操作人员列表
     *
     * @param getOperateUser
     * @return
     */
    @Operation(summary = "获取操作人员列表", description = "根据操作类型获取指令审批/申请人员列表")
    @PostMapping("/getOperateUser")
    @SatPermission(apiDesc = "获取操作人员列表", satellite = true)
    public CommonResponse<Map<ApplyStatus, List<VueSelectVO>>> getOperateUser(@RequestBody GetOperateUser getOperateUser) {
        BSatellite satellite = satelliteService.getById(getOperateUser.getSatelliteId());
        if (ObjectUtil.isNull(satellite)) {
            return CommonResponse.error("文件名未读取到卫星标识");
        }

        if (StrUtil.isBlank(satellite.getChiefDesigner())) {
            return CommonResponse.error("当前卫星未配置【主任设计师】");
        }

        BInstruction instruction = null;
        if (!OperateType.ADD.equals(getOperateUser.getOperateType())) {
            instruction = instructionService.lambdaQuery().select(BInstruction::getVerifyId).eq(BInstruction::getId, getOperateUser.getDataId()).one();
            if (ObjectUtil.isNull(instruction)) {
                return CommonResponse.error("指令ID不存在");
            }
        }

        /**
         * 创建     专业组    主任设计师（或签）
         * 编辑     专业组（创建）/运管人员（或签）   主任设计师（或签）
         * 禁用     专业组（创建）/主任设计师 （或签） 运管人员 （或签）
         * 删除     主任设计师 （或签） 运管人员（或签）
         */
        Map<ApplyStatus, List<VueSelectVO>> retMap = new HashMap<>();
        List<Long> chiefDesignerList = JacksonUtil.jsonToList(satellite.getChiefDesigner(),Long.class);
        List<Long> ygUserList = getYgUsers();

        List<Long> applyUserList = new ArrayList<>();
        List<Long> verifyUserList = new ArrayList<>();

        switch (getOperateUser.getOperateType()) {
            case ADD -> {
                verifyUserList = spaceFusionBasicFeignService.userBasicMap().getInfo().keySet().stream().toList();
                applyUserList.addAll(chiefDesignerList);
            }
            case UPDATE -> {
                verifyUserList.add(instruction.getVerifyId());
                verifyUserList.addAll(ygUserList);
                applyUserList.addAll(chiefDesignerList);
            }
            case DELETE -> {
                verifyUserList.add(instruction.getVerifyId());
                verifyUserList.addAll(chiefDesignerList);
                applyUserList.addAll(ygUserList);
            }
            case DISABLE -> {
                verifyUserList.addAll(chiefDesignerList);
                applyUserList.addAll(ygUserList);
            }
        }

        Map<Long, UserBasicInfoVo> userBasicInfoVoMap = spaceFusionBasicFeignService.userBasicMap().getInfo();
        retMap.put(ApplyStatus.VERIFY, verifyUserList.stream().map(item -> {
            UserBasicInfoVo userBasicInfoVo = userBasicInfoVoMap.get(item);
            return new VueSelectVO(userBasicInfoVo.getNickname(), userBasicInfoVo.getId());

        }).collect(Collectors.toList()));

        retMap.put(ApplyStatus.APPLY, applyUserList.stream().map(item -> {
            UserBasicInfoVo userBasicInfoVo = userBasicInfoVoMap.get(item);
            return new VueSelectVO(userBasicInfoVo.getNickname(), userBasicInfoVo.getId());

        }).collect(Collectors.toList()));
        return CommonResponse.success(retMap);
    }


    /**
     * 修改指令状态
     *
     * @param useStatusDTO
     * @return
     */
    @Operation(summary = "修改指令状态", description = "启用或禁用指令并提交审批")
    @PostMapping("/changeStatus")
    @SatPermission(apiDesc = "修改指令状态", satellite = true)
    public CommonResponse<?> changeStatus(@RequestBody UpdateInsUseStatusDTO useStatusDTO) {
        OperateType operateType = useStatusDTO.isEnable() ? OperateType.ENABLE : OperateType.DISABLE;

        BInstruction instruction = instructionService.lambdaQuery().in(BInstruction::getId, useStatusDTO.getDataId()).notIn(BInstruction::getStatus, Arrays.asList(ApplyStatus.VERIFY, ApplyStatus.APPLY)).one();
        if (ObjectUtil.isNull(instruction)) {
            return CommonResponse.error("不可修改状态的指令，请检查");
        }
        List<Long> ygUserList = getYgUsers();
        BSatellite satellite = satelliteService.getById(instruction.getSatelliteId());
        List<InstructionApplyInfoDTO> applyList = ygUserList.stream().map(item -> new InstructionApplyInfoDTO(item, ApplyStatus.APPLY)).collect(Collectors.toList());
        List<InstructionApplyInfoDTO> chiefDesignerList = StrUtil.split(satellite.getChiefDesigner(), StrUtil.COMMA).stream().map(item -> new InstructionApplyInfoDTO(Long.valueOf(item), ApplyStatus.VERIFY)).collect(Collectors.toList());
        chiefDesignerList.add(new InstructionApplyInfoDTO(instruction.getVerifyId(), ApplyStatus.VERIFY));

        String appJson = JacksonUtil.toJsonString(applyList), chiefJson = JacksonUtil.toJsonString(chiefDesignerList);

        /*  批量删除指令申请 */
        Long curUserId = StpUtil.getLoginIdAsLong();
        LocalDateTime now = LocalDateTime.now();

        instruction.setVerifyInfo(chiefJson);
        instruction.setApplyInfo(appJson);
        instruction.setOperateType(operateType);
        instruction.setStatus(ApplyStatus.VERIFY);
        instruction.resetVersion();
        instruction.setCommitUserId(curUserId);


        SInstructionUpdateLog log = instruction.newLog(now, curUserId, Boolean.FALSE);
        log.setDescription(operateType.getDesc() + "-申请");
        log.setOperateType(operateType);
        log.setBeforeInsInfo(JacksonUtil.toJsonString(instructionService.copyInsCoreData(instruction)));

        instructionService.updateBatchVersion(Arrays.asList(instruction));
        instructionUpdateLogService.save(log);
        return CommonResponse.success();

    }


    private void normalOperate(Long curUserId, LocalDateTime now, BInstruction instruction, ApplyStatus applyStatus, List<BInstruction> batchUpdateInsList, List<SInstructionUpdateLog> addLogList) {
        instruction.setApplyInfo(JacksonUtil.toJsonString(instruction.getApplyInfoList()));
        instruction.setVerifyInfo(JacksonUtil.toJsonString(instruction.getVerifyInfoList()));
        batchUpdateInsList.add(instruction);
        SInstructionUpdateLog addLog = instruction.newLog(now, curUserId, Boolean.FALSE);
        addLogList.add(addLog);
        if (!ApplyStatus.APPLY.equals(applyStatus)) {
            addLog.setComplete(Boolean.TRUE);
        }
    }


    /**
     * 获取指令列表
     */
    @Operation(summary = "获取指令列表", description = "根据条件查询指令列表")
    @SatPermission(apiDesc = "获取指令列表", satellite = true)
    @PostMapping("/getList")
    public CommonResponse<List<BInstruction>> getList(@Valid @RequestBody QueryInsDTO query) {
        List<BInstruction> instructionGroupList = instructionService.lambdaQuery()
                .select(BInstruction::getId,
                        BInstruction::getCode,
                        BInstruction::getFileCode,
                        BInstruction::getName,
                        BInstruction::getType,
                        BInstruction::getContent,
                        BInstruction::getStatus,
                        BInstruction::getIsDisable,
                        BInstruction::getUpdateTime,
                        BInstruction::getSatelliteId,
                        BInstruction::getGroupId,
                        BInstruction::getVerifyId)
                .eq(ObjectUtil.isNotNull(query.getSatelliteId()), BInstruction::getSatelliteId, query.getSatelliteId())
                .in(CollectionUtil.isNotEmpty(query.getGroupIdList()), BInstruction::getGroupId, query.getGroupIdList())
                .eq(ObjectUtil.isNotNull(query.getStatus()), BInstruction::getStatus, query.getStatus())
                .eq(ObjectUtil.isNotNull(query.getType()), BInstruction::getType, query.getType())
                .and(StrUtil.isNotBlank(query.getInsData()), i -> i.like(BInstruction::getFileCode, query.getInsData())
                        .or(i2 -> i2.like(BInstruction::getCode, query.getInsData()))
                        .or(i3 -> i3.like(BInstruction::getName, query.getInsData()))
                        .or(i4 -> i4.like(BInstruction::getContent, query.getInsData())
                        ))
                .orderByAsc(BInstruction::getCode).list();

        if (CollectionUtil.isNotEmpty(instructionGroupList) && query.isShowDetail()) {
            Map<Long, String> groupMap = instructionGroupService.lambdaQuery().in(BInstructionGroup::getId, instructionGroupList.stream().map(item -> item.getGroupId()).collect(Collectors.toSet())).list().stream().collect(Collectors.toMap(BInstructionGroup::getId, BInstructionGroup::showCode));
            Map<Long, String> satelliteNameMap = satelliteService.lambdaQuery().in(BSatellite::getId, instructionGroupList.stream().map(item -> item.getSatelliteId()).collect(Collectors.toSet())).list().stream()
                    .collect(Collectors.toMap(BSatellite::getId, BSatellite::getCnName));
            List<Long> updateIdList = instructionGroupList.stream().filter(item -> OperateType.UPDATE.equals(item.getOperateType())).map(item -> item.getId()).collect(Collectors.toList());
            if (CollectionUtil.isNotEmpty(updateIdList)) {
                Map<Long, SInstructionUpdateLog> updateLogMap = instructionUpdateLogService.getLastLogList(updateIdList, OperateType.UPDATE).stream().collect(Collectors.toMap(SInstructionUpdateLog::getInsId, item -> item));
                instructionGroupList.forEach(instruction -> {
                    instruction.setUpdateLog(updateLogMap.get(instruction.getId()));
                });
            }
            instructionGroupList.forEach(instruction -> {
                instruction.setGroupInfo(groupMap.get(instruction.getGroupId()));
                instruction.setSatelliteName(satelliteNameMap.get(instruction.getSatelliteId()));
                instruction.setStatusDesc(instruction.getStatus().getDesc());
                instruction.setTypeDesc(instruction.getType().getDesc());
            });
        }

        return CommonResponse.success(instructionGroupList);
    }


    /**
     * 获取审批列表
     *
     * @param query
     * @return
     */
    @Operation(summary = "获取审批列表", description = "分页查询指令审批列表")
    @PostMapping("/getManageList")
    @SatPermission(apiDesc = "获取审批列表")
    public CommonResponse<?> getManageList(@Valid @RequestBody QueryApplyInsDTO query) {
        Long loginId = StpUtil.getLoginIdAsLong();
        query.setLoginIdStr(loginId);

        Page<BInstruction> pageData = instructionService.getManageList(query);
        List<BInstruction> instructionGroupList = pageData.getRecords();
        if (CollectionUtil.isNotEmpty(instructionGroupList)) {
            Map<Long, String> groupNameMap = instructionGroupService.getGroupMap(instructionGroupList.stream().map(item -> item.getId()).collect(Collectors.toSet()));
            Map<Long, String> satNameMap = satelliteService.lambdaQuery().select(BSatellite::getId, BSatellite::getCnName).in(BSatellite::getId, instructionGroupList.stream().map(item -> item.getSatelliteId()).collect(Collectors.toSet())).list().stream().collect(Collectors.toMap(BSatellite::getId, BSatellite::getCnName));
            instructionGroupList.forEach(item -> {
                item.initApplyInfo();
                item.setSatelliteName(satNameMap.get(item.getSatelliteId()));
                item.setGroupInfo(groupNameMap.get(item.getId()));
            });
            List<Long> versionIdList = instructionGroupList.stream().filter(item -> OperateType.UPDATE.equals(item.getOperateType())).map(item -> item.getVersionId()).collect(Collectors.toList());
            if (CollectionUtil.isNotEmpty(versionIdList)) {
                Map<Long, SInstructionUpdateLog> updateLogMap = instructionUpdateLogService.getLastVersionList(versionIdList).stream().collect(Collectors.toMap(SInstructionUpdateLog::getInsId, item -> item));
                instructionGroupList.forEach(instruction -> {
                    instruction.setUpdateLog(updateLogMap.get(instruction.getId()));
                });
            }
        }
        return CommonResponse.success(pageData);
    }

    /**
     * 我发起的流程
     *
     * @param query
     * @return
     */
    @Operation(summary = "我发起的流程", description = "查询当前用户发起的指令审批流程列表")
    @SatPermission(apiDesc = "我发起的流程")
    @PostMapping("/myApplyList")
    public CommonResponse<?> myApplyList(@Valid @RequestBody QueryApplyCenterInsDTO query) {
        Long loginId = StpUtil.getLoginIdAsLong();
        query.setLoginId(loginId);

        if (ObjectUtil.isNull(query.getEndTime())) {
            query.setEndTime(LocalDateTime.now());
        }
        // 默认查30天之内
        if (ObjectUtil.isNull(query.getStartTime())) {
            query.setStartTime(query.getEndTime().minusDays(7));
        }
        Page<InstructionApplyLog> pageData = instructionUpdateLogService.myApplyList(query);
        List<InstructionApplyLog> instructionGroupList = pageData.getRecords();
        if (CollectionUtil.isNotEmpty(instructionGroupList)) {
            instructionGroupList.stream().sorted(Comparator.comparing(InstructionApplyLog::getEndTime));
            List<Long> versionIdList = instructionGroupList.stream().map(item -> item.getVersionId()).collect(Collectors.toList());
            Map<Long, InstructionApplyLog> updateLogMap = instructionUpdateLogService.lastApplyList(versionIdList).stream().collect(Collectors.toMap(InstructionApplyLog::getVersionId, item -> item));
            instructionGroupList.forEach(instructionApplyLog -> {
                instructionApplyLog.initCoreData();
            });
            Map<Long, String> insGroupMap =
                    instructionGroupService.lambdaQuery().select(BInstructionGroup::getCode, BInstructionGroup::getName, BInstructionGroup::getId).in(BInstructionGroup::getId,
                                    instructionGroupList.stream().map(item -> item.getInsData().getGroupId()).collect(Collectors.toSet()))
                            .list().stream().collect(Collectors.toMap(BInstructionGroup::getId, BInstructionGroup::showCode));
            Map<Long, String> satNameMap = satelliteService.lambdaQuery().select(BSatellite::getId, BSatellite::getCnName).in(BSatellite::getId, instructionGroupList.stream().map(item -> item.getSatelliteId()).collect(Collectors.toSet())).list().stream().collect(Collectors.toMap(BSatellite::getId, BSatellite::getCnName));
            instructionGroupList.forEach(instructionApplyLog -> {
                instructionApplyLog.setSatelliteName(satNameMap.get(instructionApplyLog.getSatelliteId()));
                instructionApplyLog.setGroupInfo(insGroupMap.get(instructionApplyLog.getInsData().getGroupId()));
                InstructionApplyLog applyLog = updateLogMap.get(instructionApplyLog.getVersionId());
                if (ObjectUtil.isNotNull(applyLog)) {
                    applyLog.initHistoryData(instructionApplyLog);
                } else {
                    instructionApplyLog.initHistoryData(instructionApplyLog);
                }
            });
        }
        return CommonResponse.success(pageData);
    }


    /**
     * 待审批统计
     *
     * @param query
     * @return
     */
    @Operation(summary = "待审批统计", description = "统计当前用户待审批的指令数量")
    @SatPermission(apiDesc = "待审批统计")
    @PostMapping("/getManageCount")
    public CommonResponse<?> getManageCount(@Valid @RequestBody QueryApplyInsDTO query) {
        Long loginId = StpUtil.getLoginIdAsLong();
        query.setLoginIdStr(loginId);
        List<Long> satelliteIdList = List.of();
        query.setSatelliteIdList(satelliteIdList);
        return CommonResponse.success(instructionService.manageCount(query));
    }

    private List<Long> getYgUserList() {
        return List.of();
    }

    /**
     * 批量删除指令
     *
     * @return
     */
    @Operation(summary = "批量删除指令", description = "批量删除指令并提交删除审批")
    @PostMapping("/remove")
    @SatPermission(apiDesc = "批量删除指令", satellite = true)
    public CommonResponse<?> remove(@RequestBody BatchRemoveInsDTO removeInsDTO) {
        List<BInstruction> instructionList = instructionService.lambdaQuery().in(BInstruction::getId, removeInsDTO.getDataList()).notIn(BInstruction::getStatus, Arrays.asList(ApplyStatus.VERIFY, ApplyStatus.APPLY)).list();
        if (CollectionUtil.isEmpty(instructionList)
                || instructionList.size() != removeInsDTO.getDataList().size()) {
            return CommonResponse.error("存在不可删除的指令，请检查");
        }
        List<Long> ygUserList = getYgUserList();
        if (CollectionUtil.isEmpty(ygUserList)) {
            return CommonResponse.error("当前卫星未配置【运管人员】");
        }

        BSatellite satellite = satelliteService.getById(removeInsDTO.getSatelliteId());

        List<InstructionApplyInfoDTO> applyList = ygUserList.stream().map(item -> new InstructionApplyInfoDTO(item, ApplyStatus.APPLY)).collect(Collectors.toList());
        List<InstructionApplyInfoDTO> chiefDesignerList = StrUtil.split(satellite.getChiefDesigner(), StrUtil.COMMA).stream().map(item -> new InstructionApplyInfoDTO(Long.valueOf(item), ApplyStatus.VERIFY)).collect(Collectors.toList());

        String appJson = JacksonUtil.toJsonString(applyList), chiefJson = JacksonUtil.toJsonString(chiefDesignerList);

        /*  批量删除指令申请 */
        Long curUserId = StpUtil.getLoginIdAsLong();
        LocalDateTime now = LocalDateTime.now();
        List<SInstructionUpdateLog> addLogs = new ArrayList<>();
        instructionList.forEach(instruction -> {
            instruction.setVerifyInfo(chiefJson);
            instruction.setApplyInfo(appJson);
            instruction.setCommitUserId(curUserId);
            instruction.setOperateType(OperateType.DELETE);
            instruction.setStatus(ApplyStatus.VERIFY);
            instruction.resetVersion();
            SInstructionUpdateLog log = instruction.newLog(now, curUserId, Boolean.FALSE);
            log.setDescription("删除申请");
            log.setBeforeInsInfo(JacksonUtil.toJsonString(instructionService.copyInsCoreData(instruction)));
            log.setOperateType(OperateType.DELETE);
            addLogs.add(log);
        });

        instructionService.updateBatchVersion(instructionList);
        instructionUpdateLogService.saveBatch(addLogs);
        return CommonResponse.success();
    }


    /**
     * 获取指令日志列表
     *
     * @return
     */
    @Operation(summary = "获取指令日志列表", description = "查询指定指令的更新日志列表")
    @PostMapping("/getInsLogList")
    @SatPermission(satellite = true, apiDesc = "获取指令日志列表")
    public CommonResponse<List<InstructionLogVo>> getInsLogList(@Param("insId") Long insId) {
        List<SInstructionUpdateLog> instructionUpdateLogs = instructionUpdateLogService.lambdaQuery()
                .eq(SInstructionUpdateLog::getInsId, insId)
//                .eq(SInstructionUpdateLog::getVersionId,instructionService.getById(insId).getVersionId())
                .orderByAsc(SInstructionUpdateLog::getCreateTime).list();
        if (CollectionUtil.isNotEmpty(instructionUpdateLogs)) {
            Map<Long, UserBasicInfoVo> basicInfoVoMap = spaceFusionBasicFeignService.userBasicMap().getInfo();

            return CommonResponse.success(instructionUpdateLogs.stream().map(item -> {
                InstructionLogVo vo = transInsLogVo(item);
                vo.setUserInfo(basicInfoVoMap.get(item.getCreateUserId()));
                return vo;
            }).collect(Collectors.toList()));
        }
        return CommonResponse.success();
    }

    public InstructionLogVo transInsLogVo(SInstructionUpdateLog updateLog) {
        InstructionLogVo vo = new InstructionLogVo(updateLog.getInsStatus(), updateLog.getOperateType(), updateLog.getBeforeInsInfo(), updateLog.getAfterInsInfo(), updateLog.getDescription(), updateLog.getCreateTime());
        if (3 == vo.getInsStatus().getBeforeStatus()) {
            vo.setApplyInfo(JacksonUtil.jsonToList(updateLog.getApplyInfo(), InstructionApplyInfoDTO.class));
        } else {
            vo.setApplyInfo(JacksonUtil.jsonToList(updateLog.getVerifyInfo(), InstructionApplyInfoDTO.class));
        }
        return vo;
    }


    /**
     * 获取卫星授权指令信息。
     * <p>
     * 该方法通过传入的 `satelliteDTO` 参数，查询当前用户对指定卫星的授权指令。如果用户为普通用户，首先从缓存中获取其权限数据，若缓存中没有则从数据库获取；如果用户为管理员，则直接获取卫星指令权限信息。
     * 最后将获取到的授权信息进行加工处理，返回前端用于展示。
     *
     * @param satelliteDTO 包含卫星ID等查询条件的DTO对象
     * @return 返回包含授权指令信息的 `CommonResponse<List<VueBigSelectVO>>` 对象
     */
    @Operation(summary = "获取卫星授权指令信息", description = "获取当前用户对指定卫星的授权指令信息")
    @PostMapping(value = "/getAssignInfo")
    @SatPermission(satellite = true, apiDesc = "获取卫星授权指令信息")
    public CommonResponse<List<VueBigSelectVO>> getParamAssignInfo(@RequestBody @Valid QuerySatelliteDTO satelliteDTO) {
        // 创建一个权限处理DTO对象
        PermissionHandleDto permissionHandleDto = new PermissionHandleDto();

        // 判断当前用户是否为普通用户
        if (SatStpUtil.isCommonUser()) {
            // 如果是普通用户，从缓存中获取其对应的卫星授权指令信息
            String redisKey = SatRedisGlobalConstant.HASH_SMC_BASIC_USER_PARAM + SatStpUtil.getLoginId();

            // 从Redis缓存中获取用户卫星ID对应的权限数据
            Object cacheObj = redisService.hGet(redisKey, satelliteDTO.getSatelliteId().toString());

            // 如果缓存中有权限数据，处理该数据
            if (ObjectUtil.isNotNull(cacheObj)) {
                // 将缓存中的权限数据转换为 UserPermissionBO 对象列表
                List<UserPermissionBO> userPermissionBOList = JacksonUtil.jsonToList((String) cacheObj, UserPermissionBO.class);

                // 遍历权限列表，根据权限类型为权限处理对象添加不同的权限信息
                userPermissionBOList.forEach(teamPermission -> {
                    switch (teamPermission.getType()) {
                        // case INSTRUCTION:
                        //     // 如果是指令权限，添加指令权限
                        //     teamPermissionService.appendInstructionPermission(permissionHandleDto, teamPermission.getReferenceId());
                        //     break;
                        // case INSTRUCTION_GROUP:
                        //     // 如果是指令组权限，添加指令组权限
                        //     teamPermissionService.appendInstructionGroupPermission(permissionHandleDto, teamPermission.getReferenceId());
                        //     break;
                        // case ALL_INSTRUCTION:
                        //     // 如果是全部指令权限，添加卫星指令权限
                        //     teamPermissionService.appendSatelliteInstructionPermission(permissionHandleDto, teamPermission.getReferenceId());
                        //     break;
                    }
                });
            }
        } else {
            // 如果是管理员用户，直接获取卫星指令权限
            // teamPermissionService.appendSatelliteInstructionPermission(permissionHandleDto, satelliteDTO.getSatelliteId());
        }

        // 从数据库查询指定卫星的所有指令内容，并将指令ID与内容映射成一个Map
        Map<Long, String> insContentMap = instructionService.lambdaQuery()
                .select(BInstruction::getId, BInstruction::getContent)
                .eq(BInstruction::getSatelliteId, satelliteDTO.getSatelliteId())
                .list()
                .stream()
                .collect(Collectors.toMap(BInstruction::getId, BInstruction::getContent));

        // 遍历权限处理DTO中的 `VueBigSelectVO` 列表，填充每个选项的内容
        permissionHandleDto.getVueBigSelectVOList().forEach(vueBigSelectVO -> {
            vueBigSelectVO.getC().forEach(subVo -> {
                // 将指令ID对应的内容赋值给选项的K字段
                subVo.setK(insContentMap.get(Long.parseLong(subVo.getV())));
            });
        });

        // 返回包含处理后的指令信息的成功响应
        return CommonResponse.success(permissionHandleDto.getVueBigSelectVOList());
    }

    /**
     * 指令关联参数查询。
     * <p>
     * 根据提供的查询条件，查询并返回指令关联的参数信息。系统会根据查询条件获取相关联的指令参数数据，并以结构化形式返回。
     * </p>
     *
     * @param query 查询条件，包括指令和参数关联的相关信息
     * @return 返回包含指令关联参数列表的响应对象
     */
    @Operation(summary = "指令关联参数查询", description = "查询指令关联的参数信息")
    @PostMapping("/joinParam")
    @SatPermission(satellite = true, apiDesc = "指令关联参数查询")
    public CommonResponse<List<InstructionJoinParamVo>> joinParam(@RequestBody @Valid InstructionJoinParamDTO query) {
        return CommonResponse.success(telemetryPlanInstructionService.joinParam(query));
    }

    /**
     * 获取指令圈次列表。
     * <p>
     * 根据提供的查询条件，查询并返回指令圈次列表。系统会根据查询条件过滤相关的指令圈次数据，并返回符合条件的结果。
     * </p>
     *
     * @param query 查询条件，包括指令圈次相关的信息
     * @return 返回包含指令圈次列表的响应对象
     */
    @Operation(summary = "获取指令圈次列表", description = "查询指令关联的遥测圈次列表")
    @PostMapping("/telemetryList")
    @SatPermission(satellite = true, apiDesc = "获取指令圈次列表")
    public CommonResponse<List<TelemetryVO>> telemetryList(@RequestBody @Valid QueryTelemetryListDto query) {
        return CommonResponse.success(telemetryPlanInstructionService.telemetryList(query));
    }

    /**
     * 指令查询。
     * <p>
     * 根据提供的查询条件，查询并返回指令发送记录列表。系统会根据查询条件过滤相关指令记录，并返回符合条件的指令数据。
     * </p>
     *
     * @param query 查询条件，包括指令相关的信息
     * @return 返回包含指令记录列表的响应对象
     */

    @Operation(summary = "指令查询", description = "分页查询指令发送记录列表")
    @PostMapping("/sendList")
    @SatPermission(satellite = true, apiDesc = "指令查询")
    public CommonResponse<Page<InstructionRecordVo>> sendList(@RequestBody @Valid QueryInstructionRecordDTO query) {
        return CommonResponse.success(telemetryPlanInstructionService.sendList(query));
    }

    /**
     * 指令表格解析
     *
     * @param file
     * @return
     */
    @Operation(summary = "指令表格解析", description = "解析指令Excel表格并保存指令数据")
    @PostMapping("/instructionAnalysis")
    @SatPermission(satellite = true, apiDesc = "指令表格解析")
    public CommonResponse<?> instructionAnalysis(MultipartFile file) {
        try {
            BSatellite satellite = satelliteService.lambdaQuery().eq(BSatellite::getEnName, FileUtil.getPrefix(file.getOriginalFilename())).one();
            if (ObjectUtil.isNull(satellite)) {
                return CommonResponse.error("文件名");
            }
            ExcelReader excelReader = ExcelUtil.getReader(file.getInputStream());
            String groupName = excelReader.getSheetNames().getFirst();


            BInstructionGroup instructionGroup = instructionGroupService.lambdaQuery().eq(BInstructionGroup::getSatelliteId, satellite.getId())
                    .eq(BInstructionGroup::getName, groupName).one();
            if (ObjectUtil.isNull(satellite)) {
                return CommonResponse.error("Sheet名异常");
            }
            List<IndirectInstructionBo> excelDTOList = ExcelUtils.readerSheetData(excelReader, excelReader.getSheetNames().get(0), IndirectInstructionBo.class);
            excelDTOList.forEach(item -> {
                log.info("指令码=>>>>    {}", item);
            });
            List<BInstruction> excelList = excelDTOList.stream().map(item -> item.transEntity(satellite, instructionGroup)).collect(Collectors.toList());
            instructionService.saveBatch(excelList);
            return CommonResponse.success(excelList);
        } catch (Exception e) {
            return CommonResponse.error(e.getMessage());
        }
    }

    /**
     * 获取指令模板
     */
    @Operation(summary = "获取指令模板", description = "获取指令导入Excel模板地址")
    @PostMapping("/getExcelTemplate")
    @SatPermission(satellite = true, apiDesc = "获取指令模板")
    public CommonResponse<String> getExcelTemplate() {
        return CommonResponse.success(customDictService.getDemoURL("INS_ADD_DEMO"));
    }


    /**
     * 遥控指令同步
     */
    @Operation(summary = "遥控指令同步", description = "接收外部系统同步的遥控指令与指令组数据")
    @SatPermission(apiDesc = "遥控指令同步",type = ApiTypeEnum.PUBLIC_API)
    @PostMapping("/syncInstruction")
    public CommonResponse<?> syncInstruction(@RequestBody @Valid SyncSatelliteInsBo syncSatelliteBo) {
        String data = Sm4Util.decrypt(syncSatelliteBo.getAesKey());
        if (StrUtil.isBlank(data)) {
            return CommonResponse.error("数据错误");
        }
        log.info("收到遥控指令同步请求：{}", syncSatelliteBo.getSatelliteName());
        BSatellite satellite = satelliteService.lambdaQuery().select(BSatellite::getId).eq(BSatellite::getCnName, syncSatelliteBo.getSatelliteName()).one();
        if (ObjectUtil.isNull(satellite)) {
            return CommonResponse.error("卫星标识不存在");
        }

        Long satelliteId = satellite.getId();
        LocalDateTime now = LocalDateTime.now();

        instructionGroupService.lambdaUpdate() .eq(BInstructionGroup::getSatelliteId, satelliteId).remove();
        instructionService.lambdaUpdate() .eq(BInstruction::getSatelliteId, satelliteId).remove();

        // 查询现有分组和指令
        Map<String, BInstructionGroup> existGroupMap = instructionGroupService.lambdaQuery()
                .eq(BInstructionGroup::getSatelliteId, satelliteId)
                .list().stream().collect(Collectors.toMap(BInstructionGroup::getCode, e -> e));

        Map<String, BInstruction> existInsMap = instructionService.lambdaQuery()
                .eq(BInstruction::getSatelliteId, satelliteId)
                .list().stream().collect(Collectors.toMap(BInstruction::getCode, e -> e));

        List<BInstructionGroup> addGroupList = new ArrayList<>();
        List<BInstructionGroup> updateGroupList = new ArrayList<>();
        List<BInstruction> addInsList = new ArrayList<>();
        List<BInstruction> updateInsList = new ArrayList<>();

        if (CollectionUtil.isNotEmpty(syncSatelliteBo.getInsGroupList())) {
            for (SyncInsGroupBo groupBo : syncSatelliteBo.getInsGroupList()) {
                BInstructionGroup group = existGroupMap.get(groupBo.getCode());
                if (ObjectUtil.isNull(group)) {
                    group = new BInstructionGroup();
                    group.setId(IdUtil.getSnowflakeNextId());
                    group.setCode(groupBo.getCode());
                    group.setName(groupBo.getName());
                    group.setSatelliteId(satelliteId);
                    group.setCreateTime(now);
                    group.setCreateUserId(0L);
                    addGroupList.add(group);
                } else {
                    group.setName(groupBo.getName());
                    group.setUpdateTime(now);
                    group.setUpdateUserId(0L);
                    updateGroupList.add(group);
                }
                if (CollectionUtil.isNotEmpty(groupBo.getInsList())) {
                    for (SyncInsBo insBo : groupBo.getInsList()) {
                        BInstruction instruction = existInsMap.get(insBo.getCode());
                        if (ObjectUtil.isNull(instruction)) {
                            instruction = new BInstruction();
                            instruction.setId(IdUtil.getSnowflakeNextId());
                            instruction.setVersionId(instruction.getId());
                            instruction.setCode(insBo.getCode());
                            instruction.setName(insBo.getName());
                            instruction.setType(InstructionTypeEnum.INDIRECT_INSTRUCTION);
                            instruction.setContent(insBo.getContent());
                            instruction.setSatelliteId(satelliteId);
                            instruction.setGroupId(group.getId());
                            instruction.setStatus(ApplyStatus.APPLY_SUCCESS);
                            instruction.setOperateType(OperateType.ADD);
                            instruction.setIsDisable(false);
                            instruction.setUpdateTime(now);
                            instruction.setCommitUserId(0L);
                            addInsList.add(instruction);
                        } else {
                            instruction.setName(insBo.getName());
                            instruction.setContent(insBo.getContent());
                            instruction.setGroupId(group.getId());
                            instruction.setUpdateTime(now);
                            updateInsList.add(instruction);
                        }
                    }
                }
            }
        }

        // 执行分组保存
        if (CollectionUtil.isNotEmpty(addGroupList)) {
            instructionGroupService.saveBatch(addGroupList);
            log.info("{} 新增指令分组 {}", syncSatelliteBo.getSatelliteName(), addGroupList.size());
        }
        if (CollectionUtil.isNotEmpty(updateGroupList)) {
            instructionGroupService.updateBatchById(updateGroupList);
            log.info("{} 更新指令分组 {}", syncSatelliteBo.getSatelliteName(), updateGroupList.size());
        }
        // 执行指令保存
        if (CollectionUtil.isNotEmpty(addInsList)) {
            instructionService.saveBatch(addInsList);
            log.info("{} 新增指令 {}", syncSatelliteBo.getSatelliteName(), addInsList.size());
        }
        if (CollectionUtil.isNotEmpty(updateInsList)) {
            instructionService.updateBatchById(updateInsList);
            log.info("{} 更新指令 {}", syncSatelliteBo.getSatelliteName(), updateInsList.size());
        }
        log.info("======指令同步完成===");
        return CommonResponse.success();
    }

}