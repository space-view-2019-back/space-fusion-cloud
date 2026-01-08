package com.ht.cloud.utils;

import com.ht.cloud.constant.OrbitConstant;
import com.sf.core.exception.InvalidParamException;

/**
 * @program: sat-manager-cloud
 * @description:
 * @author: JiachengLai
 * @create: 2022-04-20
 **/

public class OrbitMathUtil {
    /**
     * 向量求模
     *
     * @param pVec 向量
     * @return 向量模值
     */
    public static Float Normal(Float[] pVec) {
        float dN = 0;
        for (int i = 0, len = pVec.length; i < len; i++) {
            dN += pVec[i] * pVec[i];
        }
        dN = (float) Math.sqrt(dN);
        return dN;
    }


    public static void Normalize(Float[] pVec) {
        int len = pVec.length;

        float dN = 0;
        int i;
        for (i = 0; i < len; i++) {
            dN += pVec[i] * pVec[i];
        }
        dN = (float) Math.sqrt(dN);
        if (dN > 1e-7) {
            for (i = 0; i < len; i++) {
                pVec[i] = pVec[i] / dN;
            }
        }
    }

    /**
     * 四元数共轭与3维向量乘法
     *
     * @param Q 四元数
     * @param V 3维向量
     * @return VResult Q'与V的积,即Q*[V 0]*Q'
     */
    public static Float[] QConjV3Prod(Float[] Q, Float[] V) {
        Float[] QV = {V[0], V[1], V[2], 0.0f};

        Normalize(Q);
        Float[] Qt3 = {-Q[0], -Q[1], -Q[2], Q[3]};

        Float[] Qt2 = QProd(QProd(Q, QV), Qt3);
        return new Float[]{Qt2[0], Qt2[1], Qt2[2]};
    }

    public static Float[] VecSum(Float[] VA, Float[] VB) {
        int len = VA.length;
        Float[] Vout = new Float[len];
        for (int i = 0; i < len; i++) {
            Vout[i] = VA[i] + VB[i];
        }
        return Vout;
    }

    /**
     * 数据拷贝
     *
     * @param source      源
     * @param destination 目标
     */
    public static void Cpy(Object[] source, Object[] destination) {
        if (source.length != destination.length) {
           throw new InvalidParamException("数组数据拷贝时source与destination长度不一致！");
        }

        System.arraycopy(source, 0, destination, 0, destination.length);
    }

    /**
     * 数据拷贝
     *
     * @param source      源
     * @param destination 目标
     */
    public static void Cpy(Object[][] source, Object[][] destination) {
        int sourceLen = source.length;
        if (sourceLen == 0 || destination.length == 0) {
           throw new InvalidParamException("source或destination数组大小为0");
        }

        if (sourceLen != destination.length || source[0].length != destination[0].length) {
           throw new InvalidParamException("数组数据拷贝时source与destination长度不一致！");
        }

        for (int i = 0; i < sourceLen; i++) {
            System.arraycopy(source[i], 0, destination[i], 0, source[0].length);
        }
    }

    /**
     * [0，2π)的atan2函数
     *
     * @param dUp   反正切的分子
     * @param dDown 反正切的分母
     * @return 返回反正切的结果α, 单位rad; α满足tan(α)=dUp/dDown,α∈[0，2π)
     */
    public static Float Atan2h(Float dUp, Float dDown) {
        double dAlpha;
        float dTa;
        if ((Math.abs(dUp) <= OrbitConstant.EPS) && (Math.abs(dDown) <= OrbitConstant.EPS)) {
            dAlpha = 0.0f;
        } else if ((Math.abs(dDown) <= OrbitConstant.EPS) && (dUp > 0.0)) {
            dAlpha = Math.PI / 2.0f;
        } else if ((Math.abs(dDown) <= OrbitConstant.EPS) && (dUp < 0.0)) {
            dAlpha = Math.PI * 3.0f / 2.0f;
        } else {
            /*dDown!=0*/
            dTa = (float) Math.atan(dUp / dDown);
            if ((dTa >= 0.0) && (dUp >= 0.0)) {
                /*alpha在第一象限*/
                dAlpha = dTa;
            } else if (!(dTa >= 0.0) && !(dUp >= 0.0)) {
                /*alpha在第四象限*/
                dAlpha = dTa + Math.PI * 2;
            } else {
                /*alpha在第二、三象限*/
                dAlpha = dTa + Math.PI;
            }
        }
        return (float) dAlpha;
    }

    /**
     * C = A × B
     */
    public static Float[] VecCross(Float[] A, Float[] B) {
        if (A.length != 3 || B.length != 3) {
           throw new InvalidParamException("数组大小不为3！");
        }
        Float[] C = new Float[3];
        C[0] = -A[2] * B[1] + A[1] * B[2];
        C[1] = A[2] * B[0] - A[0] * B[2];
        C[2] = -A[1] * B[0] + A[0] * B[1];
        return C;
    }

    public static Float[] VecMulNum(Float[] Vin, int Len, Float Num) {
        Float[] Vout = new Float[Len];
        int i;
        for (i = 0; i < Len; i++) {
            Vout[i] = Vin[i] * Num;
        }
        return Vout;
    }

    /**
     * 获取角时
     */
    public static Double H2RAD(double dH) {
        return dH * 0.26179938779914944;
    }

    /**
     * 儒略世纪数
     */
    public static Double TJD(double dJd) {
        return (dJd - 2451545.0) / 36525.0;
    }

    /**
     * 弧秒(")转换为弧度
     */
    public static Double M2RAD(double dAsc) {
        return dAsc * .48481368110953598e-5;
    }

    /**
     * z轴旋转方向余弦矩阵
     *
     * @param dSita 逆时针绕z轴的旋转角度，单位弧度
     * @return DCMResult 3*3方向余弦矩阵
     */
    public static Float[][] DCMz(double dSita) {
        Float[][] DCMResult = new Float[3][3];
        DCMResult[0][0] = (float) Math.cos(dSita);
        DCMResult[0][1] = (float) Math.sin(dSita);
        DCMResult[0][2] = 0.0f;
        DCMResult[1][0] = -DCMResult[0][1];
        DCMResult[1][1] = DCMResult[0][0];
        DCMResult[1][2] = 0.0f;
        DCMResult[2][0] = 0.0f;
        DCMResult[2][1] = 0.0f;
        DCMResult[2][2] = 1.0f;
        return DCMResult;
    }

    /**
     * y轴旋转方向余弦矩阵
     *
     * @param dSita 逆时针绕y轴的旋转角度，单位弧度
     * @return m3DCMResult：3*3方向余弦矩阵
     */
    public static Float[][] DCMy(double dSita) {
        Float[][] DCMResult = new Float[3][3];
        DCMResult[0][0] = (float) Math.cos(dSita);
        DCMResult[0][1] = 0.0f;
        DCMResult[0][2] = -(float) Math.sin(dSita);
        DCMResult[1][0] = 0.0f;
        DCMResult[1][1] = 1.0f;
        DCMResult[1][2] = 0.0f;
        DCMResult[2][0] = -DCMResult[0][2];
        DCMResult[2][1] = 0.0f;
        DCMResult[2][2] = DCMResult[0][0];
        return DCMResult;
    }

    /**
     * 2个矩阵相乘
     *
     * @param pdMtx1 M*N
     * @param pdMtx2 N*L
     * @param dRst   返回值,M*L
     */
    public static void MtxPrdMtx(Float[][] pdMtx1, Float[][] pdMtx2, Float[][] dRst, int m, int n, int l) {
        int i, j, k;
        float[][] dTmp = new float[9][9];
        for (i = 0; i < m; i++) {
            for (j = 0; j < l; j++) {
                for (k = 0; k < n; k++) {
                    dTmp[i][j] += pdMtx1[i][k] * pdMtx2[k][j];
                }
            }
        }
        for (i = 0; i < m; i++) {
            for (j = 0; j < l; j++) {
                dRst[i][j] = dTmp[i][j];
            }
        }
    }

    /**
     * 坐标旋转矩阵转为四元数
     *
     * @param DCM  旧系至新系坐标旋转矩阵
     * @param QOut 坐标旋转四元数
     */
    public static Float[] C2Q(Float[][] DCM, Float[] QOut) {
        double dTr = 0.0, dU1 = 0.0, dU2 = 0.0, dU3 = 0.0, dQ4 = 0.0;
        double[] UDCM = new double[3];
        double dDCM = 0.0, dDCM2 = 0.0;
        double[] QResult = new double[4];

        dTr = DCM[0][0] + DCM[2][2] + DCM[1][1];
        if (dTr > 0.0) {
            /*positive trace*/
            dQ4 = 0.5 * Math.sqrt((dTr + 1.0));        /*111108去除小于零的保护*/
            QResult[0] = Math.abs(dQ4) < OrbitConstant.EPS ? 0.0 : (DCM[1][2] - DCM[2][1]) / (4.0 * dQ4);
            QResult[1] = Math.abs(dQ4) < OrbitConstant.EPS ? 0.0 : (DCM[2][0] - DCM[0][2]) / (4.0 * dQ4);
            QResult[2] = Math.abs(dQ4) < OrbitConstant.EPS ? 0.0 : (DCM[0][1] - DCM[1][0]) / (4.0 * dQ4);
            QResult[3] = dQ4;
        } else {
            /*negative trace*/
            dU1 = DCM[0][0];
            dU2 = DCM[1][1];
            dU3 = DCM[2][2];
            if ((dU2 > dU1) && (dU2 > dU3)) {
                UDCM[0] = DCM[1][0] + DCM[0][1];
                UDCM[1] = DCM[1][2] + DCM[2][1];
                UDCM[2] = DCM[2][0] - DCM[0][2];
                dDCM = (dU2 - (dU1 + dU3) + 1.0) < 0.0 ? 0.0 : Math.sqrt(dU2 - (dU1 + dU3) + 1.0);
                if (Math.abs(dDCM) > OrbitConstant.EPS) {
                    dDCM2 = 0.5 / dDCM;
                }
                UDCM[0] = UDCM[0] * dDCM2;
                UDCM[1] = UDCM[1] * dDCM2;
                UDCM[2] = UDCM[2] * dDCM2;
                QResult[0] = UDCM[0];
                QResult[1] = dDCM * 0.5;
                QResult[2] = UDCM[1];
                QResult[3] = UDCM[2];
            } else if (dU3 > dU1) {
                UDCM[0] = DCM[0][2] + DCM[2][0];
                UDCM[1] = DCM[1][2] + DCM[2][1];
                UDCM[2] = DCM[0][1] - DCM[1][0];
                dDCM = (dU3 - (dU1 + dU2) + 1.0) < 0.0 ? 0.0 : Math.sqrt(dU3 - (dU1 + dU2) + 1.0);
                if (Math.abs(dDCM) > OrbitConstant.EPS) {
                    dDCM2 = 0.5 / dDCM;
                }
                UDCM[0] = UDCM[0] * dDCM2;
                UDCM[1] = UDCM[1] * dDCM2;
                UDCM[2] = UDCM[2] * dDCM2;
                QResult[0] = UDCM[0];
                QResult[1] = UDCM[1];
                QResult[2] = dDCM * 0.5;
                QResult[3] = UDCM[2];
            } else {
                UDCM[0] = DCM[1][0] + DCM[0][1];
                UDCM[1] = DCM[0][2] + DCM[2][0];
                UDCM[2] = DCM[1][2] - DCM[2][1];
                dDCM = (dU1 - (dU2 + dU3) + 1.0) < 0.0 ? 0.0 : Math.sqrt(dU1 - (dU2 + dU3) + 1.0);
                if (Math.abs(dDCM) > OrbitConstant.EPS) {
                    dDCM2 = 0.5 / dDCM;
                }
                UDCM[0] = UDCM[0] * dDCM2;
                UDCM[1] = UDCM[1] * dDCM2;
                UDCM[2] = UDCM[2] * dDCM2;
                QResult[0] = dDCM * 0.5;
                QResult[1] = UDCM[0];
                QResult[2] = UDCM[1];
                QResult[3] = UDCM[2];
            }
        }
        QOut[0] = (float) QResult[0];
        QOut[1] = (float) QResult[1];
        QOut[2] = (float) QResult[2];
        QOut[3] = (float) QResult[3];
        return QOut;
    }

    /**
     * 限定周期性数据范围
     *
     * @param dSita 所处理数值
     * @param dX    下(上)界
     * @param dY    上(下)界
     * @return 限制后的结果
     */
    public static Double X2Y(double dSita, double dX, double dY) {
        double dTe, dT, dR;

        if (Math.abs(dX - dY) < OrbitConstant.EPS) {
            return dSita;
        } else {
            if (dY < dX) {
                dTe = dX;
                dX = dY;
                dY = dTe;
            }
        }/*删除else空分支*/
        dT = dY - dX;
        dR = dSita;
        /*删除无法到达的分支*/
        if (dSita < dX) {
            dR = dSita + (Math.floor((dX - dSita) / dT) + 1.0) * dT;
        } else {
            if (dSita >= dY) {
                dR = dSita - (Math.floor((dSita - dY) / dT) + 1.0) * dT;
            }
        }
        /*删除else空分支*/
        if (Math.abs(dR - dY) < OrbitConstant.EPS) {
            dR = dR - dT;
        }
        return dR;
    }

    /*
     * 姿态四元数求方向余弦矩阵
     * @param Q 四元数地址
     * @return  pMtx:方向余弦矩阵地址
     */
    public static Float[][] Q2C(Float[] Q) {
        Float[] pMtx = new Float[9];
        pMtx[0] = Q[0] * Q[0] - Q[1] * Q[1] - Q[2] * Q[2] + Q[3] * Q[3];
        pMtx[1] = 2.0f * (Q[0] * Q[1] + Q[2] * Q[3]);
        pMtx[2] = 2.0f * (Q[0] * Q[2] - Q[1] * Q[3]);

        pMtx[3] = 2.0f * (Q[0] * Q[1] - Q[2] * Q[3]);
        pMtx[4] = -Q[0] * Q[0] + Q[1] * Q[1] - Q[2] * Q[2] + Q[3] * Q[3];
        pMtx[5] = 2.0f * (Q[1] * Q[2] + Q[0] * Q[3]);

        pMtx[6] = 2.0f * (Q[0] * Q[2] + Q[1] * Q[3]);
        pMtx[7] = 2.0f * (Q[1] * Q[2] - Q[0] * Q[3]);
        pMtx[8] = -Q[0] * Q[0] - Q[1] * Q[1] + Q[2] * Q[2] + Q[3] * Q[3];
        return new Float[][]{
                {pMtx[0], pMtx[1], pMtx[2]},
                {pMtx[3], pMtx[4], pMtx[5]},
                {pMtx[6], pMtx[7], pMtx[8]}
        };
    }

    /**
     * 方向余弦阵转换为欧拉角(321)
     *
     * @param DCM 3*3方向余弦阵
     * @param Eu  321欧拉角,三维向量,分别为(φ,θ,ψ),φ-x轴转角,θ-y轴转角,ψ-z轴转角,角度单位为弧度,θ∈(-п/2,п/2];φ,ψ∈(-п,п];奇点θ=п/2
     * @return 若成功则返回Ture, 若遇奇点则返回False
     */
    public static Float[] C2Eu321(Float[][] DCM, Float[] Eu) {
        double dGama, dSita, dPhi, dPhim, dGamam;
        boolean bSingular = false, bSingulargama = false, bSingularphi = false;/*奇点*/

        /* 奇点角 */
        if ((DCM[0][2] >= 1.0) || (DCM[0][2] < -1.0)) {
            dSita = Math.PI / 2.0;
        } else {
            dSita = Math.asin(-DCM[0][2]);
        }

        /* DCM有0 */
        if (Math.abs(DCM[0][0]) < OrbitConstant.EPS) {
            if (DCM[0][1] > OrbitConstant.EPS) {
                dPhi = Math.PI / 2.0;
            } else if (DCM[0][1] < -OrbitConstant.EPS) {
                dPhi = -Math.PI / 2.0;
            } else {
                dPhi = 0.0;
                bSingularphi = true;
            }
        } else if (Math.abs(DCM[0][1]) < OrbitConstant.EPS) {
            if (DCM[0][0] > OrbitConstant.EPS) {
                dPhi = 0.0;
            } else if (DCM[0][0] < -OrbitConstant.EPS) {
                dPhi = Math.PI;
            } else {
                dPhi = 0;
                bSingularphi = true;
            }
        } else {/* DCM非0 */
            dPhim = Math.atan(DCM[0][1] / DCM[0][0]);
            if (DCM[0][0] > 0.0) {
                dPhi = dPhim;
            } else { /*T[0][0]<0.0*/
                if (dPhim > 0.0) {
                    dPhi = dPhim - Math.PI;
                } else {/*dPhim<0.0*/
                    dPhi = dPhim + Math.PI;
                }
            }
        }

        if (Math.abs(DCM[1][2]) < OrbitConstant.EPS) {
            if (DCM[2][2] > OrbitConstant.EPS) {
                dGama = 0.0;
            } else if (DCM[2][2] < -OrbitConstant.EPS) {
                dGama = Math.PI;
            } else {
                dGama = 0.0;
                bSingulargama = true;
            }
        } else if (Math.abs(DCM[2][2]) < OrbitConstant.EPS) {
            if (DCM[1][2] > OrbitConstant.EPS) {
                dGama = Math.PI / 2.0;
            } else if (DCM[1][2] < -OrbitConstant.EPS) {
                dGama = -Math.PI / 2.0;
            } else {
                dGama = 0.0;
                bSingulargama = true;
            }
        } else {
            dGamam = Math.atan(DCM[1][2] / DCM[2][2]);
            if (DCM[2][2] > 0.0) {
                dGama = dGamam;
            } else {/*DCM[2][2]<0.0*/
                if (dGamam > 0.0) {
                    dGama = dGamam - Math.PI;
                } else {/*dGamam<0.0*/
                    dGama = dGamam + Math.PI;
                }
            }
        }

        /* 奇点处理  */
        if ((bSingularphi) || (bSingulargama)) {
            bSingular = true;
            if (bSingulargama) {
                dGama = 0.0;
            }
            if (bSingularphi) {
                dPhi = 0.0;
            }
        }

        Eu[0] = (float) dGama;
        Eu[1] = (float) dSita;
        Eu[2] = (float) dPhi;
        return Eu;
    }

    /**
     * 弧度转为角时
     */
    public static Double RAD2H(Double dRad) {
        return (dRad) * 3.81971863420548807;
    }

    /*========================= MACSCM23: MACSCM_QProd ====================================*/

    /**
     * 四元数乘法
     *
     * @param Q1 四元数1
     * @param Q2 四元数2
     * @return qResult Q1*Q2
     */
    public static Float[] QProd(Float[] Q1, Float[] Q2) {
        int i;
        float[] VV = {0.0f, 0.0f, 0.0f};
        float[] Qtemp = new float[4];

        Qtemp[3] = Q1[3] * Q2[3] - Q1[0] * Q2[0] - Q1[1] * Q2[1] - Q1[2] * Q2[2];
        VV[0] = Q1[1] * Q2[2] - Q1[2] * Q2[1];
        VV[1] = Q1[2] * Q2[0] - Q1[0] * Q2[2];
        VV[2] = Q1[0] * Q2[1] - Q1[1] * Q2[0];
        for (i = 0; i < 3; i++) {
            Qtemp[i] = Q2[3] * Q1[i] + Q1[3] * Q2[i] + VV[i];
        }
        return new Float[]{Qtemp[0], Qtemp[1], Qtemp[2], Qtemp[3]};
    }

    /*========================= MACSCM24: MACSCM_QConjProd ====================================*/

    /**
     * 四元数共轭乘法
     *
     * @param Q1      四元数1
     * @param Q2      四元数2
     * @param QResult 四元数共轭积Q1'*Q2
     */
    public static Float[] QConjProd(Float[] Q1, Float[] Q2, Float[] QResult) {
        int i;
        float[] VV = new float[3];
        float[] Qc = new float[4], QTemp = new float[4];

        Qc[0] = -Q1[0];
        Qc[1] = -Q1[1];
        Qc[2] = -Q1[2];
        Qc[3] = Q1[3];
        QTemp[3] = Qc[3] * Q2[3] - Qc[0] * Q2[0] - Qc[1] * Q2[1] - Qc[2] * Q2[2];
        VV[0] = Qc[1] * Q2[2] - Qc[2] * Q2[1];
        VV[1] = Qc[2] * Q2[0] - Qc[0] * Q2[2];
        VV[2] = Qc[0] * Q2[1] - Qc[1] * Q2[0];
        for (i = 0; i < 3; i++) {
            QTemp[i] = Q2[3] * Qc[i] + Qc[3] * Q2[i] + VV[i];
        }
        QResult[0] = QTemp[0];
        QResult[1] = QTemp[1];
        QResult[2] = QTemp[2];
        QResult[3] = QTemp[3];
        return QResult;
    }

}
