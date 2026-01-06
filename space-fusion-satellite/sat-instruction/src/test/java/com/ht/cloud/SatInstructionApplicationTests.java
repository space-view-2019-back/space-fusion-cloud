package com.ht.cloud;

import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.model.bo.InstructionFactory;
import com.ht.cloud.model.bo.UploadInstruction;
import com.ht.cloud.model.entity.BInstructionRule;
import com.ht.cloud.model.entity.BParam;
import com.ht.cloud.service.IBInstructionRuleService;
import com.ht.cloud.service.IBParamService;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.utils.RegexUtil;
import com.sf.core.utils.StrUtil;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * @program: sat-manager-cloud
 * @description:
 * @author: JiachengLai
 * @create: 2021-04-23
 **/


@Slf4j
@ExtendWith(SpringExtension.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public class SatInstructionApplicationTests {


    @Autowired
    private IBInstructionRuleService instructionRuleService;


    @Autowired
    private IBParamService paramService;

    @Test
    public void test() {
        InstructionFactory instructionFactory = new InstructionFactory(13L);
        UploadInstruction instruction = new UploadInstruction();
        instruction.setContent("55 00 BB D1 00 00 02 00 00 00 00 00 00 00 00 00 00 00 00 00 00 04 00 00 00 03 00 00 00 00 00 00 00 00 00 00 20 00 00 00 00 10 00 00 00 00 00 00 00 00 00 00 20 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 07 C7 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00");
        instruction.setChannelCode("19");
        instruction.setContent(StrUtil.deleteWhitespace(instruction.getContent()));
        String dataBlock = instructionFactory.generateDataBlock(instruction);
    }


    @Test
    public void instructionRuleCopy() {
        Long srcSatelliteId = Long.valueOf("17");
        List<BParam> srcParamList = paramService.lambdaQuery().eq(BParam::getSatelliteId, srcSatelliteId).list();
        Map<Long, BParam> srcParamIdMap = srcParamList.stream().collect(Collectors.toMap(BParam::getId, e -> e));
        Map<String, BParam> srcParamCodeMap = srcParamList.stream().collect(Collectors.toMap(BParam::getParaCode, e -> e));

        List<Long> tarSatelliteIds = StrUtil.split("1719910407820042240,1719910407815847938,1719910407815847937,1719910407815847936,1719910148746375171,1719910148746375170,1719910148746375169,1719910148746375168,1719909060907421699,1719909060907421698,1719909060907421697,1719909060907421696", ",").stream().map(item -> Long.valueOf(item)).collect(Collectors.toList());
        instructionRuleService.lambdaUpdate().in(BInstructionRule::getSatelliteId, tarSatelliteIds).remove();

        tarSatelliteIds.forEach(satelliteId -> {
            log.info("开始复制数据    {}", satelliteId);
            List<BInstructionRule> srcInstructionRuleList = instructionRuleService.lambdaQuery().eq(BInstructionRule::getSatelliteId, srcSatelliteId).list();
            List<BParam> tarParamList = paramService.lambdaQuery().eq(BParam::getSatelliteId, satelliteId).list();
            Map<Long, BParam> tarParamIdMap = tarParamList.stream().collect(Collectors.toMap(BParam::getId, e -> e));
            Map<String, BParam> tarParamCodeMap = tarParamList.stream().collect(Collectors.toMap(BParam::getParaCode, e -> e));
            srcInstructionRuleList.forEach(bInstructionRule -> {
                try {
                    switch (bInstructionRule.getRuleType()) {
                        case 9 -> {
                            // 关联
                            RegexUtil.getSnowflakeIds(bInstructionRule.getRuleDesc()).forEach(paramInfo -> {
                                Long paramId = Long.valueOf(paramInfo);
                                BParam srcParam = srcParamIdMap.get(paramId);
                                BParam tarParam = tarParamCodeMap.get(srcParam.getParaCode());
                                if (ObjectUtil.isNull(tarParam)) {
                                   throw new InvalidParamException("代号不匹配" + srcParam.getParaCode());
                                }
                                bInstructionRule.setRuleDesc(bInstructionRule.getRuleDesc().replaceAll(paramInfo, tarParam.getId().toString()));
                            });
                        }
                        default -> {
                            BParam srcParam = srcParamIdMap.get(bInstructionRule.getParamId());
                            BParam tarParam = tarParamCodeMap.get(srcParam.getParaCode());
                            if (ObjectUtil.isNull(tarParam)) {
                               throw new InvalidParamException("代号不匹配" + srcParam.getParaCode());
                            }
                            bInstructionRule.setParamId(tarParam.getId());
                        }
                    }
                    bInstructionRule.setSatelliteId(satelliteId);
                    bInstructionRule.setId(IdUtil.getSnowflakeNextId());
                } catch (Exception e) {
                    log.error(" 复制异常 {}", satelliteId);
                    log.error(" 复制异常 {}", e);
                }
            });
            instructionRuleService.saveBatch(srcInstructionRuleList);
        });
    }


}