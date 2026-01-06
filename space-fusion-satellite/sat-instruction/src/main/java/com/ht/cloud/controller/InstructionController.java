package com.ht.cloud.controller;

import cn.hutool.core.collection.CollectionUtil;
import com.ht.cloud.model.bo.InstructionFactory;
import com.ht.cloud.model.dto.QuerySatelliteDTO;
import com.ht.cloud.model.dto.ins.SyncInstructionDTO;
import com.ht.cloud.model.dto.queue.ShowInstructionContentDTO;
import com.ht.cloud.model.entity.BInstruction;
import com.ht.cloud.model.entity.BInstructionGroup;
import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.model.enums.ApplyStatus;
import com.ht.cloud.model.enums.InstructionTypeEnum;
import com.ht.cloud.model.vo.InstructionListVo;
import com.ht.cloud.service.IBInstructionGroupService;
import com.ht.cloud.service.IBInstructionService;
import com.ht.cloud.service.IBSatelliteService;
import com.ht.cloud.service.IRTelemetryPlanInstructionService;
import com.ht.cloud.utils.ServiceUtil;
import com.sf.core.annotation.SatPermission;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.enums.ApiTypeEnum;
import com.sf.core.service.IRedisService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;


/**
 * 指令相关接口
 */
@Tag(name = "instructionController", description = "提供指令查询、生成、包装等功能")
@RestController
@Slf4j
@SatPermission(satellite = true,apiDesc = "指令相关接口")
@RequestMapping("/instruction")
public class InstructionController {

    @Autowired
    private IBSatelliteService satelliteService;

    @Autowired
    private IBInstructionService instructionService;

    @Autowired
    private IBInstructionGroupService instructionGroupService;


    /**
     * 显示指令包装内容
     * <p>
     * 该方法用于显示指定指令的包装内容。根据传入的指令 ID 列表，查询数据库中的指令记录，并处理每个指令的内容：
     * - 对于非直接指令，调用 `generateInstructionBlock` 方法生成指令内容的包装块。
     * - 对于直接指令，返回 "直接指令暂不支持查看" 的提示信息。
     * <p>
     * 处理完所有指令内容后，返回包含指令内容的列表。
     *
     * @param instructionContentDTO 包含指令 ID 列表的 DTO 对象。
     * @return 返回包含处理后的指令列表的响应对象。
     */
    @Operation(summary = "显示指令包装内容", description = "根据传入的指令ID列表，查询数据库中的指令记录，并生成指令内容的包装块")
    @SatPermission(satellite = true,apiDesc = "显示指令包装内容")
    @PostMapping(value = "/showInsContent")
    public CommonResponse<List<BInstruction>> showInsContent(@RequestBody @Valid ShowInstructionContentDTO instructionContentDTO) {
        List<BInstruction> instructionList = instructionService.lambdaQuery().select(BInstruction::getId, BInstruction::getSatelliteId, BInstruction::getContent, BInstruction::getType, BInstruction::getName).in(BInstruction::getId, instructionContentDTO.getInstructionIds()).list();
        instructionList.forEach(instruction -> {
            if (!InstructionTypeEnum.DIRECT_INSTRUCTION.equals(instruction.getType())) {
                String generateRet = generateInstructionBlock(instruction.getSatelliteId(), instruction.getContent(), instruction.getType());
                instruction.setContentBlock(generateRet);
            } else {
                instruction.setContentBlock("直接指令暂不支持查看");
            }
        });
        return CommonResponse.success(instructionList);
    }

    /**
     * 根据卫星ID查询可用的指令分组
     *
     * @return 返回key-指令类型 value-指令List的Map
     */
    @Operation(summary = "获取指令分组", description = "根据卫星ID查询可用的指令分组，返回按指令类型分组的指令列表")
    @SatPermission(satellite = true,apiDesc = "获取指令分组")
    @PostMapping(value = "/queryInstructionGroupBySatelliteId")
    public CommonResponse<Map<String, List<BInstruction>>> queryInstructionGroupBySatelliteId(QuerySatelliteDTO satelliteDTO) {
        List<BInstructionGroup> instructionGroupList = instructionGroupService.lambdaQuery().eq(BInstructionGroup::getSatelliteId, satelliteDTO.getSatelliteId()).orderByDesc(BInstructionGroup::getCode).list();
        CollectionUtil.sort(instructionGroupList, Comparator.comparing(BInstructionGroup::showCode));
        List<BInstruction> instructionList = instructionService.lambdaQuery()
                .select(BInstruction::getId,
                        BInstruction::getCode,
                        BInstruction::getFileCode,
                        BInstruction::getName,
                        BInstruction::getType,
                        BInstruction::getGroupId,
                        BInstruction::getContent)
                .eq(BInstruction::getSatelliteId, satelliteDTO.getSatelliteId())
                .eq(BInstruction::getStatus, ApplyStatus.APPLY_SUCCESS)
                .eq(BInstruction::getIsDisable, Boolean.FALSE)
                .orderByAsc(BInstruction::getCode).
                list();
        Map<Long, List<BInstruction>> insMap = instructionList.stream().collect(Collectors.groupingBy(BInstruction::getGroupId));
        /* 对Map进行排序 */
        Map<String, List<BInstruction>> sortedInsMap = new LinkedHashMap<>();
        instructionGroupList.forEach(group -> {
            sortedInsMap.put(group.showCode(), insMap.get(group.getId()));
        });
        return CommonResponse.success(sortedInsMap);
    }

    /**
     * 根据卫星ID包装指令内容
     *
     * @param satelliteId 卫星id
     * @param content     待包装的指令内容
     * @param insType     指令类型
     * @return 包装好的指令内容
     */
    @Operation(summary = "根据卫星ID包装指令内容", description = "根据传入的卫星ID、指令内容和指令类型，生成包装后的指令内容")
    @SatPermission(satellite = true,apiDesc = "根据卫星ID包装指令内容")
    @PostMapping(value = "/generateInstruction")
    public CommonResponse<String> generateInstruction(Long satelliteId, String content, Integer insType) {
        String insInfo = instructionService.generateInstruction(satelliteId, content, insType);
        if (StringUtils.isEmpty(insInfo)) {
            return CommonResponse.error("generateInstruction 参数错误");
        }
        return CommonResponse.success(insInfo);
    }

    /**
     * 生成指令块。
     * <p>
     * 该方法根据传入的卫星ID、指令内容和指令类型，生成相应的指令块：
     * - 对于“直接指令”，调用 `InstructionFactory` 生成直接指令帧。
     * - 对于“间接指令”，调用 `InstructionFactory` 生成间接指令块。
     * - 如果是其他类型的指令，方法将抛出参数错误的异常。
     *
     * @param satelliteId 卫星ID
     * @param content     指令内容
     * @param insTypeEnum 指令类型（例如直接指令、间接指令等）
     * @return 生成的指令块字符串
     * @throws InvalidParamException 如果传入的指令类型无效，抛出参数错误异常
     */
    public String generateInstructionBlock(Long satelliteId, String content, InstructionTypeEnum insTypeEnum) {
        // 创建指令工厂对象，根据卫星ID初始化
        InstructionFactory instructionFactory = new InstructionFactory(satelliteId);

        // 根据指令类型生成对应的指令块
        switch (insTypeEnum) {
            // 直接指令
            case DIRECT_INSTRUCTION -> {
                return instructionFactory.generateDirectInstructionFrame(content);  // 生成直接指令帧
            }
            // 间接指令
            case INDIRECT_INSTRUCTION -> {
                return instructionFactory.generateIndirectInstructionBlock(content);  // 生成间接指令块
            }
            // 程控数据块或程控指令块，暂不处理
            default -> {
            }
        }

        // 如果没有匹配到有效的指令类型，抛出参数错误异常
        throw new InvalidParamException("generateInstructionBlock 参数错误");
    }


    /**
     * 获取卫星间接指令
     */
    @Operation(summary = "获取卫星间接指令", description = "根据卫星ID获取该卫星的所有间接指令列表")
    @SatPermission(satellite = true,apiDesc = "获取卫星间接指令")
    @PostMapping(value = "/getIndirectInstruction")
    public CommonResponse<List<InstructionListVo>> getIndirectInstruction(@RequestBody QuerySatelliteDTO satelliteDTO) {
        return CommonResponse.success(instructionService.listIns(satelliteDTO));
    }

    /**
     * 将"遥控注入数据中的数据域"包装为“遥控注入数据”
     *
     * @param satelliteId 卫星id
     * @param channel     虚拟信道识别字(十六进制)
     * @param data        "遥控注入数据"中的数据域（十六进制）
     */
    @Operation(summary = "遥控注入数据生成", description = "将遥控注入数据中的数据域包装为遥控注入数据")
    @PostMapping(value = "/generateInstructionBlock")
    @SatPermission(satellite = true,apiDesc = "遥控注入数据生成",type = ApiTypeEnum.SYSTEM_API)
    public CommonResponse<?> generateInstructionBlock(Long satelliteId, String channel, String data) {
        InstructionFactory instructionFactory = new InstructionFactory(satelliteId);
        String instructionBlock = instructionFactory.getBaseInstruction().generateInstructionBlock(channel, data);
        return CommonResponse.success(instructionBlock);
    }

    /**
     * 获取卫星的指令块正则表达式。
     * <p>
     * 该方法根据传入的卫星ID，查询对应的卫星信息，生成一个基于该卫星指令码的正则表达式，并返回给前端。
     * 生成的正则表达式包含卫星指令码以及后续数据块的长度限制，支持多个不同长度的数据块。
     *
     * @param satelliteDTO 包含卫星ID等查询条件的DTO对象
     * @return 返回包含生成的正则表达式的 `CommonResponse<String>` 对象
     */
    @Operation(summary = "获取卫星的指令块正则表达式", description = "根据卫星ID生成基于该卫星指令码的正则表达式，用于验证指令块格式")
    @SatPermission(satellite = true,apiDesc = "获取卫星的指令块正则表达式")
    @PostMapping(value = "/blockRegexp")
    public CommonResponse<String> blockRegexp(@RequestBody @Valid QuerySatelliteDTO satelliteDTO) {
        // 根据卫星ID查询对应的卫星信息
        BSatellite satellite = satelliteService.getById(satelliteDTO.getSatelliteId());
        // 生成基于卫星指令码的正则表达式
        // 该正则表达式格式为：^0[卫星指令码]0124(指定长度的数据块)
        // 支持4种数据块长度：28、124、252、508
        String regexp = "^0" + satellite.getInstructionSatelliteCode() + "0124([0-9A-F]{28}|[0-9A-F]{124}|[0-9A-F]{252}|[0-9A-F]{508})$";

        // 返回包含正则表达式的成功响应
        return CommonResponse.success(regexp);

    }

    @Operation(summary = "指令同步", description = "同步指令信息，更新指令缓存映射")
    @SatPermission(apiDesc = "指令同步",type = ApiTypeEnum.SYSTEM_API)
    @PostMapping(value = "/syncInstruction")
    public CommonResponse<String> syncInstruction(@RequestBody @Valid SyncInstructionDTO syncInstructionDTO) {
        syncInstructionDTO.getInstructionList().forEach(item->{
            switch ( item.getOperateType()){
                case UPDATE,ADD,ENABLE -> ServiceUtil.instance.getInstructionMap().put(item.getId(),item.getCode());
                case DELETE,DISABLE -> ServiceUtil.instance.getInstructionMap().remove(item.getId());
            }
        });
        // 返回包含正则表达式的成功响应
        return CommonResponse.success();

    }
}