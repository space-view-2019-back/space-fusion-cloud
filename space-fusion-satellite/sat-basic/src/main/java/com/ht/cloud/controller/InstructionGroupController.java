package com.ht.cloud.controller;

import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.constant.SatSystemGlobalConstant;
import com.ht.cloud.model.dto.QuerySatelliteDTO;
import com.ht.cloud.model.dto.ins.SaveInsGroupDTO;
import com.ht.cloud.model.entity.BInstruction;
import com.ht.cloud.model.entity.BInstructionGroup;
import com.ht.cloud.model.entity.SInstructionUpdateLog;
import com.ht.cloud.model.enums.ApplyStatus;
import com.ht.cloud.model.enums.OperateType;
import com.ht.cloud.service.IBInstructionGroupService;
import com.ht.cloud.service.IBInstructionService;
import com.ht.cloud.service.ISInstructionUpdateLogService;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.apache.ibatis.annotations.Param;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 指令分组
 */
@Slf4j
@Tag(name = "instructionGroupController", description = "指令分组相关的接口，包括指令分组的创建、更新、删除、查询等功能")
@RestController
@SatPermission(satellite = true, apiDesc = "指令分组")
@RequestMapping("instructionGroup")
public class InstructionGroupController {

    @Autowired
    private IBInstructionGroupService instructionGroupService;

    @Autowired
    private IBInstructionService instructionService;

    @Autowired
    private ISInstructionUpdateLogService instructionUpdateLogService;

    /**
     * 保存或更新指令分组
     */
    @Operation(summary = "保存或更新指令分组", description = "新增或更新指令分组信息")
    @PostMapping("/saveOrUpdate")
    @SatPermission(satellite = true, apiDesc = "保存或更新指令分组")
    public CommonResponse<?> saveOrUpdate(@Valid @RequestBody SaveInsGroupDTO dataDto) {
        Long curUserId = StpUtil.getLoginIdAsLong();
        LocalDateTime now = LocalDateTime.now();
        boolean isAdd = ObjectUtil.isEmpty(dataDto.getId());
        CommonResponse<?> response = checkGroupCode(dataDto.getId(), dataDto.getSatelliteId(), dataDto.getCode());
        if (!response.isStatus()) {
            return response;
        }
        BInstructionGroup instructionGroup;
        if (isAdd) {
            instructionGroup = new BInstructionGroup();
            instructionGroup.setCreateUserId(curUserId);
            instructionGroup.setCreateTime(now);
            BInstructionGroup dbInstructionGroup = instructionGroupService.lambdaQuery().eq(BInstructionGroup::getSatelliteId, dataDto.getSatelliteId())
                    .eq(BInstructionGroup::getCode, dataDto.getCode())
                    .eq(BInstructionGroup::getName, dataDto.getName()).last(SatSystemGlobalConstant.LAST_ONE).one();
            if (ObjectUtil.isNotNull(dbInstructionGroup)) {
                return CommonResponse.error("分组已存在！！！" + dataDto.getCode() + dataDto.getName());
            }
        } else {
            instructionGroup = instructionGroupService.getById(dataDto.getId());
            if (ObjectUtil.isNull(instructionGroup)) {
                return CommonResponse.error("分组ID错误！！！");
            }
        }
        BeanUtil.copyProperties(dataDto, instructionGroup);
        instructionGroup.setUpdateUserId(curUserId);
        instructionGroup.setUpdateTime(now);
        instructionGroupService.saveOrUpdate(instructionGroup);
        return CommonResponse.success();
    }

    public CommonResponse<?> checkGroupCode(Long insId, Long satelliteId, String insCode) {
        if (instructionGroupService.lambdaQuery()
                .eq(BInstructionGroup::getCode, insCode)
                .eq(BInstructionGroup::getSatelliteId, satelliteId)
                .ne(ObjectUtil.isNotNull(insId), BInstructionGroup::getId, insId).count() > 0) {
            return CommonResponse.error("指令代号已存在 ： " + insCode);
        }
        return CommonResponse.success();
    }


    /**
     * 获取分组列表
     */
    @Operation(summary = "获取分组列表", description = "根据卫星获取指令分组列表")
    @PostMapping("/getList")
    @SatPermission(satellite = true, apiDesc = "获取分组列表")
    public CommonResponse<?> getList(@RequestBody @Valid QuerySatelliteDTO satelliteDTO) {
        List<BInstructionGroup> instructionGroupList = instructionGroupService.lambdaQuery()
                .select(BInstructionGroup::getCode, BInstructionGroup::getName, BInstructionGroup::getId, BInstructionGroup::getDescription)
                .eq(BInstructionGroup::getSatelliteId, satelliteDTO.getSatelliteId()).orderByAsc(BInstructionGroup::getCode).list();
        instructionGroupList.forEach(item -> {
            item.setGroupInfo(item.showCode());
        });
        return CommonResponse.success(instructionGroupList);
    }

    /**
     * 获取分组映射
     */
    @Operation(summary = "获取分组映射", description = "获取指令分组ID与代号名称的映射")
    @PostMapping("/getMapping")
    @SatPermission(satellite = true, apiDesc = "获取分组映射")
    public CommonResponse<Map<Long, String>> getMapping() {
        return CommonResponse.success(instructionGroupService.lambdaQuery().select(BInstructionGroup::getName, BInstructionGroup::getCode, BInstructionGroup::getId)
                .list().stream().collect(Collectors.toMap(BInstructionGroup::getId, BInstructionGroup::showCode)));
    }

    /**
     * 删除指令分组
     */
    @Operation(summary = "删除指令分组", description = "删除指令分组，存在未审批指令时禁止删除")
    @PostMapping("/remove")
    @SatPermission(satellite = true, apiDesc = "删除指令分组")
    public CommonResponse<?> remove(@Param("groupId") Long groupId) {
        BInstructionGroup instructionGroup = instructionGroupService.getById(groupId);
        if (ObjectUtil.isNull(instructionGroup)) {
            return CommonResponse.error("分组ID错误！！！");
        }
        List<BInstruction> instructionList = instructionService.lambdaQuery()
                .select(BInstruction::getId, BInstruction::getStatus)
                .eq(BInstruction::getGroupId, groupId).list();
        if (CollectionUtil.isEmpty(instructionList)) {
            instructionGroupService.removeById(groupId);
        } else {
            long handleCount = instructionList.stream().filter(item -> ApplyStatus.VERIFY.equals(item.getStatus()) || ApplyStatus.APPLY.equals(item.getStatus())).count();
            if (handleCount > 0) {
                return CommonResponse.error("存在未审批的指令，禁止删除");
            }
            /*  批量删除指令申请 */
            Long curUserId = StpUtil.getLoginIdAsLong();
            LocalDateTime now = LocalDateTime.now();
            List<SInstructionUpdateLog> updateLogList = new ArrayList<>();
            instructionList.forEach(bInstruction -> {
                SInstructionUpdateLog log = new SInstructionUpdateLog();
                log.setInsId(bInstruction.getId());
                log.setInsStatus(ApplyStatus.VERIFY);
                log.setOperateType(OperateType.DELETE);
                log.setCreateUserId(curUserId);
                log.setCreateTime(now);
                log.setDescription("批量指令删除申请");
                updateLogList.add(log);
            });
            instructionService.lambdaUpdate()
                    .set(BInstruction::getOperateType, OperateType.DELETE)
                    .set(BInstruction::getStatus, ApplyStatus.VERIFY)
                    .in(BInstruction::getId, instructionList.stream().map(item -> item.getId()).collect(Collectors.toList())).update();
            instructionUpdateLogService.saveBatch(updateLogList);
        }
        return CommonResponse.success();
    }

}