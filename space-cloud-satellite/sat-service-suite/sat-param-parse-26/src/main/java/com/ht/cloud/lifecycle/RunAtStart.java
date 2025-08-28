package com.ht.cloud.lifecycle;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.dynamic.datasource.DynamicRoutingDataSource;
import com.baomidou.dynamic.datasource.creator.DataSourceProperty;
import com.baomidou.dynamic.datasource.creator.DefaultDataSourceCreator;
import com.ht.cloud.config.properties.FrameProperties;
import com.ht.cloud.config.properties.SatellitePackageProperties;
import com.ht.cloud.config.properties.SatelliteProperties;
import com.ht.cloud.constant.GlobalConstant26;
import com.ht.cloud.model.bo.xml.*;
import com.ht.cloud.model.entity.MSBCurve;
import com.ht.cloud.model.entity.MSBCurvePoint;
import com.ht.cloud.model.entity.MSBParam;
import com.ht.cloud.model.entity.MSBPkg;
import com.ht.cloud.model.enums.ProcIdTypeEnum;
import com.ht.cloud.model.enums.YcFunctionTypeEnum;
import com.ht.cloud.model.enums.YcInputTypeEnum;
import com.ht.cloud.service.*;
import com.ht.cloud.utils.XmlUtils;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.math3.analysis.ParametricUnivariateFunction;
import org.apache.commons.math3.analysis.polynomials.PolynomialFunction;
import org.apache.commons.math3.fitting.SimpleCurveFitter;
import org.apache.commons.math3.fitting.WeightedObservedPoints;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

/**
 * @program: sat_manager
 * @description:
 * @author: JiachengLai
 * @create: 2020-07-03
 **/

@Slf4j
@Component
@Order(1)
public class RunAtStart implements ApplicationRunner {

    @Autowired
    private IRedisService redisService;

    @Autowired
    private DynamicRoutingDataSource dynamicRoutingDataSource;

    @Autowired
    private DefaultDataSourceCreator dataSourceCreator;

    @Autowired
    private SatelliteProperties satelliteProperties;

    @Autowired
    private IMSBPkgService pkgService;

    @Autowired
    private IMSBParamService paramService;

    @Autowired
    private IMSBCurvePointService curvePointService;

    @Autowired
    private IMSBCurveService curveService;

    @Override
    public void run(ApplicationArguments args) {
        LocalDate now = LocalDate.now();
        Revision revision = new Revision("1.0", LocalDateTimeUtil.formatNormal(now));
        List<Operator> operatorList = new ArrayList<>();
        operatorList.add(new Operator("+", "求和"));
        operatorList.add(new Operator("-", "求差"));
        operatorList.add(new Operator("*", "求积"));
        operatorList.add(new Operator("/", "求商"));
        operatorList.add(new Operator("%", "求余"));
        String dataBasesLock = "sqlserver";
        satelliteProperties.getSatelliteInfos().forEach((satKey, satInfo) -> {
            log.info("开始生成XML基础信息 {} ", satInfo.getSatName());
            DataSourceProperty dataSourceProperty = new DataSourceProperty();
            dataSourceProperty.setUsername(satInfo.getUsername());
            dataSourceProperty.setPassword(satInfo.getPassword());
            dataSourceProperty.setDriverClassName(satInfo.getDriverClassName());
            dataSourceProperty.setUrl(satInfo.getUrl());
            Satellite satellite = new Satellite(satInfo.getSatName(), satKey, satInfo.getSatHeader(), revision, operatorList);

            /*设置包解析规则*/
            List<HeaderItem> tmPktHeader = new ArrayList<>();
            SatellitePackageProperties packageProperties = satInfo.getPackageInfo();
            AtomicInteger bitCount = new AtomicInteger(0);
            tmPktHeader.add(getHeaderItem(bitCount, packageProperties.getVersion()));
            tmPktHeader.add(getHeaderItem(bitCount, packageProperties.getType()));
            tmPktHeader.add(getHeaderItem(bitCount, packageProperties.getSubHeader()));
            tmPktHeader.add(getHeaderItem(bitCount, packageProperties.getAppMark()));
            tmPktHeader.add(getHeaderItem(bitCount, packageProperties.getGroupMark()));
            tmPktHeader.add(getHeaderItem(bitCount, packageProperties.getPackageCount()));
            tmPktHeader.add(getHeaderItem(bitCount, packageProperties.getPackageLength()));
            satellite.setTmPktHeader(tmPktHeader);

            List<SubSystem> subSystems = new ArrayList<>();
            SubSystem subSystem = new SubSystem(satInfo.getSatName(), new ArrayList<>());
            subSystems.add(subSystem);

            DataSource dataSource = dataSourceCreator.createDataSource(dataSourceProperty);
            dynamicRoutingDataSource.addDataSource(dataBasesLock, dataSource);

            TmFrame tmFrame = new TmFrame(satInfo.getByteLen(), satInfo.getBitRate());

            FrameProperties sync = satInfo.getFrameCfg().getSync();
            FrameProperties mark = satInfo.getFrameCfg().getMark();
            FrameProperties regular = satInfo.getFrameCfg().getRegular();
            FrameProperties count = satInfo.getFrameCfg().getCount();
            FrameProperties header = satInfo.getFrameCfg().getHeader();
            FrameProperties data = satInfo.getFrameCfg().getData();
            FrameProperties calc = satInfo.getFrameCfg().getCalc();
            FrameProperties sign = satInfo.getFrameCfg().getSign();

            tmFrame.getFrameItemList().add(new FrameItem(sync.getName(), String.valueOf(Integer.valueOf(sync.getByteLen()) * 8), sync.getRole(), sync.getStartByte()));
            appendFrameItem(tmFrame, mark, regular, count, header, data, calc, sign);
            satellite.setTmFrames(new TmFrames(tmFrame));

            Map<String, List<MSBCurvePoint>> curvePointGroupMap = curvePointService.list().stream().collect(Collectors.groupingBy(MSBCurvePoint::getGuPid));
            Map<String, MSBCurve> curveMap = curveService.list().stream().collect(Collectors.toMap(MSBCurve::getCode, e -> e));

            List<MSBPkg> allPkgList = pkgService.list();
            List<MSBPkg> gdPkgList = allPkgList.stream().filter(item -> item.getPkgFlag().equals(satInfo.getRegulaMark())).collect(Collectors.toList());
            List<MSBPkg> otherPkgList = allPkgList.stream().filter(item -> !item.getPkgFlag().equals(satInfo.getRegulaMark())).collect(Collectors.toList());
            FrameZone frameZone = new FrameZone(regular.getName(), regular.getStartByte(), regular.getEndByte());
            satellite.setFrameZones(new FrameZones(frameZone));
            gdPkgList.forEach(msbPkg -> {
                frameZone.getTmParas().addAll(transTmPara(msbPkg, curvePointGroupMap, curveMap));
            });

            otherPkgList.forEach(msbPkg -> {
                TmPkt tmPkt = new TmPkt();
                tmPkt.setName(msbPkg.getPkgCode() + msbPkg.getPkgDesc());
                tmPkt.setPkgLength(msbPkg.getPkgLen());
                tmPkt.setDateTime("实时");
                tmPkt.setPkgMark(msbPkg.getPkgFlag());
                tmPkt.getTmParas().addAll(transTmPara(msbPkg, curvePointGroupMap, curveMap));
                subSystem.getTmPkts().add(tmPkt);
            });

            satellite.setSubSystems(subSystems);
            try {
                XmlUtils.transformXml(satellite, satelliteProperties.getOutPath());
            } catch (Exception e) {
                log.error("XML生成失败》》》", e);
            }
        });
    }

    private void appendFrameItem(TmFrame tmFrame, FrameProperties... frameProperties) {
        for (FrameProperties frameProperty : frameProperties) {
            tmFrame.getFrameItemList().add(new FrameItem(frameProperty.getName(), String.valueOf(Integer.valueOf(frameProperty.getByteLen()) * 8), frameProperty.getRole()));
        }

    }

    private List<Tmpara> transTmPara(MSBPkg msbPkg, Map<String, List<MSBCurvePoint>> curvePointGroupMap, Map<String, MSBCurve> curveMap) {
        return paramService.lambdaQuery().like(MSBParam::getParaCode, msbPkg.getPkgCode()).ge(MSBParam::getProcId, 1)
                .orderByAsc(MSBParam::getParaCode)
                .list().stream().map(msbParam -> {
                    Tmpara tmpara = new Tmpara();
                    tmpara.setCode(msbParam.getParaCode());
                    tmpara.setName(msbParam.getParaName());
                    YcFunctionTypeEnum ycFunctionTypeEnum = YcFunctionTypeEnum.getEnum(msbParam.getRawValueType(), msbParam.getProcId());
                    tmpara.setUnit(msbParam.getParaUnit());
                    YcInputTypeEnum inputTypeEnum = YcInputTypeEnum.getEnum(msbParam.getParaValueType());
                    InputType inputType = new InputType(inputTypeEnum.getType26(), inputTypeEnum.getDesc());
                    if (inputTypeEnum.equals(YcInputTypeEnum.Fun00014)) {
                        inputType.setSignbit(String.valueOf(Long.parseLong(msbParam.getParaMask().replace("0x", ""), 16) - 1));
                    }
                    getByteInfo(msbParam.getParaMask(), msbParam.getOffset1()).forEach(item -> {
                        tmpara.getPosList().add(new GetData(item));
                    });
                    tmpara.setInputType(inputType);
                    switch (ycFunctionTypeEnum) {
                        case COMPLEMENT_CURVE:
                            // 补码曲线，先补码
//                            tmpara.setTmFunc(new TmFunc(YcInputTypeEnum.Fun00014.getDesc(), YcInputTypeEnum.Fun00014.getType26()));
                            handleLine(msbParam, tmpara, ycFunctionTypeEnum, curvePointGroupMap, curveMap);
                            break;
                        // 曲线
                        case LINE:
//                            tmpara.setTmFunc(new TmFunc(inputTypeEnum.getDesc(), inputTypeEnum.getType26()));
                            handleLine(msbParam, tmpara, ycFunctionTypeEnum, curvePointGroupMap, curveMap);
                            break;
                        // 曲线
                        case TEMPERATURE:
                            log.info("温度暂不支持。。");
                            break;
                        default:
                            if (ProcIdTypeEnum.DESCRIPTION.getType().equals(msbParam.getProcId())) {
                                String[] descArray = msbParam.getProcDesc().split("\\|");
                                Arrays.stream(descArray).forEach(descInfo -> {
                                    tmpara.getPhysicsDetail().add(new PhysicsDetailList(descInfo.replaceAll("-", ":")));
                                });
                            }
                            tmpara.setTmFunc(new TmFunc(ycFunctionTypeEnum.getDesc(), ycFunctionTypeEnum.getType26()));
                            tmpara.setTmFuncSpecial(Boolean.FALSE.toString());
                            tmpara.setOutputType(ycFunctionTypeEnum.getOut());
                            break;
                    }
                    return tmpara;
                }).collect(Collectors.toList());
    }


    private void handleLine(MSBParam msbParam, Tmpara tmpara, YcFunctionTypeEnum ycFunctionTypeEnum, Map<String, List<MSBCurvePoint>> curvePointGroupMap, Map<String, MSBCurve> curveMap) {
        tmpara.setOutputType(ycFunctionTypeEnum.getOut());
        tmpara.setTmFuncSpecial(Boolean.TRUE.toString());
        MSBCurve curve = curveMap.get(msbParam.getProcDesc());
        if (ObjectUtil.isNotNull(curve)) {
            List<MSBCurvePoint> curvePointList = curvePointGroupMap.get(curve.getGuId());
            if (CollectionUtil.isNotEmpty(curvePointList)) {
                // y=kx+b
                if (curve.getPointNum() == 2) {
                    MSBCurvePoint curvePoint1 = curvePointList.get(0), curvePoint2 = curvePointList.get(1);
                    String[] kbArrays = getConstantsFromLinearEquation(curvePoint1.getPointX(), curvePoint1.getPointY(), curvePoint2.getPointX(), curvePoint2.getPointY());
                    tmpara.setTmFunc(new LineTmFunc(ycFunctionTypeEnum.getDesc(), ycFunctionTypeEnum.getType26(), kbArrays[0], kbArrays[1]));
                } else {
                    tmpara.setOutputType(GlobalConstant26.CURVE_FIT);
                    tmpara.setTmFunc(new CurveFitFunc(GlobalConstant26.CURVE_FIT, "Func0013", curveFit(curvePointList)));
                }
            }
        }
    }

    private HeaderItem getHeaderItem(AtomicInteger bitCount, String packCfg) {
        String[] packInfos = packCfg.split("#");
        return new HeaderItem(packInfos[1], String.valueOf(bitCount.getAndAdd(Integer.valueOf(packInfos[1]))), packInfos[0], packInfos.length > 2 ? packInfos[2] : StrUtil.EMPTY);
    }

    /**
     * 根据2对xy求解出y=kx+b中的k和b
     */
    public static String[] getConstantsFromLinearEquation(double x1, double y1, double x2, double y2) {
        double k = (y1 - y2) / (x1 - x2);
        double b = y1 - k * x1;
        return new String[]{String.format("%.10f", k), String.format("%.10f", b)};
    }


    // 输入系数为多项式拟合系数数组[kn  kn-1  … k b]，双精度浮点型数组。
    public static String curveFit(List<MSBCurvePoint> curvePointList) {
        ParametricUnivariateFunction function = new PolynomialFunction.Parametric();/*多项式函数*/
        double[] guess = {1, 2, 3, 4}; /*猜测值 依次为 常数项、1次项、二次项*/
        // 初始化拟合
        SimpleCurveFitter curveFitter = SimpleCurveFitter.create(function, guess);
        // 添加数据点
        WeightedObservedPoints observedPoints = new WeightedObservedPoints();
        curvePointList.forEach(msbCurvePoint -> {
            observedPoints.add(msbCurvePoint.getPointX(), msbCurvePoint.getPointY());
        });
        /*
         * best 为拟合结果
         * 依次为 常数项、1次项、二次项
         * 对应 y = a + bx + cx^2 中的 a, b, c
         * */
        List<String> best = Arrays.stream(curveFitter.fit(observedPoints.toList())).mapToObj(item -> new BigDecimal(item).setScale(10, BigDecimal.ROUND_HALF_UP).toString()).collect(Collectors.toList());
        Collections.reverse(best);
        return StrUtil.join(StrUtil.SPACE, best);
    }


    private static List<String> getByteInfo(String hexInfo, int startIdx) {
        List<String> retList = new ArrayList<>();
        hexInfo = hexInfo.replaceAll("0x", StrUtil.EMPTY);
        if (hexInfo.replaceAll("FF", StrUtil.EMPTY).length() > 0) {
            String binStr = HexUtil.hex2Bin(hexInfo);
            binStr = StrUtil.padPre(binStr, hexInfo.length() * 4, "0");
            return getBitIdx(binStr, startIdx);
        } else {
            /* 直接按字节 */
            for (int index = 0; index < hexInfo.length() / 2; index++) {
                retList.add(String.valueOf(startIdx + index));
            }
        }
        return retList;
    }

    public static List<String> getBitIdx(String binStr, int idx) {
        List<String> retList = new ArrayList<>();
        String[] binInfoArry = StrUtil.split(binStr, 8);
        for (String binInfo : binInfoArry) {
            String checkInfo = StrUtil.reverse(binInfo);
            int startIdx = checkInfo.indexOf(String.valueOf(ONE_CHAR)), endIdx = checkInfo.lastIndexOf(String.valueOf(ONE_CHAR));
            if (startIdx > -1 && endIdx > -1) {
                /* 肯定是按位的 */
                for (int index = startIdx; index <= endIdx; index++) {
                    retList.add((idx + index / 8) + "." + (index % 8));
                }
            }
            idx++;
        }
        return retList;
    }


    private static char ONE_CHAR = 49;
    private static String ZERO = "00000000", ONE = "11111111";

    public static int startByte(String binStr) {
        String[] binInfoArry = StrUtil.split(binStr, 8);
        int count = 0;
        for (String binInfo : binInfoArry) {
            if (!binInfo.equals(ZERO)) {
                break;
            } else {
                count++;
            }
        }
        return count;
    }

}