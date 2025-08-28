package com.ht.cloud.telemetry.param.factory;

import com.ht.cloud.exception.ParamDataNullException;
import com.ht.cloud.model.entity.BParam;

/**
 * @program: sat-manager-cloud
 * @description:
 * @author: JiachengLai
 * @create: 2022-06-20
 **/
public class QX1ParamDataFactory extends CustomFunctionFactory {
    public QX1ParamDataFactory(BParam param) {
        super(param);
    }

    /**
     * 生成三轴欧拉角绝对值1
     */
    public Double produceEu1() throws ParamDataNullException {
        return this.produceEu(0);
    }

    /**
     * 生成三轴欧拉角绝对值2
     */
    public Double produceEu2() throws ParamDataNullException {
        return this.produceEu(1);
    }

    /**
     * 生成三轴欧拉角绝对值3
     */
    public Double produceEu3() throws ParamDataNullException {
        return this.produceEu(2);
    }

    /**
     * 计算三轴欧拉角绝对值
     */
    private double produceEu(int index) throws ParamDataNullException {
        // /* 以下基准时间和参数均为QX-1的 */
        // LocalDateTime satelliteTime = DateUtil.toLocalDateTime("2012-07-01 08:00:00").plusSeconds(Long.parseLong(paramValueMap.get("YY0011").toString()));
        // double gpsTime = paramValueMap.get("YS001"); // GPS时间
        //
        // // 闭环使用四元数Qbi(ZA031~ZA034)
        // Float[] Qbi = new Float[]{
        //         paramValueMap.get("ZA031").floatValue(),
        //         paramValueMap.get("ZA032").floatValue(),
        //         paramValueMap.get("ZA033").floatValue(),
        //         paramValueMap.get("ZA034").floatValue()};
        //
        // // YS003-YS005
        // Float[] gpsR = new Float[]{
        //         paramValueMap.get("YS003").floatValue(),
        //         paramValueMap.get("YS004").floatValue(),
        //         paramValueMap.get("YS005").floatValue()};
        //
        // // YS006-YS008
        // Float[] gpsV = new Float[]{
        //         paramValueMap.get("YS006").floatValue(),
        //         paramValueMap.get("YS007").floatValue(),
        //         paramValueMap.get("YS008").floatValue()};
        //
        // /* 计算各种儒略日 */
        // final double dT_UTCTAI = 37;
        // double JdTDB = OrbitDateUtil.toJDTDB(satelliteTime, dT_UTCTAI);
        // final double dT = 0.591162;
        // double JdUT1 = OrbitDateUtil.toJDUT1(satelliteTime, dT);
        // double JC = OrbitDateUtil.getJC(satelliteTime, dT_UTCTAI);
        //
        // /* 计算格林尼治平恒星时(h) */
        // Double dGMST = OrbitUtil.GMST(JdUT1, JC);
        //
        // /* 计算J2000到ECF的旋转四元数，获取qQEI */
        // Float[] qQEI = new Float[4];
        // OrbitUtil.J20002ECF(JdTDB, dGMST, qQEI);
        //
        // /* GPS数据转换，获取Ri、Vi和OE */
        // // 构建GPSData
        // GPSData gpsData = new GPSData();
        // gpsData.setR(gpsR);
        // gpsData.setV(gpsV);
        // gpsData.setBFlagValid(true);
        // gpsData.setGPSTime(gpsTime);  // YS001的值，绝对定位时间整秒
        // // 进行GPS数据转换
        // Float[] Ri = new Float[3];
        // Float[] Vi = new Float[3];
        // OrbitElement OE_GPS = new OrbitElement();
        // OrbitParam OrbPram_GPS = new OrbitParam();
        // OrbitUtil.GPSConversion(gpsData, true, qQEI, Ri, Vi, null, OE_GPS, OrbPram_GPS);
        //
        // /* 计算轨道系相对惯性系的姿态四元素Qoi */
        // // 获取Qoi
        // Float[] h = new Float[3];
        // Float[] Qoi = new Float[4];
        // OrbitUtil.OrbFrame(OE_GPS, null, Ri, Vi, h, Qoi, null);
        //
        // /* 计算Qoi和闭环使用四元数Qbi(ZA031~ZA034)的误差四元数Qerr */
        // Float[] Qerr = new Float[4];
        // OrbitMathUtil.QConjProd(Qoi, Qbi, Qerr);
        //
        // /* 误差四元数Qerr转三轴欧拉角 */
        // Float[][] pMtx = OrbitMathUtil.Q2C(Qerr);
        // Float[] EU = new Float[3];
        // OrbitMathUtil.C2Eu321(pMtx, EU);
        //
        // return EU[index].doubleValue();
        return 0.0;
    }
}
