package com.wfms.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.wfms.bo.CommonResponse;
import com.wfms.bo.ProcessNodeQueueTimeCalc;
import com.wfms.constant.UserRoleGlobalConstant;
import com.wfms.dto.process.ProcessCopyDataDTO;
import com.wfms.dto.process.ProcessInfoDataDTO;
import com.wfms.dto.process.ProcessStatusChangeDTO;
import com.wfms.dto.process.QueryProcessInfoDTO;
import com.wfms.dto.user.QueryProcessDTO;
import com.wfms.dto.user.ValidateProcessDTO;
import com.wfms.entity.BDate;
import com.wfms.entity.BProcess;
import com.wfms.entity.BProcessNode;
import com.wfms.enums.HolidayType;
import com.wfms.enums.ProcessNodeStatusEnum;
import com.wfms.service.IBProcessNodeService;
import com.wfms.service.IBProcessService;
import com.wfms.service.IDEnumerateService;
import com.wfms.util.CacheUtil;
import com.wfms.util.CommonUtil;
import com.wfms.util.JacksonUtil;
import com.wfms.util.QxStpUtil;
import com.wfms.vo.SelectVO;
import com.wfms.vo.process.ProcessTimeVo;
import com.wfms.vo.process.ProcessVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@RestController
@RequestMapping("/process")
@Api(tags = "流程处理相关接口")
public class ProcessController {

    @Autowired
    private IBProcessService processService;

    @Autowired
    private IDEnumerateService enumerateService;

    @Autowired
    private IBProcessNodeService processNodeService;

    /**
     * 获取流程列表
     */
    @PostMapping("/getListPage")
    @ApiOperation(value = "获取流程列表")
    @SaCheckPermission(orRole = {UserRoleGlobalConstant.SYS_MANAGE, UserRoleGlobalConstant.COMMON_USER})
    public CommonResponse<Page<ProcessVo>> getListPage(@RequestBody QueryProcessDTO query) {
        Page<ProcessVo> retPage = processService.getListPage(query);
        retPage.getRecords().forEach(item -> {
            item.initHoliday();
        });
        return CommonResponse.success(retPage);
    }


    @PostMapping("/validateProcess")
    @ApiOperation(value = "校验流程是否最新")
    @SaCheckPermission(orRole = {UserRoleGlobalConstant.SYS_MANAGE, UserRoleGlobalConstant.COMMON_USER})
    public CommonResponse<String> validateProcess(@RequestBody ValidateProcessDTO processDTO) {
        processService.validateProcessTime(processDTO);
        return CommonResponse.success();
    }


    @PostMapping("/getProcessById")
    @ApiOperation(value = "获取流程列表")
    @SaCheckPermission(orRole = {UserRoleGlobalConstant.SYS_MANAGE, UserRoleGlobalConstant.COMMON_USER})
    public CommonResponse<BProcess> getProcessById(@ApiParam(value = "流程ID", required = true) @RequestParam("processId") Long processId) {
        BProcess process = processService.getById(processId);
        if (ObjectUtil.isEmpty(process)) {
            return CommonResponse.error(processId + "ID错误");
        }
        return CommonResponse.success(process);
    }

    @PostMapping("/getProcessTime")
    @ApiOperation(value = "获取流程最后更新时间")
    @SaCheckPermission(orRole = {UserRoleGlobalConstant.SYS_MANAGE, UserRoleGlobalConstant.COMMON_USER})
    public CommonResponse<ProcessTimeVo> getProcessTime(@RequestParam Long processId) {
        BProcess process = processService.lambdaQuery().select(BProcess::getUpdateTime, BProcess::getEndTime).eq(BProcess::getId, processId).one();
        if (ObjectUtil.isNull(process)) {
            return CommonResponse.errorId();
        }
        return CommonResponse.success(new ProcessTimeVo(process));
    }

    @PostMapping("/getSelectList")
    @ApiOperation(value = "获取流程选项")
    @SaCheckPermission(orRole = {UserRoleGlobalConstant.SYS_MANAGE, UserRoleGlobalConstant.COMMON_USER})
    public CommonResponse<List<SelectVO>> getSelectList(@RequestParam Long styleId) {
        return CommonResponse.success(processService.lambdaQuery().select(BProcess::getId, BProcess::getName).eq(BProcess::getStyleId, styleId).orderByAsc(BProcess::getName).list()
                .stream().map(BProcess::transSelect).collect(Collectors.toList()));
    }

    @PostMapping("/saveOrUpdate")
    @ApiOperation(value = "添加/修改流程")
    @SaCheckPermission(orRole = {UserRoleGlobalConstant.SYS_MANAGE})
    public CommonResponse<BProcess> saveOrUpdate(@Valid @RequestBody ProcessInfoDataDTO dataDTO) {
        if (ObjectUtil.isNull(dataDTO.getDefApplyUserId())) {
            return CommonResponse.error("用户ID错误");
        }
        Long curUserId = QxStpUtil.getUserInfo().getId();
        String value = enumerateService.getValue("SYSTEM_LIST");
        List<SelectVO> selectVOS = JacksonUtil.jsonToList(value, SelectVO.class);
        Set<String> systemGroupSet = selectVOS.stream().map(SelectVO::getValue).collect(Collectors.toSet());
        if (!systemGroupSet.contains(dataDTO.getSystemGroup())) {
            /*selectVOS.add(new SelectVO(dataDTO.getSystemGroup()));
            enumerateService.lambdaUpdate().eq(DEnumerate::getLabel, "SYSTEM_LIST").set(DEnumerate::getValue, JacksonUtil.toJsonString(selectVOS)).update();*/
            return CommonResponse.error("分系统工作名称错误，请去字典表配置！");
        }
        if (!checkStartTime(dataDTO.getStartTime(), dataDTO.getHolidayCfg())
                || (ObjectUtil.isNotNull(dataDTO.getEndTime()) && !checkStartTime(dataDTO.getEndTime(), dataDTO.getHolidayCfg()))) {
            if (CollectionUtil.isEmpty(dataDTO.getHolidayCfg())) {
                return CommonResponse.error("时间配置错误,只包含工作日");
            }
            StringBuffer errerMsg = new StringBuffer("时间配置不合理： 当前日期只能包含");
            dataDTO.getHolidayCfg().forEach(item -> {
                errerMsg.append("【" + item.getDesc() + "】,");
            });
            return CommonResponse.error(errerMsg.toString());
        }

        LocalDateTime now = LocalDateTime.now().withNano(0);
        Integer timeHour = null;
        BProcess process = null;
        boolean onlyCalcEndTime = false;
        if (ObjectUtil.isNotNull(dataDTO.getId())) {
            process = processService.getById(dataDTO.getId());
            if (ObjectUtil.isEmpty(process)) {
                return CommonResponse.error(dataDTO.getId() + "ID错误");
            }
            if (!ProcessNodeStatusEnum.UN_START.equals(process.getStatus())
                    && (!dataDTO.getStartTime().equals(process.getStartTime())
                    || !dataDTO.getDefApplyUserId().equals(process.getDefApplyUserId()))) {
                return CommonResponse.error("流程已启动，禁止修改时间");
            }
            /* 时间不一致 */
            if (!dataDTO.getEndTime().equals(process.getEndTime())) {
                //这里有个重复更新主流程的问题，要注意
                timeHour = CommonUtil.calcBetweenHour(process.getEndTime(), dataDTO.getEndTime(), dataDTO.getHolidayCfg());
                onlyCalcEndTime = true;
            }

            process.setEndTime(null);
            /* 时间不一致 */
            if (!dataDTO.getStartTime().equals(process.getStartTime())) {
                //这里有个重复更新主流程的问题，要注意
                timeHour = CommonUtil.calcBetweenHour(process.getStartTime(), dataDTO.getStartTime(), dataDTO.getHolidayCfg());

            }
        } else {
            process = new BProcess();
            process.setCreateUserId(curUserId);
            process.setCreateTime(now);
            process.setEndTime(dataDTO.getStartTime());
            process.setWorkTotal(0);
        }
        BeanUtil.copyProperties(dataDTO, process);
        if (CollectionUtil.isNotEmpty(dataDTO.getHolidayCfg())) {
            process.setHolidayCfg(JacksonUtil.toJsonString(dataDTO.getHolidayCfg()));
        } else{
            process.setHolidayCfg(JacksonUtil.toJsonString(new ArrayList<>()));
        }
        process.setUpdateUserId(curUserId);
        process.setUpdateTime(now);
        processService.saveOrUpdate(process);
        if (ObjectUtil.isNotNull(timeHour)) {
            ProcessNodeQueueTimeCalc.makeQueueChange(timeHour, process.getId(), onlyCalcEndTime).startCalc();
        }
        return CommonResponse.success(process);
    }


    /**
     * 校验起始时间是否合理
     *
     * @param startTime
     * @param holidayTypeList
     * @return
     */
    private boolean checkStartTime(LocalDateTime startTime, List<HolidayType> holidayTypeList) {
        BDate bDate = CacheUtil.instance.getDateCacheMap().get(startTime.toLocalDate());
        if (CollectionUtil.isEmpty(holidayTypeList)) {
            return Arrays.asList(HolidayType.WORK, HolidayType.COM_DAY_OFF).contains(bDate.getDayCode());
        }
        return !holidayTypeList.contains(bDate.getDate());
    }

    @PostMapping("/remove")
    @ApiOperation(value = "删除流程")
    @SaCheckPermission(orRole = {UserRoleGlobalConstant.SYS_MANAGE})
    public CommonResponse<?> remove(@ApiParam(value = "流程ID", required = true) @RequestParam("processId") Long processId) {
        processService.removeProcessInfo(processId);
        return CommonResponse.success();
    }

    @PostMapping("/changeStatus")
    @ApiOperation(value = "改变流程状态")
    @SaCheckPermission(orRole = {UserRoleGlobalConstant.SYS_MANAGE})
    public CommonResponse<?> changeStatus(@RequestBody @Valid ProcessStatusChangeDTO statusChangeDTO) {
        Long processId = statusChangeDTO.getDataId();
        BProcess process = processService.getById(processId);
        if (ObjectUtil.isEmpty(process)) {
            return CommonResponse.error(processId + "ID错误");
        }
        if (ProcessNodeStatusEnum.START.equals(statusChangeDTO.getStatus())) {
            Long startCount = processNodeService.lambdaQuery().eq(BProcessNode::getProcessId, statusChangeDTO.getDataId()).ne(BProcessNode::getNodeStatus, ProcessNodeStatusEnum.UN_START).count();
            if (startCount == 0) {
                statusChangeDTO.setStatus(ProcessNodeStatusEnum.UN_START);
            }
        }
        processService.lambdaUpdate().set(BProcess::getStatus, statusChangeDTO.getStatus()).eq(BProcess::getId, statusChangeDTO.getDataId()).update();
        return CommonResponse.success();
    }



    @PostMapping("/copy")
    @ApiOperation(value = "复制流程")
    @SaCheckPermission(orRole = {UserRoleGlobalConstant.SYS_MANAGE})
    public CommonResponse<?> copy(@Valid @RequestBody ProcessCopyDataDTO dataDTO) {
        BProcess process = processService.getById(dataDTO.getSourceId());
        if (ObjectUtil.isEmpty(process)) {
            return CommonResponse.error(dataDTO.getSourceId() + "ID错误");
        }
        Long curUserId = QxStpUtil.getUserInfo().getId();
        LocalDateTime now = LocalDateTime.now();
        /*   状态清空   */


        BProcess addProcess = new BProcess();

        BeanUtil.copyProperties(dataDTO, addProcess);
        addProcess.setStyleId(dataDTO.getStyleId());

        addProcess.setUpdateUserId(curUserId);
        addProcess.setUpdateTime(now);
        addProcess.setCreateUserId(curUserId);
        addProcess.setCreateTime(now);
        addProcess.setEndTime(dataDTO.getEndTime());
        addProcess.setId(IdUtil.getSnowflake().nextId());
        addProcess.setHolidayCfg(process.getHolidayCfg());
        addProcess.setSystemGroup(process.getSystemGroup());
        addProcess.setWorkTotal(0);

        List<BProcessNode> processNodeList = processNodeService.lambdaQuery().eq(BProcessNode::getProcessId, dataDTO.getSourceId()).list();

        Map<Long, Long> idRefMap = new HashMap<>();

        processNodeList.forEach(addProcessNode -> {
            Long newId = IdUtil.getSnowflakeNextId();
            idRefMap.put(addProcessNode.getId(), newId);

            addProcessNode.setId(newId);
            addProcessNode.setNodeStatus(ProcessNodeStatusEnum.UN_START);

            addProcessNode.setScheduledStartTime(addProcess.getStartTime());
            addProcessNode.setScheduledEndTime(addProcess.getStartTime());
            addProcessNode.setScheduledLastStartTime(addProcess.getEndTime());
            addProcessNode.setScheduledLastEndTime(addProcess.getEndTime());
            addProcessNode.setWorkDuration(0);

            addProcessNode.setActualEndTime(null);
            addProcessNode.setActualStartTime(null);
            addProcessNode.setActualWorkDuration(0);

            addProcessNode.setUpdateUserId(curUserId);
            addProcessNode.setUpdateTime(now);
            addProcessNode.setCreateUserId(curUserId);
            addProcessNode.setCreateTime(now);

            addProcessNode.setJoinProcessId(null);
            addProcessNode.setJoinTimeInfo(null);

        });

        // 父节点赋值
        processNodeList.forEach(addProcessNode -> {
            addProcessNode.setProcessId(addProcess.getId());
            addProcessNode.setBranchId(idRefMap.get(addProcessNode.getBranchId()));
            addProcessNode.setPreNodeId(idRefMap.get(addProcessNode.getPreNodeId()));
            addProcessNode.setNextNodeId(idRefMap.get(addProcessNode.getNextNodeId()));
            // 如果有parentId则找回新的parentId
            addProcessNode.setParentId(idRefMap.get(addProcessNode.getParentId()));
        });

        processService.save(addProcess);
        processNodeService.saveBatch(processNodeList);
        return CommonResponse.success();
    }

    /**
     * 获取流程信息
     */
    @PostMapping("/getProcessInfo")
    @ApiOperation(value = "获取流程信息")
    @SaCheckPermission(orRole = {UserRoleGlobalConstant.SYS_MANAGE, UserRoleGlobalConstant.COMMON_USER})
    public CommonResponse<BProcess> getProcessInfo(@Valid @RequestBody QueryProcessInfoDTO query) {
        Long dataId = query.getDataId();
        BProcess process = processService.lambdaQuery().eq(BProcess::getId, dataId).one();
        if(Objects.isNull(process)){
            return CommonResponse.errorId();
        }
        return CommonResponse.success(process);
    }

}
