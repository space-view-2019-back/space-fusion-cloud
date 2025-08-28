package com.ht.cloud.util;

import cn.hutool.core.date.TimeInterval;
import lombok.extern.slf4j.Slf4j;
import org.gdal.gdal.Band;
import org.gdal.gdal.Dataset;
import org.gdal.gdal.gdal;
import org.gdal.gdalconst.gdalconst;
import org.opencv.core.CvType;
import org.opencv.core.Mat;
import org.opencv.core.Size;
import org.opencv.imgcodecs.Imgcodecs;
import org.opencv.imgproc.Imgproc;

@Slf4j
public class MatUtil {

    static {
        ServiceUtil.loadOpencv();
        gdal.AllRegister();
        gdal.SetConfigOption("GDAL_FILENAME_IS_UTF8", "YES");
    }


    public static Mat getMatByArray(double[][] data, int type) {
        int h = data.length, w = data[0].length;
        Mat reMat = new Mat(h, w, type);
        for (int yIndex = 0; yIndex < h; yIndex++) {
            double[] transData = new double[data[yIndex].length];
            for (int xIndex = 0; xIndex < transData.length; xIndex++) {
                transData[xIndex] = data[yIndex][xIndex];
            }
            reMat.put(yIndex, 0, transData);
        }
        return reMat;
    }

    public static Mat getMatByArray64(double[][] data, int type) {
        int h = data.length, w = data[0].length;
        Mat reMat = new Mat(h, w, type);
        for (int yIndex = 0; yIndex < h; yIndex++) {
            reMat.put(yIndex, 0, data[yIndex]);
        }
        return reMat;
    }


    public static MatVo showDataMat(String path, boolean needMat) {
        MatVo matVo = new MatVo(path.substring(path.lastIndexOf(".tif") - 3));
        Dataset dataset = gdal.Open(path, gdalconst.GA_ReadOnly);
        Band band = dataset.GetRasterBand(1);
        int cW = band.getXSize(), cH = band.getYSize();
        if (needMat) {
            Mat srcMat = new Mat(cH, cW, CvType.CV_64F);
            matVo.setMat(srcMat);
        }
        double[][] retArray = new double[band.getYSize()][band.getXSize()],
                lineArray = new double[band.getYSize()][band.getXSize()];
        for (int yIndex = 0; yIndex < band.getYSize(); yIndex++) {
            double buf[] = retArray[yIndex], cpBuf[] = buf.clone();
            band.ReadRaster(0, yIndex, band.getXSize(), 1, buf);
            for (int xIndex = 0; xIndex < band.getXSize(); xIndex++) {
                double val = buf[xIndex];
                if (val > matVo.getMax()) {
                    matVo.setMax(val);
                } else if (val < matVo.getMin()) {
                    matVo.setMin(val);
                }
            }
            System.arraycopy(buf, 0, cpBuf, 0, lineArray[yIndex].length);
            lineArray[yIndex] = cpBuf;
            if (needMat) {
                matVo.getMat().put(yIndex, 0, buf);
            }
        }
        matVo.setLineData(lineArray);
        matVo.setMatData(retArray);
        band.delete();
        dataset.delete();
        log.info("showDataMat max{},min{}", matVo.getMax(), matVo.getMin());
        return matVo;
    }

    public static void generateQuickView(String path, String outPath, int mSize, int sSzie) {
        TimeInterval timer = DateUtil.timer();
        MatVo rcMatVo = MatUtil.showDataQuickMat(path);
        log.info("读取耗时：{}", timer.interval());
//         timer = DateUtil.timer();
        MatUtil.linearStretchWithData(rcMatVo, rcMatVo.getLineData(), 0.25, 255, 0.02, true);
//         log.info("linear耗时：{}" ,timer.interval());
        Mat dstMat = new Mat();
        Mat merge = MatUtil.getMatByArray64(rcMatVo.getLineData(), CvType.CV_64F);
        Imgproc.resize(merge, dstMat, new Size(mSize, mSize));
        Imgcodecs.imwrite(outPath + ".jpg", dstMat);
        Mat thumbMat = new Mat();
        Imgproc.resize(dstMat, thumbMat, new Size(sSzie, sSzie));
        Imgcodecs.imwrite(outPath + "_thumb.jpg", thumbMat);
        log.info("QuickView 生成耗时：{}", timer.interval());
    }

    public static void generateQuickViewSingle(String path, String outPath, int width, int height) {
        TimeInterval timer = DateUtil.timer();
        MatVo rcMatVo = MatUtil.showDataQuickMat(path);
        log.info("读取耗时：{}", timer.interval());
//         timer = DateUtil.timer();
        MatUtil.linearStretchWithData(rcMatVo, rcMatVo.getLineData(), 0.25, 255, 0.02, true);
//         log.info("linear耗时：{}" ,timer.interval());
        Mat dstMat = new Mat();
        Mat merge = MatUtil.getMatByArray64(rcMatVo.getLineData(), CvType.CV_64F);
        Imgproc.resize(merge, dstMat, new Size(width, height));
        Imgcodecs.imwrite(outPath + ".jpg", dstMat);
        log.info("QuickView 生成耗时：{}", timer.interval());
    }

    public static void main(String[] args) {
        String path = "F:\\satftp\\HN\\real_data\\HN0101_20220228213923_QTH\\CXZHSJ1\\0002\\HN01_001\\";
        String outPath = path + "123123";

        generateQuickView(path + "HN01_001_01.tif", outPath, 5120, 2560);
    }

    public static MatVo showDataQuickMat(String path) {
        MatVo matVo = new MatVo(path.substring(path.lastIndexOf(".tif") - 3));
        Dataset dataset = gdal.Open(path, gdalconst.GA_ReadOnly);
        Band band = dataset.GetRasterBand(1);
        double[][] retArray = new double[band.getYSize()][band.getXSize()];
        for (int yIndex = 0; yIndex < band.getYSize(); yIndex++) {
            double buf[] = retArray[yIndex];
            band.ReadRaster(0, yIndex, band.getXSize(), 1, buf);
            for (int xIndex = 0; xIndex < band.getXSize(); xIndex++) {
                double val = buf[xIndex];
                if (val > matVo.getMax()) {
                    matVo.setMax(val);
                } else if (val < matVo.getMin()) {
                    matVo.setMin(val);
                }
            }
        }
        matVo.setLineData(retArray);
        band.delete();
        dataset.delete();
        log.info("showDataMat max{},min{}", matVo.getMax(), matVo.getMin());
        return matVo;
    }

    public static void linearStretchWithDataIng(MatVo matVo, double[][] matData, double new_min, double new_max, double ratio, boolean needCheck) {
        double[] oldVal = ArrayUtils.histogramCalc(matData, ratio);
        double old_min = oldVal[0], old_max = oldVal[1];
        if (needCheck) {
            if (old_min > 1) {
                old_min -= 1;
            }
            if (old_max < 255) {
                old_max += 1;
            }
        }
        ArrayUtils.leWhere(matData, old_min, old_min);
        ArrayUtils.geWhere(matData, old_max, old_max);
        double calc = (new_max - new_min) / (old_max - old_min);
        ArrayUtils.subtract(matData, old_min);
        ArrayUtils.muld(matData, calc);
        ArrayUtils.add(matData, new_min);
        if (null != matVo) {
            /* 去除小数点*/
            int m = matData.length, n = matData[0].length;
            for (int i = 0; i < m; i++) {
                for (int j = 0; j < n; j++) {
                    matData[i][j] = Math.floor(matData[i][j]);
                }
            }
            log.info("old min = {},old max = {} new min = {},new max = {}", matVo.getMin(), matVo.getMax(), old_min, old_max);
            matVo.setLineData(matData);
            matVo.setMin(old_min);
            matVo.setMax(old_max);
        }
    }

    public static void linearStretchWithData(MatVo matVo, double[][] matData, double new_min, double new_max, double ratio, boolean needCheck) {
        // # 更新影像数据降位方式
        double mCalc = matVo.getMax() - matVo.getMin() + 0.01;
        ArrayUtils.subtract(matData, matVo.getMin());
        ArrayUtils.div(matData, mCalc);
        ArrayUtils.muld(matData, 255);
        ArrayUtils.leWhere(matData, new_min, 128);
        MatUtil.linearStretchWithDataIng(matVo, matData, new_min, new_max, ratio, needCheck);
    }

    public static Mat getLinearMatByArray(double[][] data, int type) {
        double max = 0.0, min = 65535;
        int m = data.length, n = data[0].length;
        for (int i = 0; i < m; i++) {
            for (int j = 0; j < n; j++) {
                if (data[i][j] < min) {
                    min = data[i][j];
                } else if (data[i][j] > max) {
                    max = data[i][j];
                }
            }
        }
        // # 更新影像数据降位方式
        double mCalc = max - min + 0.01;
        ArrayUtils.subtract(data, min);
        ArrayUtils.div(data, mCalc);
        ArrayUtils.muld(data, 255);
        ArrayUtils.leWhere(data, 1, 128);
        linearStretchWithDataIng(null, data, 1, 255, 0.02, false);
        int h = data.length, w = data[0].length;
        Mat reMat = new Mat(h, w, type);
        for (int yIndex = 0; yIndex < h; yIndex++) {
            reMat.put(yIndex, 0, data[yIndex]);
        }
        return reMat;
    }


    public static Mat getLinearMatByArray(Mat srcMat) {
        MatVo matVo = new MatVo();
        Mat ing = new Mat();
        srcMat.convertTo(ing, CvType.CV_64F);
        double[][] matData = MatUtil.getArrayByMat(ing, matVo);
        MatVo rcMatVo = MatUtil.getMatVo(matData);
        MatUtil.linearStretchWithData(rcMatVo, rcMatVo.getLineData(), 0.25, 255, 0.02, true);
        Mat retMat = MatUtil.getLinearMatByArray(rcMatVo.getLineData(), CvType.CV_8U);
        return retMat;
    }

    public static MatVo getMatVo(double[][] data) {
        MatVo vo = new MatVo(100);
        vo.setMatData(data);
        int m = data.length, n = data[0].length;
        double[][] lineArray = new double[m][n];
        Mat reMat = new Mat(m, n, CvType.CV_64F);
        for (int i = 0; i < m; i++) {
            double[] cpBuf = data[i].clone();
            System.arraycopy(data[i], 0, cpBuf, 0, lineArray[i].length);
            reMat.put(i, 0, data[i]);
            for (int j = 0; j < n; j++) {
                double val = data[i][j];
                if (val > vo.getMax()) {
                    vo.setMax(val);
                } else if (val < vo.getMin()) {
                    vo.setMin(val);
                }
            }
            lineArray[i] = cpBuf;
        }
        vo.setLineData(lineArray);
        vo.setMat(reMat);
        return vo;
    }

    public static double[][] getArrayByMat(Mat mat, MatVo matVo) {
        double[][] ret = new double[mat.rows()][mat.cols()];
        double[] buf = new double[mat.cols()];
        for (int yIndex = 0; yIndex < ret.length; yIndex++) {
            mat.get(yIndex, 0, buf);
            ret[yIndex] = buf;
            for (int i = 0; i < buf.length; i++) {
                double val = buf[i];
                if (val > matVo.getMax()) {
                    matVo.setMax(val);
                } else if (val < matVo.getMin()) {
                    matVo.setMin(val);
                }
            }
            buf = new double[mat.cols()];
        }
        return ret;
    }

}
