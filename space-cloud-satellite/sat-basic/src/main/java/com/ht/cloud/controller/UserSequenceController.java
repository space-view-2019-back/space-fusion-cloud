package com.ht.cloud.controller;

import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.core.collection.CollectionUtil;
import com.dtflys.forest.annotation.Post;
import com.ht.cloud.model.dto.QuerySatelliteDTO;
import com.ht.cloud.model.dto.seq.BatchSaveInstructionSeqDTO;
import com.ht.cloud.model.dto.seq.RemoveUserSeqDTO;
import com.ht.cloud.model.dto.seq.SaveUserSeqDTO;
import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.model.entity.BUserSequence;
import com.ht.cloud.model.entity.RUserSequenceInstruction;
import com.ht.cloud.service.IBSatelliteService;
import com.ht.cloud.service.IBUserSequenceService;
import com.ht.cloud.service.IRUserSequenceInstructionService;
import com.ht.cloud.utils.*;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.service.IRedisService;
import com.sf.core.utils.EntityValidateUtil;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.MD5Utils;
import com.sf.core.utils.StrUtil;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

/**
 * 指令序列接口
 */
@Slf4j
@RestController
@SatPermission(apiDesc = "指令序列接口")
@RequestMapping("/userSequence")
public class UserSequenceController {

    @Autowired
    private IBUserSequenceService userSequenceService;

    @Autowired
    private IRUserSequenceInstructionService userSequenceInstructionService;

    @Autowired
    private IRedisService redisService;

    @Autowired
    private IBSatelliteService satelliteService;

    /**
     * 保存或更新用户序列信息
     *
     * @param userSeqDTO 包含用户序列的相关数据传输对象
     * @return CommonResponse<?> 返回操作结果，成功返回通用响应
     */
    @PostMapping(value = "/saveOrUpdate")
    @SatPermission(apiDesc = "保存或更新用户序列信息")
    // 权限注解，描述操作为“添加/修改序列”
    public CommonResponse<?> saveOrUpdate(@RequestBody @Valid SaveUserSeqDTO userSeqDTO) {
        // 获取当前登录用户的ID
        Long loginId = SpaceFusionStpUtil.getLoginId();

        // 将传入的DTO对象转换为实体对象，并设置登录用户ID
        BUserSequence userSequence = userSeqDTO.transEty(loginId);

        /* 判断传入的序列是新增还是更新操作 */
        if (userSeqDTO.isAdd()) {
            // 如果是新增操作，则先删除已有的用户序列指令（如果有的话）
            userSequenceInstructionService.removeUserSequenceInstruction(userSequence.getId());
        }

        // 验证序列指令列表是否合法
        EntityValidateUtil.valid(userSeqDTO.getInsSeqDTOList());

        // 使用AtomicInteger进行排序编号，避免多线程问题
        AtomicInteger sort = new AtomicInteger();

        // 将每个指令数据转换为实体，并根据顺序号进行排序
        List<RUserSequenceInstruction> sequenceInstructionList = userSeqDTO.getInsSeqDTOList().stream()
                .map(item -> item.transEty(userSequence.getId(), sort.incrementAndGet()))
                .toList();

        // 批量保存用户序列指令数据
        this.userSequenceInstructionService.saveBatch(sequenceInstructionList);

        // 保存或更新用户序列数据
        this.userSequenceService.saveOrUpdate(userSequence);

        // 返回成功的通用响应
        return CommonResponse.success();
    }


    /**
     * 批量保存用户序列及其指令
     *
     * @param seqDTO 包含批量保存序列及指令数据的传输对象
     * @return CommonResponse<?> 返回操作结果，成功返回通用响应
     */
    @PostMapping(value = "/batchSave")
    @SatPermission(apiDesc = "批量保存用户序列及其指令")
    // 权限注解，描述操作为“批量添加序列”
    public CommonResponse<?> batchSave(@RequestBody BatchSaveInstructionSeqDTO seqDTO) {
        // 获取卫星信息，通过卫星ID从数据库中查询
        BSatellite satellite = satelliteService.getById(seqDTO.getSatelliteId());

        // 获取当前登录用户的ID
        Long loginId = SpaceFusionStpUtil.getLoginId();

        // 构建Redis的键值，避免重复操作
        String redisKey = String.format("%s_%s_%s", "importExcel", satellite.getCnName(), loginId);

        // 判断Redis中是否已经存在该键值，若存在则说明正在进行导入，避免重复操作
        if (redisService.hasKey(redisKey)) {
            return CommonResponse.error("正在导入,请勿重复操作");
        }

        // 加密校对：通过卫星ID、数据内容、用户ID和设备信息生成签名，防止参数被篡改
        String signKey = MD5Utils.toMD5(satellite.getId() + JacksonUtil.toJsonString(seqDTO.getDataList()) + loginId + StpUtil.getLoginDevice());

        // 校验签名是否一致，防止数据被篡改
        if (!StrUtil.equals(signKey, seqDTO.getSignKey())) {
            return CommonResponse.error("签名错误");
        }

        // 验证序列指令列表是否合法
        EntityValidateUtil.valid(seqDTO.getDataList());

        // 将导入标识存入Redis，表示正在进行导入操作
        redisService.set(redisKey, Boolean.TRUE.toString());

        // 获取当前时间
        LocalDateTime now = LocalDateTime.now();

        try {
            // 准备保存的用户序列和用户序列指令的集合
            List<BUserSequence> userSequences = new ArrayList<>();
            List<RUserSequenceInstruction> userSequenceInstructions = new ArrayList<>();

            // 遍历数据列表，转换为用户序列及其指令
            seqDTO.getDataList().forEach(groupDto -> {
                // 将每组数据转换为用户序列对象，并设置相关属性
                BUserSequence userSequence = groupDto.transSeq(loginId, now);
                userSequence.setSatelliteId(satellite.getId());
                userSequences.add(userSequence);

                // 使用AtomicInteger进行排序编号，避免并发问题
                AtomicInteger sort = new AtomicInteger(1);

                // 遍历每组数据中的指令列表，将其转换为用户序列指令对象
                groupDto.getSeqList().forEach(seqInfo -> {
                    RUserSequenceInstruction userSequenceInstruction = seqInfo.transSeqIns();
                    userSequenceInstruction.setSort(sort.getAndIncrement());  // 设置排序
                    userSequenceInstruction.setUserSequenceId(userSequence.getId());  // 关联用户序列ID
                    userSequenceInstructions.add(userSequenceInstruction);
                });
            });

            // 批量保存用户序列数据
            userSequenceService.saveBatch(userSequences);

            // 批量保存用户序列指令数据
            userSequenceInstructionService.saveBatch(userSequenceInstructions);

        } catch (Exception e) {
            // 发生异常时记录错误日志并返回导入失败
            log.error("导入失败", e);
            return CommonResponse.error("导入失败");
        } finally {
            // 无论成功与否，都从Redis中删除导入标识
            redisService.del(redisKey);
        }

        // 返回成功的通用响应
        return CommonResponse.success();
    }

    /**
     * 查询用户的指令序列
     *
     * @param satelliteDTO 查询条件，包括卫星ID等信息
     * @return CommonResponse<List < BUserSequence>> 返回用户指令序列列表
     */
    @PostMapping(value = "/list")
    @SatPermission(apiDesc = "查询用户的指令序列")
    // 权限注解，描述操作为“查询用户指令序列”
    public CommonResponse<List<BUserSequence>> list(@Valid @RequestBody QuerySatelliteDTO satelliteDTO) {
        // 获取当前登录用户的ID
        Long userId = SpaceFusionStpUtil.getLoginId();

        /* 获取当前用户对应卫星的指令序列 */
        List<BUserSequence> userSequences = this.userSequenceService
                .lambdaQuery()  // 使用Lambda表达式构建查询条件
                .eq(BUserSequence::getUserId, userId)  // 根据用户ID查询
                .eq(BUserSequence::getSatelliteId, satelliteDTO.getSatelliteId())  // 根据卫星ID查询
                .orderByAsc(BUserSequence::getSort, BUserSequence::getInsertTime)  // 按照排序字段和插入时间升序排列
                .list();  // 执行查询

        /* 如果查询到了用户的指令序列，则获取对应的指令序列 */
        if (CollectionUtil.isNotEmpty(userSequences)) {
            // 获取所有指令序列的ID，用于查询对应的序列指令
            List<Long> userSequenceIds = userSequences.stream()
                    .map(BUserSequence::getId)
                    .collect(Collectors.toList());

            // 查询所有对应的用户序列指令，并按用户序列ID进行分组
            Map<Long, List<RUserSequenceInstruction>> idSeqInsList = this.userSequenceInstructionService
                    .lambdaQuery()
                    .in(RUserSequenceInstruction::getUserSequenceId, userSequenceIds)  // 根据用户序列ID查询
                    .list()  // 执行查询
                    .stream()
                    .collect(Collectors.groupingBy(RUserSequenceInstruction::getUserSequenceId));  // 按用户序列ID分组

            // 遍历每个用户指令序列，设置对应的指令序列，并按顺序号排序
            userSequences.forEach(userSequence -> {
                Long userSequenceId = userSequence.getId();
                /* 根据sort排序用户序列指令 */
                userSequence.setUserSequenceInstructions(
                        idSeqInsList.get(userSequenceId)  // 获取对应的指令列表
                                .stream()
                                .sorted(Comparator.comparing(RUserSequenceInstruction::getSort))  // 按照指令的排序字段排序
                                .collect(Collectors.toList())  // 收集为列表
                );
            });
        }

        // 返回成功响应，包含用户的指令序列列表
        return CommonResponse.success(userSequences);
    }


    /**
     * 删除用户指令序列
     *
     * @param removeUserSeqDTO 包含删除指令序列所需数据的传输对象
     * @return CommonResponse<?> 返回操作结果，成功返回通用响应
     */
    @PostMapping(value = "/remove")
    @SatPermission(apiDesc = "删除用户指令序列")
    // 权限注解，描述操作为“删除指令序列”
    public CommonResponse<?> remove(@RequestBody @Valid RemoveUserSeqDTO removeUserSeqDTO) {

        /* 删除指定ID的用户序列指令 */
        userSequenceInstructionService.removeUserSequenceInstruction(removeUserSeqDTO.getId());

        /* 删除指定ID的用户序列 */
        this.userSequenceService.removeById(removeUserSeqDTO.getId());

        // 返回成功的通用响应
        return CommonResponse.success();
    }

}
