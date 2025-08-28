package com.ht.cloud.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.poi.excel.ExcelReader;
import cn.hutool.poi.excel.ExcelUtil;
import com.baomidou.mybatisplus.core.toolkit.CollectionUtils;
import com.ht.cloud.constant.RedisGlobalConstant;
import com.ht.cloud.constant.SatRocketMQGlobalConstant;
import com.ht.cloud.constant.SatSystemGlobalConstant;
import com.ht.cloud.model.bo.InstructionQueueMessage;
import com.ht.cloud.model.bo.WebSocketMessage;
import com.ht.cloud.model.bo.instruction.InstructionFactory;
import com.ht.cloud.model.bo.instruction.UploadInstruction;
import com.ht.cloud.model.dto.QueryInstructionQueueDto;
import com.ht.cloud.model.dto.QuerySatelliteDTO;
import com.ht.cloud.model.dto.queue.*;
import com.ht.cloud.model.entity.*;
import com.ht.cloud.model.enums.*;
import com.ht.cloud.model.vo.InsertInsCustomBlockVo;
import com.ht.cloud.model.vo.InsertInstructionVo;
import com.ht.cloud.model.vo.InstructionListVo;
import com.ht.cloud.sender.InstructionSendCenter;
import com.ht.cloud.sender.InstructionUploadThread;
import com.ht.cloud.service.*;
import com.ht.cloud.service.feign.SatBasicFeignService;
import com.ht.cloud.utils.SatStpUtil;
import com.ht.cloud.utils.ServiceUtil;
import com.ht.cloud.utils.StringUtil;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.bo.user.LoginUserInfo;
import com.sf.core.service.IRedisService;
import com.sf.core.utils.EntityValidateUtil;
import com.sf.core.utils.RegexUtil;
import com.sf.core.utils.StrUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import java.util.stream.Collectors;


/**
 * 指令相关接口
 */
@RestController
@Slf4j
@RequestMapping("/instruction")
public class InstructionController {
    @Autowired
    public ISTelemetryPlanLogService telemetryPlanLogService;

    @Autowired
    public IRedisService redisService;

    @Autowired
    private SatBasicFeignService satBasicFeignService;

    @Autowired
    private IBSatelliteService satelliteService;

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
     *
     * @param telemetryPlanId 包含遥测计划 ID 的查询参数。
     * @return 返回操作结果的响应对象，成功时返回默认的成功响应。
     */
    @PostMapping(value = "/getSendList")
    public CommonResponse<?> getInsList(@RequestParam Long telemetryPlanId) {
        // 创建一个查询指令队列的DTO对象，传入遥测计划ID
        QueryInstructionQueueDto queueDto = new QueryInstructionQueueDto(telemetryPlanId);
        // 根据遥测计划ID从指令上传线程的映射表中获取对应的线程对象
        InstructionUploadThread thread = InstructionSendCenter.satIdSendThreadMap.get(queueDto.getTelemetryPlanId());
        // 如果找到了对应的上传线程，则推送当前队列消息
        if (ObjectUtil.isNotNull(thread)) {
            thread.pushCurrentQueueMessage(); // 推送当前队列消息到上传线程
            return CommonResponse.success(); // 返回成功响应
        } else {
            // 如果线程不存在，检查是否需要重启该线程
            // 查询遥测计划日志，检查该计划是否有相关的日志记录
            STelemetryPlanLog queueLog = telemetryPlanLogService.lambdaQuery().eq(STelemetryPlanLog::getTelemetryPlanId, queueDto.getTelemetryPlanId()) // 根据遥测计划ID查询
                    .eq(STelemetryPlanLog::getType, queueDto.getTelemetryPlanId()) // 根据遥测计划ID类型查询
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

            // 创建一个WebSocket消息对象，用于推送指令队列信息
            WebSocketMessage webSocketMsg = new WebSocketMessage(WebSocketPushTypeEnum.INSTRUCTION, queueDto.getTelemetryPlanId().toString(), pushJson);

            // 异步发送WebSocket消息到RocketMQ
            ServiceUtil.instance.getRocketMQService().asyncSend(SatRocketMQGlobalConstant.TOPIC_WEBSOCKET_PUSH_MSG, webSocketMsg);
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

    @PostMapping(value = "/suspendInsSending")
    public CommonResponse<Object> suspendInsSending(@RequestBody @Valid OperationQueueDTO operationQueueDTO) {
        suspendInsSending(operationQueueDTO.getTelemetryPlanId(), SatStpUtil.getLoginInfo());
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

    @RequestMapping(value = "/resumeInsSending")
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
    @RequestMapping(value = "/stopInsSending")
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
    @RequestMapping(value = "/skipJudge")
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

    @RequestMapping(value = "/removeIns")
    public CommonResponse<Object> removeIns(@RequestBody @Valid RemoveQueueInstructionDTO queueInstructionDTO) {
        RTelemetryPlanInstruction dbPlanIns = telemetryPlanInstructionService.lambdaQuery().eq(RTelemetryPlanInstruction::getSendStatus, InstructionStatusEnum.HANDLE_WAITING.getStatus()).eq(RTelemetryPlanInstruction::getTelemetryPlanId, queueInstructionDTO.getTelemetryPlanId()).eq(RTelemetryPlanInstruction::getId, queueInstructionDTO.getDataId()).one();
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

    @RequestMapping(value = "/showInsContent")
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
     * 插入指令至指令队列
     * <p>
     * 该方法用于将指定的指令插入到指令队列中。通过接收包含指令信息的 DTO 对象，调用重载方法执行插入操作，并根据当前登录用户的信息处理指令插入。
     *
     * @param queueInstructionDTO 包含指令信息（如指令内容、指令类型等）的 DTO 对象。
     * @return 返回操作结果的响应对象，成功时返回默认的成功响应。
     */
    @RequestMapping(value = "/insertIns")
    public CommonResponse<?> insertQueueInstruction(@RequestBody @Valid InsertQueueInstructionDTO queueInstructionDTO) {
        return insertQueueInstruction(queueInstructionDTO, SatStpUtil.getLoginInfo());
    }

    public CommonResponse<?> insertQueueInstruction(InsertQueueInstructionDTO queueInstructionDTO, LoginUserInfo loginUserInfo) {

        queueInstructionDTO.getInstructionVos().stream().filter(item -> ObjectUtil.isNotNull(item.getDataBlock())).forEach(EntityValidateUtil::valid);

        /* 当前卫星有过境，可以做插入指令的操作 */
        InstructionUploadThread uploadThread = suspendInsSending(queueInstructionDTO.getTelemetryPlanId(), loginUserInfo);

        List<Long> queryInstructionIds = queueInstructionDTO.getInstructionVos().stream().filter(item -> ObjectUtil.isNull(item.getDataBlock())).map(InsertInstructionVo::getId).collect(Collectors.toList());
        Map<Long, BInstruction> instructionMap = new HashMap<>();
        if (CollectionUtils.isNotEmpty(queryInstructionIds)) {
            instructionMap.putAll(instructionService.lambdaQuery().in(BInstruction::getId, queryInstructionIds).list().stream().collect(Collectors.toMap(BInstruction::getId, Function.identity())));
            if (instructionMap.size() != queryInstructionIds.size()) {
                return CommonResponse.validateFailed("instructionVos");
            }
        }

        if (ObjectUtil.isNotNull(queueInstructionDTO.getStationId())) {
            BStation station = stationService.lambdaQuery().eq(BStation::getId, queueInstructionDTO.getStationId()).isNotNull(BStation::getBitMark).one();
            if (ObjectUtil.isNull(station)) {
                return CommonResponse.validateFailed("stationId");
            }
            uploadThread.setProviderId(station.getProviderId());
            // 避免接收遥测,影响站点赋值
            // 目标地址
            String statcionKey = String.format(RedisGlobalConstant.STRING_SMC_INFORMATION_RECEIVE_STATION, queueInstructionDTO.getSatelliteId());
            log.info("指定地面站：{}", station.getBitMark());

            redisService.set(statcionKey.concat("lock"), station.getProviderId());
            redisService.set(statcionKey.concat("send"), station.getBitMark());
            telemetryPlanService.lambdaUpdate().set(BTelemetryPlan::getSendStationId, station.getId()).set(BTelemetryPlan::getUpdateTime, LocalDateTime.now()).eq(BTelemetryPlan::getId, queueInstructionDTO.getTelemetryPlanId()).update();
        }

        RTelemetryPlanInstruction nodeInstruction = uploadThread.getNodeInstruction(queueInstructionDTO.getInsertType());
        int dbSort = uploadThread.getMessageHeader().getMessageList().size();
        if (ObjectUtil.isNotNull(nodeInstruction)) {
            dbSort = nodeInstruction.getSort();
        }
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
            addList.add(instructionVo.makeEty(desc, insType, content, insAtomic.incrementAndGet(), nodeInstruction.getTelemetryPlanId(), loginUserInfo.getUserId(), queueInstructionDTO.getSatelliteId()));
        });
        List<InsertInstructionVo> insLists = queueInstructionDTO.getInstructionVos();

        /* 更新当前插入节点之后的指令排序 */
        telemetryPlanInstructionService.updateTelemetryPlanInstruction(dbSort, insLists.size(), nodeInstruction.getTelemetryPlanId());
        /* 批量插入 */
        telemetryPlanInstructionService.saveBatch(addList);
        /*按所选方式进行节点插入*/
        if (queueInstructionDTO.getInsertType().equals(QueueInsertType.FIRST_NODE)) {
            uploadThread.addInstructionToFirst(addList);
        } else {
            uploadThread.addInstructionToLast(addList);
        }
        uploadThread.normalQueue("【插入】指令-完成");

        return CommonResponse.success();
    }

    /**
     * 根据卫星ID查询可用的指令分组
     *
     * @param satelliteId 卫星id
     * @return 返回key-指令类型 value-指令List的Map
     */
    @RequestMapping(value = "/queryInstructionGroupBySatelliteId")
    @SaCheckPermission(value = "instructionSend:display")
    public CommonResponse<Object> queryInstructionGroupBySatelliteId(Long satelliteId) {
//        SUser user = SatStpUtil.getLoginInfo();
//        Set<Long> satelliteIdSet = StrUtil.split(user.getSatellites(), ",").stream().map(item -> Long.valueOf(item)).collect(Collectors.toSet());
//        if(!satelliteIdSet.contains(satelliteId)){
//            return CommonResponse.error("未授权的卫星ID："+satelliteId);
//        }
//        List<BInstructionGroup> instructionGroupList = instructionGroupService.lambdaQuery().eq(BInstructionGroup::getSatelliteId, satelliteId).orderByDesc(BInstructionGroup::getCode).list();
//        CollectionUtil.sort(instructionGroupList, Comparator.comparing(BInstructionGroup::showCode));
//        List<BInstruction> instructionList = instructionService.lambdaQuery()
//                .select(BInstruction::getId,
//                        BInstruction::getCode,
//                        BInstruction::getFileCode,
//                        BInstruction::getName,
//                        BInstruction::getType,
//                        BInstruction::getGroupId,
//                        BInstruction::getContent)
//                .eq(BInstruction::getSatelliteId, satelliteId)
//                .eq(BInstruction::getStatus, ApplyStatus.APPLY_SUCCESS)
//                .eq(BInstruction::getIsDisable, Boolean.FALSE)
//                .orderByAsc(BInstruction::getCode).
//                list();
//        Map<Long, List<BInstruction>> insMap = instructionList.stream().collect(Collectors.groupingBy(BInstruction::getGroupId));
//
//        instructionList.forEach(item -> {
//            item.setGroupId(null);
//        });
//        /* 对Map进行排序 */
//        Map<String, List<BInstruction>> sortedInsMap = new LinkedHashMap<>();
//        instructionGroupList.forEach(group -> {
//            sortedInsMap.put(group.showCode(), insMap.get(group.getId()));
//        });
//        return CommonResponse.success(sortedInsMap);
        return CommonResponse.success();
    }

    /**
     * 根据卫星ID包装指令内容
     *
     * @param satelliteId 卫星id
     * @param content     待包装的指令内容
     * @param insType     指令类型
     * @return 包装好的指令内容
     */
    @RequestMapping(value = "/generateInstruction")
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
    @RequestMapping(value = "/insertBlindIns")
    @SaCheckPermission(value = "instructionSend:sendDirectly")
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
        String telemetryKey = String.format(RedisGlobalConstant.STRING_SMC_INFORMATION_SATELLITE_TELEMETRY_PLAN, instructionDTO.getSatelliteId());
        Object receiveTelemetry = redisService.get(telemetryKey);
        InstructionUploadThread uploadThread;
        BTelemetryPlan telemetryPlan = null;

        // 如果有正在过境的遥测计划，获取对应的上传线程
        if (ObjectUtil.isNotNull(receiveTelemetry)) {
            uploadThread = InstructionSendCenter.satIdSendThreadMap.get(receiveTelemetry.toString());
            telemetryPlan = telemetryPlanService.getById(Long.valueOf(receiveTelemetry.toString()));
        } else {
            // 如果没有正在过境的遥测计划，则创建新的遥测计划和上传线程
            telemetryPlan = telemetryPlanService.getBlindLastPlan(instructionDTO.getSatelliteId(), sendStation);
            sendStation = telemetryPlan.getSendStation();
            uploadThread = new InstructionUploadThread(new InstructionQueueMessage(telemetryPlan.getSendStation().getProviderId(), telemetryPlan.getId(), instructionDTO.getSatelliteId()));
            // 先运行一个空指令队列
            VirtualThreadExecutorSingleton.getInstance().execute(uploadThread);
        }

        // 获取队列中的最后一条指令并确定其排序
        RTelemetryPlanInstruction nodeInstruction = uploadThread.getNodeInstruction(QueueInsertType.LAST_NODE);
        int dbSort = uploadThread.getMessageHeader().getMessageList().size();
        if (ObjectUtil.isNotNull(nodeInstruction)) {
            dbSort = nodeInstruction.getSort();
        }

        // 生成新的遥测计划指令实体
        RTelemetryPlanInstruction telemetryPlanInstruction = instructionDTO.makeEty(desc, insType, content, dbSort + 1, telemetryPlan.getId(), SatStpUtil.getLoginId(), instructionDTO.getSatelliteId());

        /* 更新当前插入节点之后的指令排序 */
        telemetryPlanInstructionService.updateTelemetryPlanInstruction(dbSort, 1, telemetryPlan.getId());
        telemetryPlanInstructionService.save(telemetryPlanInstruction);

        // 如果地面站信息存在，更新相关的缓存和地面站信息
        if (ObjectUtil.isNotNull(sendStation)) {
            String stationKey = String.format(RedisGlobalConstant.STRING_SMC_INFORMATION_RECEIVE_STATION, instructionDTO.getSatelliteId());
            telemetryPlanService.lambdaUpdate().set(BTelemetryPlan::getSendStationId, sendStation.getId()).set(BTelemetryPlan::getUpdateTime, LocalDateTime.now()).eq(BTelemetryPlan::getId, telemetryPlan.getId()).update();

            // 更新缓存中的地面站信息
            redisService.set(stationKey.concat("lock"), sendStation.getProviderId());
            redisService.set(stationKey.concat("send"), sendStation.getBitMark());
            log.info("插入盲发指令： {},指定地面站：{}", telemetryPlan.getCode(), sendStation.getBitMark());
        }

        // 暂停队列并插入新指令
        uploadThread.pausedQueue("插入盲发指令");
        uploadThread.addInstructionToFirst(Collections.singletonList(telemetryPlanInstruction));

        // 恢复队列并完成插入
        uploadThread.normalQueue("盲发指令插入完成");
        return CommonResponse.success(telemetryPlan);
    }


    @RequestMapping(value = "/check")
    @SaCheckPermission(value = "内部使用")
    public CommonResponse<Object> check(Long satelliteId) {
        BSatellite satellite = satelliteService.getById(satelliteId);
        checkStart(satellite, InstructionStageTypeEnum.COMMON_BEFORE_JUDGE, InstructionTypeEnum.INDIRECT_INSTRUCTION);
        checkStart(satellite, InstructionStageTypeEnum.COMMON_BEFORE_JUDGE, InstructionTypeEnum.PROGRAM_CONTROL_INSTRUCTION_BLOCK);
        checkStart(satellite, InstructionStageTypeEnum.COMMON_BEFORE_JUDGE, InstructionTypeEnum.PROGRAM_CONTROL_DATA_BLOCK);
        checkStart(satellite, InstructionStageTypeEnum.COMMON_AFTER_JUDGE, InstructionTypeEnum.INDIRECT_INSTRUCTION);
        checkStart(satellite, InstructionStageTypeEnum.COMMON_AFTER_JUDGE, InstructionTypeEnum.PROGRAM_CONTROL_INSTRUCTION_BLOCK);
        checkStart(satellite, InstructionStageTypeEnum.COMMON_AFTER_JUDGE, InstructionTypeEnum.PROGRAM_CONTROL_DATA_BLOCK);
        return CommonResponse.success("");
    }

    public void checkStart(BSatellite satellite, InstructionStageTypeEnum typeEnum, InstructionTypeEnum instructionTypeEnum) {
        log.info("{}===={}+++++++++++++{}", satellite.getCnName(), typeEnum.getDescription(), instructionTypeEnum.getDesc());
        ServiceUtil.instance.getInstructionRuleService().getEntityByCache(typeEnum, satellite.getId(), null, instructionTypeEnum.getType()).forEach(rule -> {
            if (null != rule.getParamId()) {
                BParam test = ServiceUtil.instance.getParamService().lambdaQuery().eq(BParam::getId, rule.getParamId()).eq(BParam::getSatelliteId, satellite.getId()).last(SatSystemGlobalConstant.LAST_ONE).one();
                log.info("{} 单个==> {}", test.getParaCode(), rule.getRuleDesc());
                log.info("=================");
            } else {
                String ruleDescCalc = rule.getRuleDesc(), ruleDesc = rule.getRuleDesc();
                List<Long> paramIdList = new ArrayList<>();
                StringBuffer calcDesc = new StringBuffer();
                String[] paramIdArr = RegexUtil.getNumAndLetter(ruleDescCalc);
                // 表达式ID及运算符替换
                for (int parIndex = 0; parIndex < paramIdArr.length; parIndex++) {
                    String parId = paramIdArr[parIndex];
                    // 双数为ID
                    if (parIndex % 2 == 0) {
                        Long paramId = Long.valueOf(parId);
                        if (!paramIdList.contains(paramId)) {
                            paramIdList.add(paramId);
                        }
                        BParam param = ServiceUtil.instance.getParamService().lambdaQuery().eq(BParam::getId, paramId).eq(BParam::getSatelliteId, satellite.getId()).last(SatSystemGlobalConstant.LAST_ONE).one();
//                                log.info("{} 表达式==>> {}", paramId, JacksonUtil.toJsonString(param));
                        if (null != param) {
                            int idIndex = ruleDesc.indexOf(parId) + parId.length();
                            String apendIdStr = ruleDesc.substring(0, idIndex), parVal = paramIdArr[parIndex + 1];
                            // ID字符串
                            calcDesc.append(apendIdStr.replaceFirst(parId, param.getParaCode()));
                            // 截取ID之后的字符串
                            ruleDesc = ruleDesc.substring(idIndex);
                            int valIndex = ruleDesc.indexOf(parVal) + parVal.length();
                            // value 之前的字符串
                            String apendValStr = ruleDesc.substring(0, valIndex);
                            String valStr = apendValStr.substring(apendValStr.indexOf(parVal));
                            // 解析参数代号描述
                            String valDesc = StringUtil.parseProcDesc(param.getProcDesc(), valStr);
                            if (null != valDesc) {
                                calcDesc.append(apendValStr.replaceFirst(valStr, valDesc));
                            } else {
                                calcDesc.append(apendValStr);
                            }
                            // 剩余的字符串
                            ruleDesc = ruleDesc.substring(valIndex);
                        }
                    }
                    ruleDescCalc = ruleDescCalc.replace(parId, "0");
                }
                if (StringUtils.isNotEmpty(ruleDesc)) {
                    calcDesc.append(ruleDesc);
                }
                // Boolean result = ParamValidateUtil.validateBoolean(ruleDescCalc);
                // log.info("{} =====表达式计算==={}========={}", ruleDescCalc, calcDesc, result);
                log.info("表达式计算==={}", calcDesc);
            }
        });
    }

    /**
     * 获取卫星间接指令
     */
    @RequestMapping(value = "/getIndirectInstruction")
    public CommonResponse<List<InstructionListVo>> getIndirectInstruction(@RequestBody QuerySatelliteDTO satelliteDTO) {
        return CommonResponse.success(instructionService.listIns(satelliteDTO));
    }


    /**
     * 接收软件上注指令excel
     */
    @RequestMapping(value = "/handleUploadInstructionExcel")
    @SaCheckPermission(value = "instructionSend:manage")
    public CommonResponse<?> handleUploadInstructionExcel(@RequestParam MultipartFile file, @RequestParam Long satelliteId, @RequestParam String category) {
        String tempName = UUID.randomUUID() + ".xlsx";
        String tempPath = System.getProperty("java.io.tmpdir") + File.separator + tempName;
        File excel = new File(tempPath);
        try {
            file.transferTo(excel);
            log.info("已接收到上注指令excel({})，准备将其移动到{}", file.getOriginalFilename(), tempPath);
        } catch (IOException e) {
            log.error("上注指令excel移动失败！", e);
        }

        /* 解析Excel */
        ExcelReader excelReader = ExcelUtil.getReader(tempPath);
        List<UploadInstruction> rawUploadInstructions = excelReader.readAll(UploadInstruction.class);
        List<UploadInstruction> uploadInstructions = new ArrayList<>();

        BSatellite satellite = this.satelliteService.getById(satelliteId);
        String insSatCode = satellite.getInstructionSatelliteCode();
        String header = "0" + insSatCode;
        for (UploadInstruction ins : rawUploadInstructions) {
            String content = StrUtil.deleteWhitespace(ins.getContent()).toUpperCase();
            if (!ObjectUtils.allNotNull(ins.getCode(), ins.getName(), content, ins.getChannelCode())) {
                continue;
            }
            ins.setContent(content);
            if (content.startsWith(header)) {
                excelReader.close();
                excel.delete();
                return CommonResponse.error("上注指令excel中存在已封装好的指令:" + content);
            }
            uploadInstructions.add(ins);
        }
        int uploadInsListSize = uploadInstructions.size();
        if (uploadInsListSize == 0) {
            excelReader.close();
            excel.delete();
            return CommonResponse.error("上传的上注指令excel格式错误或内容为空！");
        }

        /* 入库b_instruction表 */
        List<BInstruction> instructions = new ArrayList<>();
        InstructionFactory instructionFactory = new InstructionFactory(satelliteId);
        uploadInstructions.forEach(uploadInstruction -> {
            String dataBlock = instructionFactory.generateDataBlock(uploadInstruction);
            instructions.add(BInstruction.builder().id(IdUtil.getSnowflake(0, 0).nextId()).code(uploadInstruction.getCode()).name(uploadInstruction.getName()).type(InstructionTypeEnum.PROGRAM_CONTROL_INSTRUCTION_BLOCK).content(dataBlock).isDisable(false).satelliteId(satelliteId).category(category).build());
        });
        this.instructionService.saveBatch(instructions);
        log.info("上注指令excel解析成功，正确数据条数：{}", uploadInsListSize);

        /* 入库r_telemetry_instruction表 */
        List<RTelemetryPlanInstruction> planInstructions = new ArrayList<>();
        LocalDateTime insertTime = LocalDateTime.now();
        Long userId = SatStpUtil.getLoginId();

        // 自动添加指令到头部
        RTelemetryPlanInstruction lastIns = this.telemetryPlanInstructionService.lambdaQuery().select(RTelemetryPlanInstruction::getSort).eq(RTelemetryPlanInstruction::getSatelliteId, satelliteId).eq(RTelemetryPlanInstruction::getInstructionSendType, InsSendTypeEnum.UPLOAD_SEND.getType()).eq(RTelemetryPlanInstruction::getSendStatus, InstructionStatusEnum.HANDLE_WAITING.getStatus()).orderByDesc(RTelemetryPlanInstruction::getSort).last("limit 1 offset 0").one();
        int lastSort = 0;
        if (ObjectUtil.isNotEmpty(lastIns)) {
            lastSort = lastIns.getSort() + 1;
        } else {
            lastSort = telemetryPlanInstructionService.lambdaQuery().eq(RTelemetryPlanInstruction::getInstructionSendType, InsSendTypeEnum.UPLOAD_SEND.getType()).eq(RTelemetryPlanInstruction::getSatelliteId, satelliteId).count().intValue();
        }
        AtomicInteger sortIndex = new AtomicInteger(lastSort);
        instructions.forEach(instruction -> {
            planInstructions.add(RTelemetryPlanInstruction.builder().instructionType(InstructionTypeEnum.PROGRAM_CONTROL_INSTRUCTION_BLOCK).content(instruction.getContent()).instructionId(instruction.getId()).sort(sortIndex.getAndIncrement()).description(instruction.getName()).sendStatus(InstructionStatusEnum.HANDLE_WAITING).insertTime(insertTime).sendType(InstructionUploadTypeEnum.SOFTWARE_UPLOAD).insertUserId(userId).instructionSendType(InsSendTypeEnum.UPLOAD_SEND).satelliteId(satelliteId).build());
        });
        this.telemetryPlanInstructionService.saveBatch(planInstructions);
        /* 处理完毕后删除文件 */
        excelReader.close();
        excel.delete();

        return CommonResponse.success();
    }

    /**
     * 将"遥控注入数据中的数据域"包装为“遥控注入数据”
     *
     * @param satelliteId 卫星id
     * @param channel     虚拟信道识别字(十六进制)
     * @param data        "遥控注入数据"中的数据域（十六进制）
     */
    @RequestMapping(value = "/generateInstructionBlock")
    @SaCheckPermission(value = "内部使用")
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
    @RequestMapping(value = "/blockRegexp")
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


    @RequestMapping(value = "/test")
    @SaCheckPermission(value = "内部使用")
    public CommonResponse<?> test(Long satelliteId, String content, Integer insType) {
        return CommonResponse.success(ServiceUtil.instance.getInstructionService().generateInstruction(satelliteId, content, insType));
    }

    public void resumeInsSending(Long telemetryPlanId, LoginUserInfo loginUser) {
        InstructionUploadThread thread = InstructionSendCenter.getUploadThread(telemetryPlanId);
        /* 指令发送线程存在，且是正常状态 */
        if (thread.isPaused()) {
            thread.pausedQueue("用户【" + loginUser.getUsername() + "】手动继续发送指令");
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