package com.ht.cloud.controller;

import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.toolkit.CollectionUtils;
import com.ht.cloud.constant.SatRedisGlobalConstant;
import com.ht.cloud.constant.SatRocketMQGlobalConstant;
import com.ht.cloud.model.bo.InstructionQueueMessage;
import com.ht.cloud.model.bo.WebSocketMessage;
import com.ht.cloud.model.dto.QueryInstructionQueueDto;
import com.ht.cloud.model.dto.queue.InsertQueueBlindInstructionDTO;
import com.ht.cloud.model.dto.queue.InsertQueueInstructionDTO;
import com.ht.cloud.model.dto.queue.OperationQueueDTO;
import com.ht.cloud.model.dto.queue.RemoveQueueInstructionDTO;
import com.ht.cloud.model.entity.*;
import com.ht.cloud.model.enums.*;
import com.ht.cloud.model.vo.InsertInsCustomBlockVo;
import com.ht.cloud.model.vo.InsertInstructionVo;
import com.ht.cloud.sender.InstructionSendCenter;
import com.ht.cloud.sender.InstructionUploadThread;
import com.ht.cloud.service.*;
import com.ht.cloud.utils.SatStpUtil;
import com.ht.cloud.utils.ServiceUtil;
import com.sf.core.annotation.SatPermission;
import com.sf.core.constant.SfCoreSystemGlobalConstant;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.bo.user.LoginUserInfo;
import com.sf.core.model.enums.ApiTypeEnum;
import com.sf.core.service.IRedisService;
import com.sf.core.utils.EntityValidateUtil;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ObjectUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 指令队列接口
 */
@Tag(name = "instructionQueueController", description = "提供指令队列的查询、暂停、继续、终止、插入、移除等操作功能")
@RestController
@Slf4j
@SatPermission(satellite = true,apiDesc = "指令队列接口")
@RequestMapping("/instructionQueue")
public class InstructionQueueController {
    @Autowired
    public ISTelemetryPlanLogService telemetryPlanLogService;

    @Autowired
    public IRedisService redisService;

    @Autowired
    private IBInstructionService instructionService;

    @Autowired
    private IBStationService stationService;
    @Autowired
    private IBTelemetryPlanService telemetryPlanService;
    @Autowired
    private IRTelemetryPlanInstructionService telemetryPlanInstructionService;

    /**
     * 获取指令发送队列
     * <p>
     * 该方法根据传入的遥测计划 ID 获取指令发送队列。具体操作为：
     * 1. 如果对应的指令上传线程存在，则推送当前队列信息。
     * 2. 如果线程不存在，则查询相关的队列日志记录，若有记录则推送日志中的队列信息，
     * 若没有日志记录，则通过调用其他服务生成并推送新的队列信息。
     * 3. 最终将推送的队列信息通过 WebSocket 推送至客户端。
     * @return 返回操作结果的响应对象，成功时返回默认的成功响应。
     */
    @Operation(summary = "获取指令发送队列", description = "根据遥测计划ID获取指令发送队列，并推送队列信息到WebSocket")
    @SatPermission(apiDesc = "获取指令发送队列",type = ApiTypeEnum.SYSTEM_API)
    @PostMapping(value = "/getSendList")
    public CommonResponse<String> getInsList(@RequestBody @Valid QueryInstructionQueueDto queueDto) {
        // 根据遥测计划ID从指令上传线程的映射表中获取对应的线程对象
        InstructionUploadThread thread = InstructionSendCenter.satIdSendThreadMap.get(queueDto.getTelemetryPlanId());
        // 如果找到了对应的上传线程，则推送当前队列消息
        if (ObjectUtil.isNotNull(thread)) {
            thread.pushCurrentQueueMessage(); // 推送当前队列消息到上传线程
            return CommonResponse.success(); // 返回成功响应
        } else {
            // 如果线程不存在，检查是否需要重启该线程
            // 查询遥测计划日志，检查该计划是否有相关的日志记录
            STelemetryPlanLog queueLog = telemetryPlanLogService.lambdaQuery()
                    .eq(STelemetryPlanLog::getTelemetryPlanId, queueDto.getTelemetryPlanId()) // 根据遥测计划ID查询
                    .eq(STelemetryPlanLog::getType, TelemetryLogType.QUEUE) // 根据遥测计划ID类型查询
                    .orderByDesc(STelemetryPlanLog::getInsertTime) // 根据遥测计划ID类型查询
                    .last(SfCoreSystemGlobalConstant.LAST_ONE)// 根据遥测计划ID类型查询
                    .one(); // 查询唯一一条记录
            // 定义一个变量用于存储推送的JSON数据
            String pushJson = null;
            // 如果找到了遥测计划日志，则使用日志中的信息作为推送数据
            if (ObjectUtil.isNotNull(queueLog)) {
                pushJson = queueLog.getLogInfo(); // 获取日志信息
            } else {
                // 如果没有找到日志记录，调用推送发送列表服务获取推送内容
                pushJson = telemetryPlanInstructionService.pushSendList(queueDto);
            }
            if(StrUtil.isNotBlank(pushJson)){
                // 创建一个WebSocket消息对象，用于推送指令队列信息
                WebSocketMessage webSocketMsg = WebSocketMessage.makeJson(WebSocketPushTypeEnum.INSTRUCTION, queueDto.getTelemetryPlanId().toString(), pushJson);
                // 异步发送WebSocket消息到RocketMQ
                ServiceUtil.instance.getRocketMQService().asyncSendOrderly(SatRocketMQGlobalConstant.TOPIC_WEBSOCKET_PUSH_MSG, webSocketMsg);
            }
        }
        // 返回成功响应
        return CommonResponse.success();
    }

    /**
     * 暂停指令队列的发送
     * <p>
     * 该方法用于暂停指定遥测计划 ID 的指令队列发送。它通过接收包含遥测计划 ID 的请求体，调用重载方法进行暂停操作。
     * 暂停操作会根据当前登录用户的身份信息执行相应的处理。
     *
     * @param operationQueueDTO 包含遥测计划 ID 和操作信息的 DTO 对象。
     * @return 返回操作结果的响应对象，成功时返回默认的成功响应。
     */
    @Operation(summary = "暂停指令队列", description = "暂停指定遥测计划的指令队列发送")
    @SatPermission(satellite = true,apiDesc = "暂停指令队列")
    @PostMapping(value = "/suspendInsSending")
    public CommonResponse<Object> suspendInsSending(@RequestBody @Valid OperationQueueDTO operationQueueDTO) {
        suspendInsSending(operationQueueDTO.getTelemetryPlanId(), SatStpUtil.getLoginInfo());
        return CommonResponse.success();
    }

    @PostMapping(value = "/test")
    public CommonResponse<Object> test(@RequestParam Long telemetryPlanId ) {
        ServiceUtil.instance.getTelemetryPlanInstructionService().updateSendFlag(telemetryPlanId);
        return CommonResponse.success();
    }


    /**
     * 继续指令队列的发送
     * <p>
     * 该方法用于继续指定遥测计划 ID 的指令队列发送。它接收包含遥测计划 ID 的请求体，并调用重载方法恢复发送操作。
     * 恢复操作会根据当前登录用户的身份信息进行处理。
     *
     * @param operationQueueDTO 包含遥测计划 ID 和操作信息的 DTO 对象。
     * @return 返回操作结果的响应对象，成功时返回默认的成功响应。
     */
    @Operation(summary = "继续指令队列", description = "继续指定遥测计划的指令队列发送")
    @SatPermission(satellite = true,apiDesc = "继续指令队列")
    @PostMapping(value = "/resumeInsSending")
    public CommonResponse<Object> resumeInsSending(@RequestBody @Valid OperationQueueDTO operationQueueDTO) {
        resumeInsSending(operationQueueDTO.getTelemetryPlanId(), SatStpUtil.getLoginInfo());
        return CommonResponse.success();
    }

    /**
     * 终止指令队列的发送
     * <p>
     * 该方法用于手动终止指定遥测计划 ID 的指令队列发送。它会检查指令发送线程是否存在，并且判断线程是否已经被中止。
     * 如果指令发送线程存在且没有被中止，则更新指令状态为 "手动中止"，并调用线程的 `stopQueue` 方法终止指令发送。
     * 若线程已被中止，则返回成功响应；否则，执行中止操作并返回成功响应。如果线程不存在，表示卫星已出境，返回错误信息。
     *
     * @param operationQueueDTO 包含遥测计划 ID 和操作信息的 DTO 对象。
     * @return 返回操作结果的响应对象，成功时返回默认的成功响应，若线程不存在则返回错误响应。
     */
    @Operation(summary = "终止指令队列", description = "手动终止指定遥测计划的指令队列发送")
    @SatPermission(satellite = true,apiDesc = "终止指令队列")
    @PostMapping(value = "/stopInsSending")
    public CommonResponse<Object> stopInsSending(@RequestBody @Valid OperationQueueDTO operationQueueDTO) {
        // 获取指定遥测计划ID对应的指令上传线程
        InstructionUploadThread thread = InstructionSendCenter.getUploadThread(operationQueueDTO.getTelemetryPlanId());

        /*
         * 检查指令发送线程是否存在，并且是否已经被中止。
         * 如果线程已经被标记为停止状态，则直接返回成功响应。
         */
        if (thread.isStop()) {
            return CommonResponse.success();
        }

        // 如果线程未停止，更新遥测计划指令的发送状态为"手动中止"
        telemetryPlanInstructionService.lambdaUpdate().set(RTelemetryPlanInstruction::getSendDesc, "--手动中止") // 设置指令发送描述为"手动中止"
                .set(RTelemetryPlanInstruction::getSendStatus, InstructionStatusEnum.STOP_SEND.getStatus()) // 设置发送状态为"停止发送"
                .set(RTelemetryPlanInstruction::getUpdateTime, LocalDateTime.now()) // 更新操作时间为当前时间
                .eq(RTelemetryPlanInstruction::getTelemetryPlanId, operationQueueDTO.getTelemetryPlanId()) // 条件：遥测计划ID匹配
                .notIn(RTelemetryPlanInstruction::getSendStatus, InstructionStatusEnum.HANDLE_SUCCESS.getStatus(), InstructionStatusEnum.REMOVE.getStatus()) // 过滤掉已经成功处理或被移除的状态
                .update(); // 执行更新操作

        // 调用上传线程的 stopQueue 方法，停止指令发送并记录操作日志，说明是用户手动中止的操作
        thread.stopQueue("用户【[" + SatStpUtil.getLoginInfo().getUsername() + "】手动中止发送指令！！");

        return CommonResponse.success();
    }


    /**
     * 跳过当前指令
     * <p>
     * 该方法用于跳过当前指令的判断。如果指令发送线程存在且处于正常状态，且未停止或暂停，则调用 `skipJudge` 方法跳过当前指令。
     * 如果线程已经停止，返回错误响应；如果线程不存在，表示卫星已出境，返回错误信息。
     *
     * @param operationQueueDTO 包含遥测计划 ID 和操作信息的 DTO 对象。
     * @return 返回操作结果的响应对象，成功时返回默认的成功响应，若线程停止或不存在则返回错误响应。
     */
    @Operation(summary = "跳过当前指令", description = "跳过当前指令的判断，直接继续执行下一个指令")
    @SatPermission(satellite = true,apiDesc = "跳过当前指令")
    @PostMapping(value = "/skipJudge")
    public CommonResponse<Object> skipJudge(@RequestBody @Valid OperationQueueDTO operationQueueDTO) {
        InstructionUploadThread thread = suspendInsSending(operationQueueDTO.getTelemetryPlanId(), SatStpUtil.getLoginInfo());
        /* 指令发送线程存在，且是正常状态 */
        thread.skipJudge();
        return CommonResponse.success();
    }

    /**
     * 移除指令队列中的指令
     * <p>
     * 该方法用于移除指令队列中的指定指令。首先检查传入的指令 ID 是否有效，且指令的状态为 "等待处理中"。
     * 如果指令有效，接着检查指令发送线程是否存在并且是否处于暂停状态。只有在暂停状态下，才允许移除指令。
     * 移除操作会更新指令的状态为 "已移除"，并且更新相应的指令描述，同时重置指令的序号。
     *
     * @param queueInstructionDTO 包含遥测计划 ID、指令 ID 等信息的 DTO 对象。
     * @return 返回操作结果的响应对象，成功时返回默认的成功响应，若验证失败则返回相应的错误信息。
     */
    @Operation(summary = "移除指令队列中的指令", description = "从指令队列中移除指定的指令，只有在暂停状态下才允许移除")
    @SatPermission(satellite = true,apiDesc = "移除指令队列中的指令")
    @PostMapping(value = "/removeIns")
    public CommonResponse<Object> removeIns(@RequestBody @Valid RemoveQueueInstructionDTO queueInstructionDTO) {
        RTelemetryPlanInstruction dbPlanIns = telemetryPlanInstructionService.lambdaQuery()
                .eq(RTelemetryPlanInstruction::getTelemetryPlanId, queueInstructionDTO.getTelemetryPlanId())
                .eq(RTelemetryPlanInstruction::getId, queueInstructionDTO.getDataId())
                .notIn(RTelemetryPlanInstruction::getSendStatus, List.of(InstructionStatusEnum.HANDLE_SUCCESS
                        , InstructionStatusEnum.REMOVE
                        , InstructionStatusEnum.STOP_SEND
                        , InstructionStatusEnum.SKIP_SEND
                ))
                .one();
        if (ObjectUtils.isEmpty(dbPlanIns)) {
            return CommonResponse.error("圈次指令ID错误");
        }
        /* 当前卫星有过境，可以做移除指令的操作 */
        InstructionUploadThread thread = suspendInsSending(queueInstructionDTO.getTelemetryPlanId(), SatStpUtil.getLoginInfo());
        // 移除
        telemetryPlanInstructionService.lambdaUpdate().set(RTelemetryPlanInstruction::getSendDesc, "手动移除-" + dbPlanIns.getSendDesc()).set(RTelemetryPlanInstruction::getSendStatus, InstructionStatusEnum.REMOVE.getStatus()).set(RTelemetryPlanInstruction::getUpdateTime, LocalDateTime.now()).eq(RTelemetryPlanInstruction::getId, queueInstructionDTO.getDataId()).update();
        // 序号重置
        telemetryPlanInstructionService.updateTelemetryPlanInstruction(dbPlanIns.getSort(), -1, queueInstructionDTO.getTelemetryPlanId());
        thread.removeInstruction(dbPlanIns);
        return CommonResponse.success();
    }


    /**
     * 插入指令至指令队列
     * <p>
     * 该方法用于将指定的指令插入到指令队列中。通过接收包含指令信息的 DTO 对象，调用重载方法执行插入操作，并根据当前登录用户的信息处理指令插入。
     *
     * @param queueInstructionDTO 包含指令信息（如指令内容、指令类型等）的 DTO 对象。
     * @return 返回操作结果的响应对象，成功时返回默认的成功响应。
     */
    @Operation(summary = "插入指令至指令队列", description = "将指定的指令插入到指令队列中，支持在队首或队尾插入")
    @SatPermission(satellite = true,apiDesc = "插入指令至指令队列")
    @PostMapping(value = "/insertIns")
    public CommonResponse<?> insertQueueInstruction(@RequestBody @Valid InsertQueueInstructionDTO queueInstructionDTO) {
        return insertQueueInstruction(queueInstructionDTO, SatStpUtil.getLoginInfo());
    }

    public CommonResponse<?> insertQueueInstruction(InsertQueueInstructionDTO queueInstructionDTO, LoginUserInfo loginUserInfo) {

        queueInstructionDTO.getInstructionVos().stream().filter(item -> ObjectUtil.isNotNull(item.getDataBlock())).forEach(EntityValidateUtil::valid);

        /* 当前卫星有过境，可以做插入指令的操作 */
        InstructionUploadThread uploadThread = suspendInsSending(queueInstructionDTO.getTelemetryPlanId(), loginUserInfo);

        List<Long> queryInstructionIds = queueInstructionDTO.getInstructionVos().stream().filter(item -> ObjectUtil.isNull(item.getDataBlock()))
                .map(InsertInstructionVo::getId).collect(Collectors.toList());
        Map<Long, BInstruction> instructionMap = new HashMap<>();
        if (CollectionUtils.isNotEmpty(queryInstructionIds)) {
            instructionMap.putAll(instructionService.lambdaQuery().in(BInstruction::getId, queryInstructionIds).list().stream().collect(Collectors.toMap(BInstruction::getId, Function.identity())));
            queryInstructionIds.forEach(item->{
                if (!instructionMap.containsKey(item)) {
                    throw new InvalidParamException("错误的指令ID: "+item);
                }
            });
        }

        if (ObjectUtil.isNotNull(queueInstructionDTO.getStationId())) {
            BStation station = stationService.lambdaQuery().eq(BStation::getId, queueInstructionDTO.getStationId()).isNotNull(BStation::getBitMark).one();
            if (ObjectUtil.isNull(station)) {
                return CommonResponse.validateFailed("stationId");
            }
            uploadThread.setProviderId(station.getProviderId());
            // 避免接收遥测,影响站点赋值
            // 目标地址
            String statcionKey = String.format(SatRedisGlobalConstant.STRING_SMC_INFORMATION_RECEIVE_STATION, queueInstructionDTO.getSatelliteId());
            log.info("指定地面站：{}", station.getBitMark());

            redisService.set(statcionKey.concat("lock"), station.getProviderId());
            redisService.set(statcionKey.concat("send"), station.getBitMark());
            telemetryPlanService.lambdaUpdate().set(BTelemetryPlan::getSendStationId, station.getId()).set(BTelemetryPlan::getUpdateTime, LocalDateTime.now()).eq(BTelemetryPlan::getId, queueInstructionDTO.getTelemetryPlanId()).update();
        }
        int dbSort = uploadThread.getNodeInstructionSort(queueInstructionDTO.getInsertType(),false);
        /* 生成指令队列 */
        List<RTelemetryPlanInstruction> addList = new ArrayList<>();
        AtomicInteger insAtomic = new AtomicInteger(dbSort);
        queueInstructionDTO.getInstructionVos().forEach(instructionVo -> {
            /* 实体生成 */
            String content, desc;
            InstructionTypeEnum insType;
            InsertInsCustomBlockVo dataBloc = instructionVo.getDataBlock();
            if (ObjectUtil.isNotNull(dataBloc)) {
                content = dataBloc.getContent();
                insType = dataBloc.getInsType();
                desc = dataBloc.getDescription();
            } else {
                BInstruction instruction = instructionMap.get(instructionVo.getId());
                content = instruction.getContent();
                insType = instruction.getType();
                desc = instruction.getName();
            }
            addList.add(instructionVo.makeEty(desc, insType, content, insAtomic.incrementAndGet(), queueInstructionDTO.getTelemetryPlanId(), loginUserInfo.getUserId(), queueInstructionDTO.getSatelliteId()));
        });
        List<InsertInstructionVo> insLists = queueInstructionDTO.getInstructionVos();

        /* 更新当前插入节点之后的指令排序 */
        telemetryPlanInstructionService.updateTelemetryPlanInstruction(dbSort, insLists.size(), queueInstructionDTO.getTelemetryPlanId());
        /* 批量插入 */
        telemetryPlanInstructionService.saveBatch(addList);
        /*按所选方式进行节点插入*/
        if (QueueInsertType.FIRST_NODE.equals( queueInstructionDTO.getInsertType())) {
            uploadThread.addInstructionToAutoFirst(addList);
        } else {
            uploadThread.addInstructionToLast(addList);
        }
        uploadThread.setQueueStatusDesc("【插入】指令完成");
        return CommonResponse.success();
    }


    /**
     * 插入盲发指令。
     * <p>
     * 该方法用于处理插入盲发指令的逻辑：
     * 1. 检查传入的 `stationId` 是否有效，若有效则查询对应的地面站信息。
     * 2. 根据传入的指令数据块或指令ID生成指令内容、类型和描述。
     * 3. 检查是否有正在过境的遥测计划。如果有，获取当前的上传线程并继续操作；如果没有，则创建新的遥测计划和上传线程。
     * 4. 在遥测计划中插入新的指令，并根据需要更新地面站信息及相关缓存。
     * 5. 最后，更新指令队列并返回成功的响应。
     *
     * @param instructionDTO 包含指令信息、遥测计划、卫星ID、地面站ID等的DTO对象
     * @return 返回包含更新后的遥测计划的 `CommonResponse` 对象
     */
    @Operation(summary = "插入盲发指令", description = "插入盲发指令到指令队列，如果不存在正在过境的遥测计划则创建新的")
    @SatPermission(satellite = true,apiDesc = "插入盲发指令")
    @PostMapping(value = "/insertBlindIns")
    public CommonResponse<BTelemetryPlan> insertBlindIns(@RequestBody @Valid InsertQueueBlindInstructionDTO instructionDTO) {
        BStation sendStation = null;

        // 如果传入了 stationId，查询对应的地面站信息
        if (ObjectUtil.isNotNull(instructionDTO.getStationId())) {
            sendStation = stationService.lambdaQuery().eq(BStation::getId, instructionDTO.getStationId()).isNotNull(BStation::getBitMark).one();
            if (ObjectUtil.isNull(sendStation)) {
                return CommonResponse.validateFailed("stationId");  // 如果地面站信息不存在，返回验证失败
            }
        }

        /* 实体生成 */
        String content, desc;
        InstructionTypeEnum insType;
        InsertInsCustomBlockVo dataBloc = instructionDTO.getDataBlock();

        // 如果指令数据块和指令ID都为空，返回验证失败
        if (ObjectUtil.isNull(dataBloc) && ObjectUtil.isNull(instructionDTO.getInstructionId())) {
            return CommonResponse.validateFailed("instructionId || dataBlock");
        }

        // 根据是否存在数据块，生成指令的内容、类型和描述
        if (ObjectUtil.isNotNull(dataBloc)) {
            EntityValidateUtil.valid(dataBloc);  // 校验数据块的合法性
            content = dataBloc.getContent();
            insType = dataBloc.getInsType();
            desc = dataBloc.getDescription();
        } else {
            // 如果是通过指令ID获取指令内容
            BInstruction instruction = instructionService.getById(instructionDTO.getInstructionId());
            if (ObjectUtil.isNull(instruction)) {
                return CommonResponse.validateFailed("instructionId");  // 如果指令不存在，返回验证失败
            }
            content = instruction.getContent();
            insType = instruction.getType();
            desc = instruction.getName();
        }

        // 检查是否有正在过境的遥测计划
        String telemetryKey = String.format(SatRedisGlobalConstant.STRING_SMC_INFORMATION_SATELLITE_TELEMETRY_PLAN, instructionDTO.getSatelliteId());
        Object receiveTelemetry = redisService.get(telemetryKey);
        InstructionUploadThread uploadThread;
        BTelemetryPlan telemetryPlan = null;

        // 如果有正在过境的遥测计划，获取对应的上传线程
        if (ObjectUtil.isNotNull(receiveTelemetry)) {
            uploadThread = InstructionSendCenter.satIdSendThreadMap.get(receiveTelemetry);
            telemetryPlan = telemetryPlanService.getById(Long.valueOf(receiveTelemetry.toString()));
        } else {
            // 如果没有正在过境的遥测计划，则创建新的遥测计划和上传线程
            telemetryPlan = telemetryPlanService.getBlindLastPlan(instructionDTO.getSatelliteId(), sendStation);
            sendStation = telemetryPlan.getSendStation();
            uploadThread = InstructionSendCenter.satIdSendThreadMap.get(telemetryPlan.getId());

            if(ObjectUtil.isNull(uploadThread)) {
                uploadThread = new InstructionUploadThread(new InstructionQueueMessage(telemetryPlan.getSendStation().getProviderId(), telemetryPlan.getId(), instructionDTO.getSatelliteId()));
                uploadThread.setBlindThread(true);
                // 先运行一个空指令队列
                VirtualThreadExecutorSingleton.getInstance().execute(uploadThread);
            }
        }

        // 获取队列中的最后一条指令并确定其排序
        int dbSort = uploadThread.getNodeInstructionSort(QueueInsertType.FIRST_NODE,true);
        // 生成新的遥测计划指令实体
        RTelemetryPlanInstruction telemetryPlanInstruction = instructionDTO.makeEty(desc, insType, content, dbSort + 1, telemetryPlan.getId(), SatStpUtil.getLoginId(), instructionDTO.getSatelliteId());

        /* 更新当前插入节点之后的指令排序 */
        telemetryPlanInstructionService.updateTelemetryPlanInstruction(dbSort, 1, telemetryPlan.getId());
        telemetryPlanInstructionService.save(telemetryPlanInstruction);

        // 如果地面站信息存在，更新相关的缓存和地面站信息
        if (ObjectUtil.isNotNull(sendStation)) {
            String stationKey = String.format(SatRedisGlobalConstant.STRING_SMC_INFORMATION_RECEIVE_STATION, instructionDTO.getSatelliteId());
            telemetryPlanService.lambdaUpdate().set(BTelemetryPlan::getSendStationId, sendStation.getId()).set(BTelemetryPlan::getUpdateTime, LocalDateTime.now()).eq(BTelemetryPlan::getId, telemetryPlan.getId()).update();

            // 更新缓存中的地面站信息
            redisService.set(stationKey.concat("lock"), sendStation.getProviderId());
            redisService.set(stationKey.concat("send"), sendStation.getBitMark());
            log.info("插入盲发指令： {},指定地面站：{}", telemetryPlan.getCode(), sendStation.getBitMark());
        }
        // 暂停队列并插入新指令
        uploadThread.pausedQueue("插入盲发指令");
        uploadThread.addInstructionToManualFirst(Collections.singletonList(telemetryPlanInstruction));
        uploadThread.normalQueue("盲发指令插入完成");
        return CommonResponse.success(telemetryPlan);
    }



    public void resumeInsSending(Long telemetryPlanId, LoginUserInfo loginUser) {
        InstructionUploadThread thread = InstructionSendCenter.getUploadThread(telemetryPlanId);
        /* 指令发送线程存在，且是正常状态 */
        if (thread.isPaused()) {
            thread.normalQueue("用户【" + loginUser.getUsername() + "】手动继续发送指令");
        }
    }

    public InstructionUploadThread suspendInsSending(@RequestParam Long telemetryPlanId, LoginUserInfo loginUser) {
        InstructionUploadThread thread = InstructionSendCenter.getUploadThread(telemetryPlanId);
        /* 指令发送线程存在，且是正常状态 */
        if (thread.isNormal()) {
            thread.pausedQueue("用户【" + loginUser.getUsername() + "】手动暂停");
        }
        return thread;
    }

}