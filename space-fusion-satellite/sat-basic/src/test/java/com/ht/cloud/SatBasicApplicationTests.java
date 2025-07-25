package com.ht.cloud;

import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.model.bo.watch.DingHandleConfigDTO;
import com.ht.cloud.model.bo.watch.WatchRuleHandleConfigDTO;
import com.ht.cloud.model.entity.*;
import com.ht.cloud.model.enums.ApplyStatus;
import com.ht.cloud.model.enums.OperateType;
import com.ht.cloud.model.enums.WatchDataType;
import com.ht.cloud.model.vo.rule.RuleCalcExpVo;
import com.ht.cloud.service.*;
import com.sf.core.utils.StrUtil;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * @program: sat-manager-cloud
 * @description:
 * @author: JiachengLai
 * @create: 2021-03-15
 **/

@Slf4j
@ExtendWith(SpringExtension.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public class SatBasicApplicationTests {

    @Autowired
    private IBSatelliteService satelliteService;

    @Autowired
    private IBWatchApplyCacheService watchApplyCacheService;

    @Autowired
    private IBWatchRuleService watchRuleService;

    @Autowired
    private IBParamService paramService;


    @Test
    public void fixParamExpRule() {

        watchRuleService.lambdaQuery().isNotNull(BWatchRule::getChineseFormula).list().forEach(item -> {
            try {
                RuleCalcExpVo calcExpVo = watchRuleService.analysisExp(item.getFormula(), item.getSatelliteId());
                String chineseFormula = watchRuleService.transToChineseExp(calcExpVo);
                watchRuleService.lambdaUpdate().eq(BWatchRule::getId, item.getId()).set(BWatchRule::getChineseFormula, chineseFormula).update();
//                log.info("{} 转换为： {}",item.getFormula(),chineseFormula);
            } catch (Exception e) {
                log.error(item.getFormula() + "转换错误");
            }

        });
    }

}
