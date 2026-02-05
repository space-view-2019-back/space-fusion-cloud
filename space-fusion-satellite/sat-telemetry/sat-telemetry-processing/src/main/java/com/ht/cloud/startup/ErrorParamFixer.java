package com.ht.cloud.startup;

import com.ht.cloud.cache.CacheManager;
import com.ht.cloud.model.entity.BCurve;
import com.ht.cloud.model.entity.BCurvePoint;
import com.ht.cloud.model.entity.BParam;
import com.ht.cloud.model.entity.BTemperature;
import com.ht.cloud.model.enums.ProcIdTypeEnum;
import com.ht.cloud.service.IBCurvePointService;
import com.ht.cloud.service.IBCurveService;
import com.ht.cloud.service.IBParamService;
import com.ht.cloud.service.IBTemperatureService;
import com.sf.core.utils.RegexUtil;
import com.sf.core.utils.StrUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

/**
 * @program: sat-manager-cloud-dev
 * @description:
 * @author: JiachengLai
 * @create: 2024-12-15
 **/
@Slf4j
@Component
@Order(Integer.MIN_VALUE + 1)
@ConditionalOnProperty(name = "startup.ErrorParamFixer.enabled", havingValue = "true", matchIfMissing = true)
public class ErrorParamFixer implements CommandLineRunner {

    @Autowired
    private IBParamService paramService;

    @Autowired
    private IBCurveService curveService;

    @Autowired
    private IBCurvePointService curvePointService;

    @Autowired
    private IBTemperatureService temperatureService;

//    @Override
    public void run(String... args) throws Exception {
        log.info("开始进行遥测参数解析规则校正，注意将[曲线表]和[温度表]更新到最新...");
        // 当procDesc既不是曲线也不是描述，进行置空
        /*clearErrorProcDesc();

        // 针对曲线类型做参数修复（针对procDesc为正确曲线但procId不为浮点/双精度，这种需要人工修复）
        fixCurveType();

        // 针对温度类型做参数修复
        fixTemperatureType();

        // 针对描述类型做参数修复（针对procDesc错误的描述，这种需要人工修复）
        fixDescriptionType();

        // 再次检查错误的procDesc（除了曲线和描述都不应该有procDesc，这种需要人工修复）
        recheckErrorProcDesc();

        // 针对浮点类型做参数修复
        fixFloatType();

        // 针对双精度类型做参数修复
        fixDoubleType();

        // 校正参数掩码
        collectParamMask();*/
        log.info("遥测参数解析规则校正完成！");
    }

    private void clearErrorProcDesc() {
        log.info("========================[错误ProcDesc]清理开始========================");
        // procDesc不为曲线或描述格式procDesc的全部清除
        AtomicInteger counter = new AtomicInteger(0);
        this.paramService
                .lambdaQuery()
                .isNotNull(BParam::getProcDesc)
                .list()
                .stream()
                .filter(param -> {
                    // 曲线格式的保留
                    String procDesc = StrUtil.deleteWhitespace(param.getProcDesc());
                    if (RegexUtil.test(procDesc, CacheManager.CURVE_REGEX)) {
                        return false;
                    }

                    // 判断是否为描述格式，至少要有1个"-"并且以数字开头
                    if (procDesc.contains("-") && Character.isDigit(procDesc.charAt(0))) {
                        return false;
                    }

                    return true;
                })
                .toList()
                .parallelStream()
                .forEach(param -> {
                    this.paramService.lambdaUpdate()
                            .eq(BParam::getId, param.getId())
                            .set(BParam::getProcDesc, null)
                            .update();
                    log.info("[清除]清除完成[{}]个参数协议描述，paramID：[{}]，procDesc：[{}]", counter.incrementAndGet(), param.getId(), param.getProcDesc());
                });
        log.info("========================[错误ProcDesc]清理结束========================");
    }

    private void fixCurveType() {
        log.info("========================[曲线]类型参数修复开始========================");
        // 检测错误的曲线数据和曲线点数据并删除
        List<BCurve> allCurves = this.curveService.lambdaQuery().list();
        List<BCurvePoint> allPoints = this.curvePointService.lambdaQuery().list();
        Set<String> curveIds = allCurves.stream()
                .map(BCurve::getId)
                .collect(Collectors.toSet());
        Set<String> pointCurveIds = allPoints.stream()
                .map(BCurvePoint::getCurveId)
                .collect(Collectors.toSet());
        // 找出没有曲线点的曲线ID
        Set<String> curvesToDelete = curveIds.stream()
                .filter(id -> !pointCurveIds.contains(id))
                .collect(Collectors.toSet());
        // 找出没有对应曲线的曲线点ID
        Set<String> pointsToDelete = allPoints.stream()
                .filter(point -> !curveIds.contains(point.getCurveId()))
                .map(BCurvePoint::getId)
                .collect(Collectors.toSet());
        if (!curvesToDelete.isEmpty()) {
            this.curveService.lambdaUpdate()
                    .in(BCurve::getId, curvesToDelete)
                    .remove();
            log.info("[曲线表错误数据删除]已删除找不到曲线点的曲线表数据[{}]条", curvesToDelete.size());
        }
        if (!pointsToDelete.isEmpty()) {
            this.curvePointService.lambdaUpdate()
                    .in(BCurvePoint::getId, pointsToDelete)
                    .remove();
            log.info("[曲线点表错误数据删除]已删除找不到曲线的曲线点表数据[{}]条", pointsToDelete.size());
        }

        // 检测应该被修正为[曲线]的参数
        AtomicInteger counter = new AtomicInteger(0);
        List<BParam> shouldBeCurveParams = this.paramService
                .lambdaQuery()
                .notIn(BParam::getProcId, ProcIdTypeEnum.CURVE, ProcIdTypeEnum.COMPLEMENT_CURVE)
                .and(wrapper -> wrapper
                        .like(BParam::getProcDesc, "Q%")
                        .or()
                        .like(BParam::getProcDesc, "CV_%")
                )
                .list()
                .stream()
                .filter(param -> {
                    String procDesc = StrUtil.deleteWhitespace(param.getProcDesc());
                    return RegexUtil.test(procDesc, CacheManager.CURVE_REGEX);
                })
                .toList();
        log.info("[曲线类型修复Begin]检测应该被修正为[曲线/补码曲线]类型的参数[{}]个，paramID[{}]", shouldBeCurveParams.size(), shouldBeCurveParams.stream().map(BParam::getId).toList());

        // 原始类型为[无符号整型]的曲线参数转为[曲线]
        shouldBeCurveParams.stream()
                .filter(param -> param.getProcId().equals(ProcIdTypeEnum.UNSIGNED_INT))
                .toList()
                .parallelStream()
                .forEach(param -> {
                    this.paramService.lambdaUpdate()
                            .eq(BParam::getId, param.getId())
                            .set(BParam::getProcId, ProcIdTypeEnum.CURVE)
                            .update();
                    log.info("[曲线参数修复中...]修复完成[{}]个[无符号整型]参数为[曲线]，paramID：[{}]，procDesc：[{}]", counter.incrementAndGet(), param.getId(), param.getProcDesc());
                });

        // 原始类型为[补码]的曲线参数转为[补码曲线]
        counter.set(0);
        shouldBeCurveParams.stream()
                .filter(param -> param.getProcId().equals(ProcIdTypeEnum.COMPLEMENT))
                .toList()
                .parallelStream()
                .forEach(param -> {
                    this.paramService.lambdaUpdate()
                            .eq(BParam::getId, param.getId())
                            .set(BParam::getProcId, ProcIdTypeEnum.COMPLEMENT_CURVE)
                            .update();
                    log.info("[曲线参数修复中...]修复完成[{}]个[补码]参数为[补码曲线]，paramID：[{}]，procDesc：[{}]", counter.incrementAndGet(), param.getId(), param.getProcDesc());
                });

        // 修复完成，打印日志
        List<BParam> failFixParams = this.paramService
                .lambdaQuery()
                .notIn(BParam::getProcId, ProcIdTypeEnum.CURVE, ProcIdTypeEnum.COMPLEMENT_CURVE)
                .and(wrapper -> wrapper
                        .like(BParam::getProcDesc, "Q%")
                        .or()
                        .like(BParam::getProcDesc, "CV_%")
                )
                .list()
                .stream()
                .filter(param -> {
                    String procDesc = StrUtil.deleteWhitespace(param.getProcDesc());
                    return RegexUtil.test(procDesc, CacheManager.CURVE_REGEX);
                })
                .toList();
        log.info("[曲线类型修复End]检测应该被修正为[曲线/补码曲线]类型的参数修复完成，修复前[{}]个，修复成功[{}]，无法修复[{}]，无法修复paramID[{}]",
                shouldBeCurveParams.size(), shouldBeCurveParams.size() - failFixParams.size(), failFixParams.size(), failFixParams.stream().map(BParam::getId).toList());

        // 打印出无法修复的曲线描述参数
        for (int i = 0; i < failFixParams.size(); i++) {
            BParam param = failFixParams.get(i);
            log.info("[需人工修复]第[{}]个参数procDesc为曲线描述但porcId错误，paramId：[{}]，procId：[{}]，procDesc：[{}]", i, param.getId(), param.getProcId(), param.getProcDesc());
        }

        // 将procDesc为曲线描述但是在曲线表中无对应记录的参数修复为[无符号整型]
        counter.set(0);
        Map<Long, Set<String>> satelliteToCodeSetCache = this.curveService.list()
                .stream()
                .collect(Collectors.groupingBy(
                        BCurve::getSatelliteId, // 以卫星ID作为Map的Key
                        Collectors.mapping(BCurve::getCode, Collectors.toSet()) // 以Code集合作为Value
                ));
        this.paramService
                .lambdaQuery()
                .and(wrapper -> wrapper
                        .like(BParam::getProcDesc, "Q%")
                        .or()
                        .like(BParam::getProcDesc, "CV_%")
                )
                .list()
                .stream()
                .filter(param -> {
                    // 验证procDesc是否匹配正则
                    String procDesc = StrUtil.deleteWhitespace(param.getProcDesc());
                    boolean matchesCurveRegex = RegexUtil.test(procDesc, CacheManager.CURVE_REGEX);

                    // 从Map中获取与当前卫星ID对应的Code Set
                    Set<String> codeSet = satelliteToCodeSetCache.getOrDefault(param.getSatelliteId(), Collections.emptySet());

                    // 检查procDesc是否存在于Code Set中
                    boolean existsInCurveTable = codeSet.contains(procDesc);

                    // 结合正则匹配和曲线表存在条件
                    return matchesCurveRegex && !existsInCurveTable;
                })
                .forEach(param -> {
                    this.paramService.lambdaUpdate()
                            .eq(BParam::getId, param.getId())
                            .set(BParam::getProcId, ProcIdTypeEnum.UNSIGNED_INT)
                            .set(BParam::getProcDesc, null)
                            .update();
                    log.info("[描述不存在的曲线修复中...]修复完成[{}]个[{}]参数为[无符号整型]，paramID：[{}]，procDesc：[{}]",
                            counter.incrementAndGet(), param.getProcId(), param.getId(), param.getProcDesc());
                });

        // 将procId为[曲线]或[补码曲线]但缺少曲线描述的参数修复为[无符号整型]
        counter.set(0);
        this.paramService
                .lambdaQuery()
                .in(BParam::getProcId, ProcIdTypeEnum.CURVE, ProcIdTypeEnum.COMPLEMENT_CURVE)
                .isNull(BParam::getProcDesc)
                .list()
                .parallelStream()
                .forEach(param -> {
                    this.paramService.lambdaUpdate()
                            .eq(BParam::getId, param.getId())
                            .set(BParam::getProcId, ProcIdTypeEnum.UNSIGNED_INT)
                            .set(BParam::getProcDesc, null)
                            .update();
                    log.info("[描述为空的曲线修复中...]修复完成[{}]个[{}]参数为[无符号整型]，paramID：[{}]，procDesc：[{}]",
                            counter.incrementAndGet(), param.getProcId(), param.getId(), param.getProcDesc());
                });
        log.info("========================[曲线]类型参数修复结束========================");
    }

    private void fixTemperatureType() {
        log.info("========================[温度]类型参数修复开始========================");
        // 将procId为[温度]但是在温度表中无对应记录的参数修复为[无符号整型]
        AtomicInteger counter = new AtomicInteger(0);
        Map<Long, Set<String>> satelliteToCodeSetCache = this.temperatureService.list()
                .stream()
                .collect(Collectors.groupingBy(
                        BTemperature::getSatelliteId, // 以卫星ID作为Map的Key
                        Collectors.mapping(BTemperature::getParamCode, Collectors.toSet()) // 以ParamCode集合作为Value
                ));
        this.paramService
                .lambdaQuery()
                .eq(BParam::getProcId, ProcIdTypeEnum.TEMPERATURE)
                .list()
                .stream()
                .filter(param -> {
                    // 从Map中获取与当前卫星ID对应的Code Set
                    Set<String> codeSet = satelliteToCodeSetCache.getOrDefault(param.getSatelliteId(), Collections.emptySet());

                    // 检查procDesc是否存在于Code Set中
                    boolean existsInCurveTable = codeSet.contains(param.getParaCode());

                    // 结合正则匹配和温度表存在条件
                    return !existsInCurveTable;
                })
                .forEach(param -> {
                    this.paramService.lambdaUpdate()
                            .eq(BParam::getId, param.getId())
                            .set(BParam::getProcId, ProcIdTypeEnum.UNSIGNED_INT)
                            .set(BParam::getProcDesc, null)
                            .update();
                    log.info("[不存在的温度修复中...]修复完成[{}]个[{}]参数为[无符号整型]，paramID：[{}]，satelliteId：[{}]，paramCode：[{}]",
                            counter.incrementAndGet(), param.getProcId(), param.getId(), param.getSatelliteId(), param.getParaCode());
                });
        log.info("========================[温度]类型参数修复结束========================");
    }

    private void fixDescriptionType() {
        log.info("========================[描述]类型参数修复开始========================");
        // 将其中procDesc为描述格式的参数修正为[描述]
        AtomicInteger counter = new AtomicInteger(0);
        this.paramService
                .lambdaQuery()
                .ne(BParam::getProcId, ProcIdTypeEnum.DESCRIPTION) // 不为描述
                .isNotNull(BParam::getProcDesc) // 协议描述不为空
                .list()
                .parallelStream()
                .filter(param -> {
                    String procDesc = StrUtil.deleteWhitespace(param.getProcDesc());
                    return RegexUtil.test(procDesc, CacheManager.DESCRIPTION_REGEX);
                })
                .forEach(param -> {
                    this.paramService
                            .lambdaUpdate()
                            .eq(BParam::getId, param.getId())
                            .set(BParam::getProcId, ProcIdTypeEnum.DESCRIPTION)
                            .set(BParam::getProcDesc, StrUtil.deleteWhitespace(param.getProcDesc()))
                            .update();
                    log.info("[修复]修复完成[{}]个参数为[描述]，paramID：[{}]，procDesc：[{}]", counter.incrementAndGet(), param.getId(), param.getProcDesc());
                });

        // 将[描述]参数但是procDesc不符合描述正则的参数打印出，人工修复
        counter.set(0);
        AtomicInteger fixCounter = new AtomicInteger(0);
        this.paramService
                .lambdaQuery()
                .eq(BParam::getProcId, ProcIdTypeEnum.DESCRIPTION)
                .list()
                .stream()
                .filter(param -> {
                    String procDesc = StrUtil.deleteWhitespace(param.getProcDesc());
                    return !RegexUtil.test(procDesc, CacheManager.DESCRIPTION_REGEX);
                })
                .forEach(param -> {
                    String procDesc = StrUtil.deleteWhitespace(param.getProcDesc());
                    // 如果procDesc为空字符串，直接转为直读，并置空procDesc
                    if (StrUtil.isBlank(procDesc)) {
                        this.paramService
                                .lambdaUpdate()
                                .eq(BParam::getId, param.getId())
                                .set(BParam::getProcId, ProcIdTypeEnum.UNSIGNED_INT)
                                .set(BParam::getProcDesc, null)
                                .update();
                        log.info("[修复]修复完成[{}]个参数为[描述]但porcDesc为空，转为[无符号整型]，paramID：[{}]，procDesc：[{}]", fixCounter.incrementAndGet(), param.getId(), param.getProcDesc());
                        return;
                    }

                    log.info("[需人工修复]第[{}]个参数为[描述]且procDesc错误，paramID：[{}]，procDesc：[{}]", counter.incrementAndGet(), param.getId(), param.getProcDesc());
                });
        log.info("========================[描述]类型参数修复结束========================");
    }

    private void recheckErrorProcDesc() {
        log.info("========================[错误ProcDesc]检测开始========================");
        // 检查直读/补码/浮点/双精度/外挂处理这种不应该有procDesc的参数
        AtomicInteger counter = new AtomicInteger(0);
        this.paramService.lambdaQuery()
                .in(BParam::getProcId, ProcIdTypeEnum.UNSIGNED_INT, ProcIdTypeEnum.COMPLEMENT, ProcIdTypeEnum.FLOAT, ProcIdTypeEnum.DOUBLE, ProcIdTypeEnum.ASCII)
                .isNotNull(BParam::getProcDesc)
                .list()
                .forEach(param -> {
                    log.info("[需人工修复]检测到第[{}]个不应有procDesc的参数，paramID：[{}]，procId：[{}]，procDesc：[{}]",
                            counter.incrementAndGet(), param.getId(), param.getProcId(), param.getProcDesc());
                });
        log.info("========================[错误ProcDesc]检测结束========================");
    }

    private void fixFloatType() {
        log.info("========================[浮点]类型参数修复开始========================");
        // 将错误的[浮点数]修正为[双精度]
        AtomicInteger counter = new AtomicInteger(0);
        this.paramService
                .lambdaQuery()
                .eq(BParam::getProcId, ProcIdTypeEnum.FLOAT)
                .eq(BParam::getParaLen, 8)
                .list()
                .parallelStream()
                .forEach(param -> {
                    this.paramService
                            .lambdaUpdate()
                            .eq(BParam::getId, param.getId())
                            .set(BParam::getProcId, ProcIdTypeEnum.DOUBLE)
                            .update();
                    log.info("[修复]修复完成[{}]个[浮点数]参数为[双精度]，paramID：[{}]，paraLen:[{}]，procId：[{}]",
                            counter.incrementAndGet(), param.getId(), param.getParaLen(), param.getProcId());
                });


        // 将字节不为4的[浮点数]直接转为[无符号整型]
        counter.set(0);
        this.paramService
                .lambdaQuery()
                .eq(BParam::getProcId, ProcIdTypeEnum.FLOAT)
                .ne(BParam::getParaLen, 4)
                .list()
                .parallelStream()
                .forEach(param -> {
                    this.paramService
                            .lambdaUpdate()
                            .eq(BParam::getId, param.getId())
                            .set(BParam::getProcId, ProcIdTypeEnum.UNSIGNED_INT)
                            .update();
                    log.info("[修复]修复完成[{}]个[浮点数]参数为[无符号整型]，paramID：[{}]，paraLen:[{}]，procId：[{}]",
                            counter.incrementAndGet(), param.getId(), param.getParaLen(), param.getProcId());
                });
        log.info("========================[浮点]类型参数修复结束========================");
    }

    private void fixDoubleType() {
        log.info("========================[双精度]类型参数修复开始========================");
        // 将错误的[双精度]修正为[浮点数]
        AtomicInteger counter = new AtomicInteger(0);
        counter.set(0);
        this.paramService
                .lambdaQuery()
                .eq(BParam::getProcId, ProcIdTypeEnum.DOUBLE)
                .eq(BParam::getParaLen, 4)
                .list()
                .parallelStream()
                .forEach(param -> {
                    this.paramService
                            .lambdaUpdate()
                            .eq(BParam::getId, param.getId())
                            .set(BParam::getProcId, ProcIdTypeEnum.FLOAT)
                            .update();
                    log.info("[修复]修复完成[{}]个[双精度]参数为[浮点]，paramID：[{}]，paraLen:[{}]，procId：[{}]",
                            counter.incrementAndGet(), param.getId(), param.getParaLen(), param.getProcId());
                });

        // 将字节不为8的[双精度]打印出[无符号整型]
        counter.set(0);
        this.paramService
                .lambdaQuery()
                .eq(BParam::getProcId, ProcIdTypeEnum.DOUBLE)
                .ne(BParam::getParaLen, 8)
                .list()
                .parallelStream()
                .forEach(param -> {
                    this.paramService
                            .lambdaUpdate()
                            .eq(BParam::getId, param.getId())
                            .set(BParam::getProcId, ProcIdTypeEnum.UNSIGNED_INT)
                            .update();
                    log.info("[修复]修复完成[{}]个[双精度]参数为[无符号整型]，paramID：[{}]，paraLen:[{}]，procId：[{}]",
                            counter.incrementAndGet(), param.getId(), param.getParaLen(), param.getProcId());
                });
        log.info("========================[双精度]类型参数修复结束========================");
    }

    private void collectParamMask() {
        log.info("========================[错误ParaMask]修复开始========================");
        // 去除掩码中的0x
        AtomicInteger counter = new AtomicInteger(0);
        this.paramService
                .lambdaQuery()
                .like(BParam::getParaMask, "0x%")
                .list()
                .parallelStream()
                .forEach(param -> {
                    String fixedMask = StrUtil.deleteWhitespace(param.getParaMask().replace("0x", ""));
                    this.paramService
                            .lambdaUpdate()
                            .eq(BParam::getId, param.getId())
                            .set(BParam::getParaMask, fixedMask)
                            .update();
                    log.info("[修复]修复完成[{}]个参数掩码，paramId：[{}]，paramMask：[0x{}->{}]",
                            counter.incrementAndGet(), param.getId(), param.getParaMask(), fixedMask);
                });
        log.info("========================[错误ParaMask]修复结束========================");
    }

}
