package com.ht.cloud.util;

import cn.hutool.core.date.TimeInterval;
import com.ht.cloud.constant.SatGlobalConstant;
import lombok.extern.slf4j.Slf4j;
import org.gdal.gdal.Band;
import org.gdal.gdal.Dataset;
import org.gdal.gdal.Driver;
import org.gdal.gdal.gdal;
import org.gdal.gdalconst.gdalconst;
import org.opencv.calib3d.Calib3d;
import org.opencv.core.*;
import org.opencv.features2d.DescriptorMatcher;
import org.opencv.features2d.Features2d;
import org.opencv.features2d.SIFT;
import org.opencv.imgcodecs.Imgcodecs;
import org.opencv.imgproc.Imgproc;

import java.io.File;
import java.util.*;

@Slf4j
public class AlignBlock {

    private int win_w = 2000, win_h = 5000, stripe_height = 1000,
            stripe_extension = 200, block_overlap = 200;

    private Driver oDriver;

    private boolean isDebug = true;

    private String runBandInfo = null;

    private int imageIndex = 0;

    static Map<String, Double[][]> affineMap = new HashMap<>();

    static {
        affineMap.put("1A", new Double[][]{{0.99989769, -0.00002017, 2.93801458}, {-0.00183033, 1.00005233, -196.12076300}});
        affineMap.put("3A", new Double[][]{{0.99996724, -0.00006594, 5.61006726}, {-0.00368236, 1.00041065, -192.14099750}});
        affineMap.put("4A", new Double[][]{{0.99996676, -0.00002441, -2.60376728}, {0.00178962, 0.99982008, -203.93563150}});
        affineMap.put("5A", new Double[][]{{1.00000032, -0.00004775, 10.89280787}, {-0.00716186, 1.00076298, -183.73159583}});
        affineMap.put("6A", new Double[][]{{1.00039187, 0.00006137, -9.03584145}, {0.00594732, 1.00004498, -213.76187450}});

        affineMap.put("1A_R", new Double[][]{{0.99986650, 0.00001233, -197.34682133}, {-0.00139555, 0.99991130, -200.16081630}});
        affineMap.put("3A_R", new Double[][]{{0.99992004, -0.00012491, -194.50511167}, {-0.00277463, 1.00038124, -200.69383200}});
        affineMap.put("4A_R", new Double[][]{{0.99999873, -0.00000364, -202.61287883}, {0.00145737, 0.99983557, -199.68636567}});
        affineMap.put("5A_R", new Double[][]{{0.99992986, -0.00010940, -189.28727650}, {-0.00546560, 1.00053700, -200.52879550}});
        affineMap.put("6A_R", new Double[][]{{1.00041935, 0.00033242, -208.32754775}, {0.00409694, 0.99964205, -200.06433750}});

        affineMap.put("1B", new Double[][]{{0.99986682, -0.00006134, 2.92200450}, {0.00119573, 0.99992134, -202.62304167}});
        affineMap.put("3B", new Double[][]{{0.99995587, 0.00013305, 5.19301696}, {0.00239176, 0.99992691, -205.30351150}});
        affineMap.put("4B", new Double[][]{{1.00008519, 0.00028462, -2.91076214}, {-0.00118478, 1.00061948, -198.26736950}});
        affineMap.put("5B", new Double[][]{{1.00005147, -0.00032571, 10.74218748}, {0.00477767, 0.99955170, -211.11230075}});
        affineMap.put("6B", new Double[][]{{1.00041443, -0.00048854, -7.85660589}, {-0.00342065, 0.99969575, -191.62405233}});

        affineMap.put("1B_R", new Double[][]{{0.99985548, 0.00002351, -197.46620967}, {0.00159396, 1.00001836, -200.00802000}});
        affineMap.put("3B_R", new Double[][]{{0.99989487, 0.00011195, -194.88008483}, {0.00318138, 0.99974777, -199.85238283}});
        affineMap.put("4B_R", new Double[][]{{1.00004366, 0.00013937, -202.55736767}, {-0.00168966, 0.99992723, -200.15867000}});
        affineMap.put("5B_R", new Double[][]{{1.00009880, 0.00051965, -190.22178433}, {0.00631799, 0.99943812, -200.21269567}});
        affineMap.put("6B_R", new Double[][]{{1.00056786, -0.00023757, -207.18805700}, {-0.00551326, 0.99990637, -197.87743525}});


        affineMap.put("7A", new Double[][]{{1.00193231, -0.00232934, 4.58292087}, {-0.00256728, 0.99660128, -194.05896920}});
        affineMap.put("7A_R", new Double[][]{{0.99986650, 0.00001233, -197.34682133}, {-0.00139555, 0.99991130, -200.16081630}});
        affineMap.put("8A", new Double[][]{{0.99996724, -0.00006594, 5.61006726}, {-0.00368236, 1.00041065, -192.14099750}});
        affineMap.put("8A_R", new Double[][]{{0.99992004, -0.00012491, -194.50511167}, {-0.00277463, 1.00038124, -200.69383200}});

        affineMap.put("7B", new Double[][]{{0.99986682, -0.00006134, 2.92200450}, {0.00119573, 0.99992134, -202.62304167}});
        affineMap.put("7B_R", new Double[][]{{0.99985548, 0.00002351, -197.46620967}, {0.00159396, 1.00001836, -200.00802000}});
        affineMap.put("8B", new Double[][]{{0.99992004, -0.00012491, -194.50511167}, {-0.00277463, 1.00038124, -200.69383200}});
        affineMap.put("8B_R", new Double[][]{{0.99989487, 0.00011195, -194.88008483}, {0.00318138, 0.99974777, -199.85238283}});

        ServiceUtil.loadOpencv();

        gdal.AllRegister();
        gdal.SetConfigOption("GDAL_FILENAME_IS_UTF8", "YES");
    }


    public static void main(String[] args) {
        AlignBlock cv213 = new AlignBlock();
        ServiceUtil.loadOpencv();
        String outPath = "F:\\satftp\\XMU\\21551803_SC_20220101_135827_00000_0001\\+_Y_ce_xiang_ji_zai_he_hui_fang_shu_ju\\20220101_044359\\20220101_044359_007\\20220101_044359_B02";
        String path = outPath + ".tif";

        MatVo rcMatVo = MatUtil.showDataMat(path, false);
        MatUtil.linearStretchWithData(rcMatVo, rcMatVo.getLineData(), 0.25, 255, 0.02, true);
        cv213.showImage("LineData1", rcMatVo.getLineData());

//        String path = "G:\\share\\xmu_dec\\XMU_2021_10_05_22_27_33_ZW_Img\\20211005_070829\\XMU_MSS1_20211005_222733_01_01_B05.tif";
//        
//        Dataset dataset =  gdal.Open(path, gdalconst.GA_ReadOnly);
//        Band band = dataset.GetRasterBand(1);
//         double buf[] = new double[50];
//         band.ReadRaster(0, 0, 50, 1, buf);
//         System.out.println(JacksonUtil.toJsonString(buf));

    }

    private Mat addMat(String bandKey) {
        Double[][] affineData = affineMap.get(bandKey);
        Mat ety = MatUtil.getMatByArray(ArrayUtils.transArray(affineData), CvType.CV_64F);
        log.info("bandKey{} ++>>{}", bandKey, ety.dump());
        return ety;
    }

    ;
    String IMAGE_PATH = "F:\\\\satftp\\\\XMU\\\\21551803_SC_20220101_135827_00000_0001\\\\+_Y_ce_xiang_ji_zai_he_hui_fang_shu_ju\\\\20220101_044359\\\\20220101_044359_007\\\\";
    String IMAGE_PATH_FMT = "F:\\ing\\%d\\";

    private void clearImages(int band) {
        IMAGE_PATH = String.format(IMAGE_PATH_FMT, band);
        File file = new File(IMAGE_PATH);
        if (!file.exists()) {
            file.mkdirs();
        }
        if (file.isDirectory()) {
            for (File img : file.listFiles()) {
                img.delete();
            }
        }
    }


    public double[][] start(int band, boolean isCameraA, MatVo srcMatVo, MatVo tarMatVo) {
        String bandKey = band + (isCameraA ? "A" : "B");
        runBandInfo = "BandInfo ## " + bandKey;
        clearImages(band);
        oDriver = gdal.GetDriverByName("GTiff");
        if (oDriver == null) {
            log.error(" GTiff驱动不可用！");
            return null;
        }
        List<Mat> imgMatList = new ArrayList<>();
        List<Mat> resampledMatList1 = new ArrayList<>(), resampledMatList2 = new ArrayList<>();

        boolean needResize = band > 6 ? true : false;
        if (needResize) {
            Mat reMat = new Mat();
            Imgproc.resize(srcMatVo.getMat(), reMat, new Size(srcMatVo.getMat().cols() / 2, srcMatVo.getMat().rows() / 2));
            srcMatVo.setMat(reMat);
//            srcMatVo.setPath(srcName.replaceAll(".tif", "re_.tif"));
            reCalcMatVo(srcMatVo);
        }
//        srcMatVo.getMatData()
        // 判断是全局拉伸就可以了还是需要分条带拉伸，阈值100
        MatUtil.linearStretchWithData(tarMatVo, tarMatVo.getLineData(), 0.25, 255, 0.02, true);
//        showImage("LineData1",tarMatVo.getLineData());

        MatUtil.linearStretchWithData(srcMatVo, srcMatVo.getLineData(), 0.25, 255, 0.02, true);
//        showImage("LineData2", srcMatVo.getLineData());

        boolean isStripeStretch = false;
        if (srcMatVo.getMax() - srcMatVo.getMin() > 100
                || tarMatVo.getMax() - tarMatVo.getMin() > 100) {
            log.info("{} 全局拉伸", runBandInfo);
            isStripeStretch = true;
        }
        // 制作查找匹配特征点
        KpsDetailInfo kpsDtlInfo = flannSurfAutoth(getMatByCalc(tarMatVo.getLineData()), getMatByCalc(srcMatVo.getLineData()));
        double sumX = 0.00, sumY = 0.00;
        for (int index = 0; index < kpsDtlInfo.getGoodMatchesList().size(); index++) {
            sumX += (kpsDtlInfo.getTarPointList().get(index).x - kpsDtlInfo.getSrcPointList().get(index).x);
            sumY += (kpsDtlInfo.getTarPointList().get(index).y - kpsDtlInfo.getSrcPointList().get(index).y);
        }
        int cenX = (int) (sumX / kpsDtlInfo.getGoodMatchesList().size()), cenY = (int) (sumY / kpsDtlInfo.getGoodMatchesList().size());
        log.info("{} cenX {} cenY {} ", runBandInfo, cenX, cenY);

        int min_height = tarMatVo.getMat().rows() < srcMatVo.getMat().rows() ? tarMatVo.getMat().rows() : srcMatVo.getMat().rows();
        int blocks = min_height / stripe_height;
        List<Mat> calcMatList1 = new ArrayList<>(), calcMatList2 = new ArrayList<>();
        List<Integer> pointSizeList1 = new ArrayList<>(), pointSizeList2 = new ArrayList<>();
        // 下面查找的都是线下变换后的数据
        for (int bIndex = 0; bIndex < blocks; bIndex++) {
            int gb_resample_start_y = bIndex * stripe_height - stripe_extension + cenY;
            int gb_resample_end_y = bIndex * stripe_height + stripe_height + stripe_extension + cenY;
            if (gb_resample_start_y < 0) {
                gb_resample_start_y = 0;
            }
            if (gb_resample_end_y > min_height) {
                gb_resample_end_y = min_height;
                // 有时会出现这种情况，如1000,2000，各加1500变成2500,3500，但图像为2200，所以3500超过2200，变为2200
                // 这样就会出现2500-2200这样的情况，从而导致打开图像失败
                if (gb_resample_start_y > gb_resample_end_y)
                    gb_resample_start_y = min_height - stripe_height - 2 * stripe_extension;
            }
            double[][] band_b = null;
            if (gb_resample_start_y != 0) {
                band_b = ArrayUtils.getArrayByRows(tarMatVo.getLineData(), gb_resample_start_y, gb_resample_end_y);
            } else {
                int bandH = stripe_height + 2 * stripe_extension;
//                band_b = new double [bandH][tarMatVo.getMat().cols()];
                int row_start = bandH + gb_resample_start_y - gb_resample_end_y;
//                band_b = getArrayByRows(band_b, 0,row_start);
                band_b = new double[row_start][tarMatVo.getMat().cols()];
                double[][] band_tmp = ArrayUtils.getArrayByRows(tarMatVo.getLineData(), gb_resample_start_y, gb_resample_end_y);
                band_b = ArrayUtils.mergeArray(band_b, band_tmp);
            }
            double[][] band_g = ArrayUtils.getArrayByRows(srcMatVo.getLineData(), bIndex * stripe_height, bIndex * stripe_height + stripe_height);
            // 将条带分成左右两块，重叠区域为200像素
            double[][] band_b_part1 = ArrayUtils.getArrayByCols(band_b, 0, (band_b[0].length / 2) + block_overlap);
            double[][] band_b_part2 = ArrayUtils.getArrayByCols(band_b, (band_b[0].length / 2 - block_overlap), band_b[0].length);
            double[][] band_g_part1 = ArrayUtils.getArrayByCols(band_g, 0, (band_g[0].length / 2));
            double[][] band_g_part2 = ArrayUtils.getArrayByCols(band_g, (band_g[0].length / 2), band_g[0].length);
//          showImage("band_b_part", band_b_part1,band_b_part2);
//          showImage("band_g_part",band_g_part1, band_g_part2);
            // resiz mat
            double[][] band_g_resample = ArrayUtils.getArrayByRows(srcMatVo.getMatData(), bIndex * stripe_height, bIndex * stripe_height + stripe_height);

            //#用于判断基准影像是否为空，对应于当基准影像的黑色部分超过条带高度时，会引发重采异常，导致多复制影像
            int rescount = ArrayUtils.countNonzero(band_g_resample);
            if (rescount / (band_g_resample.length * band_g_resample[0].length) < 0.2) {
                log.info("{} base image is empty. continue", runBandInfo);
                Mat addG = new Mat(new Size(stripe_height, tarMatVo.getMat().cols() / 2), CvType.CV_16U);
                Mat addB = new Mat(new Size(stripe_height, tarMatVo.getMat().cols() - tarMatVo.getMat().cols() / 2), CvType.CV_16U);
                resampledMatList1.add(addG);
                resampledMatList2.add(addB);
                imgMatList.add(new Mat(new Size(stripe_height, tarMatVo.getMat().cols()), CvType.CV_16U));
                continue;
            }
            // 拉升采样
            log.info("{} part 1:", runBandInfo);
            alignBandsTIFCloud(calcMatList1, pointSizeList1, isStripeStretch, band_g_part1, band_b_part1);
            log.info("{} part 2:", runBandInfo);
            alignBandsTIFCloud(calcMatList2, pointSizeList2, isStripeStretch, band_g_part2, band_b_part2);
        }
        // 清空linedata
        tarMatVo.setLineData(null);
        srcMatVo.setLineData(null);

        // 取匹配点最多的MAT，如果不满足10个，就直接替换掉预先设置的
        int index1 = getMaxPointIndex(pointSizeList1),
                index2 = getMaxPointIndex(pointSizeList2);
        if (pointSizeList1.get(index1) < 10) {
            calcMatList1.set(index1, addMat(bandKey));
        }
        if (pointSizeList2.get(index2) < 10) {
            calcMatList2.set(index2, addMat(bandKey + "_R"));
        }

        // 填补不同块的匹配点
        for (int bIndex = 0; bIndex < blocks; bIndex++) {
            if (pointSizeList1.get(bIndex) < 50) {
                calcMatList1.set(bIndex, calcMatList1.get(index1));
            }
            if (pointSizeList2.get(bIndex) < 50) {
                calcMatList2.set(bIndex, calcMatList2.get(index2));
            }
        }
//         calcMatList1.get(bIndex).get(0, 0)
        // 匹配点插值处理
        for (int bIndex = 0; bIndex < blocks; bIndex++) {
            if (calcMatList1.get(bIndex) == null) {
                log.error("11111111111111111");
            }
            if (Math.abs(calcMatList1.get(bIndex).get(0, 0)[0] - 1.0) > 0.05
                    || Math.abs(calcMatList1.get(bIndex).get(1, 1)[0] - 1.0) < 0.05) {
                calcMatList1.set(bIndex, addMat(bandKey));
            }
            if (Math.abs(calcMatList2.get(bIndex).get(0, 0)[0] - 1.0) > 0.05
                    || Math.abs(calcMatList2.get(bIndex).get(1, 1)[0] - 1.0) < 0.05) {
                calcMatList2.set(bIndex, addMat(bandKey + "_R"));
            }
        }
        // 非拉升特征点匹配计算
        for (int bIndex = 0; bIndex < blocks; bIndex++) {
            int gb_resample_start_y = bIndex * stripe_height - stripe_extension + cenY;
            int gb_resample_end_y = bIndex * stripe_height + stripe_height + stripe_extension + cenY;
            if (gb_resample_start_y < 0) {
                gb_resample_start_y = 0;
            }
            if (gb_resample_end_y > min_height) {
                gb_resample_end_y = min_height;
                // 有时会出现这种情况，如1000,2000，各加1500变成2500,3500，但图像为2200，所以3500超过2200，变为2200
                // 这样就会出现2500-2200这样的情况，从而导致打开图像失败
                if (gb_resample_start_y > gb_resample_end_y)
                    gb_resample_start_y = min_height - stripe_height - 2 * stripe_extension;
            }
            double[][] band_b = null;
            if (gb_resample_start_y != 0) {
                band_b = ArrayUtils.getArrayByRows(tarMatVo.getMatData(), gb_resample_start_y, gb_resample_end_y);
            } else {
                int bandH = stripe_height + 2 * stripe_extension;
//                 band_b = new double [bandH][tarMatVo.getMat().cols()];
                int row_start = bandH + gb_resample_start_y - gb_resample_end_y;
//                 band_b = getArrayByRows(band_b, 0,row_start);
                band_b = new double[row_start][tarMatVo.getMat().cols()];
                double[][] band_tmp = ArrayUtils.getArrayByRows(tarMatVo.getMatData(), gb_resample_start_y, gb_resample_end_y);
                band_b = ArrayUtils.mergeArray(band_b, band_tmp);
            }
            double[][] band_g = ArrayUtils.getArrayByRows(srcMatVo.getMatData(), bIndex * stripe_height, bIndex * stripe_height + stripe_height);

            // 将条带分成左右两块，重叠区域为200像素
            double[][] band_b_part1 = ArrayUtils.getArrayByCols(band_b, 0, (band_b[0].length / 2) + block_overlap);
            double[][] band_b_part2 = ArrayUtils.getArrayByCols(band_b, (band_b[0].length / 2 - block_overlap), band_b[0].length);
            double[][] band_g_part1 = ArrayUtils.getArrayByCols(band_g, 0, (band_g[0].length / 2));
            double[][] band_g_part2 = ArrayUtils.getArrayByCols(band_g, (band_g[0].length / 2), band_g[0].length);

//             showImage("band_b_part", band_b_part1,band_b_part2);
//             showImage("band_g_part",band_g_part1, band_g_part2);
            // 获取再拉升条带上的矩阵
            Mat affineMat1 = calcMatList1.get(bIndex), affRetMat1 = new Mat();
            Imgproc.warpAffine(getMatByArray(band_b_part1, CvType.CV_64F), affRetMat1, affineMat1, new Size(band_g_part1[0].length, band_g_part1.length));
            resampledMatList1.add(affRetMat1);

            Mat affineMat2 = calcMatList2.get(bIndex), affRetMat2 = new Mat();
            Imgproc.warpAffine(getMatByArray(band_b_part2, CvType.CV_64F), affRetMat2, affineMat2, new Size(band_g_part2[0].length, band_g_part2.length));
            resampledMatList2.add(affRetMat2);
        }
        // # 剩余部分处理，保证重采后的图与原图大小相同
        int subHeight = srcMatVo.getMat().rows() - stripe_height * blocks;
        if (subHeight < 0) {
            log.info("{} 补图。。。。", runBandInfo);
            Mat addG = new Mat(new Size(subHeight, srcMatVo.getMat().cols() / 2), CvType.CV_64F);
            Mat addB = new Mat(new Size(subHeight, srcMatVo.getMat().cols() - srcMatVo.getMat().cols() / 2), CvType.CV_64F);
            resampledMatList1.add(addG);
            resampledMatList2.add(addB);
            imgMatList.add(new Mat(new Size(subHeight, srcMatVo.getMat().cols()), CvType.CV_64F));
        }

        MatVo matVo = new MatVo();
        // 合并采样后的矩阵
        double[][] imgOut = addDataToArrayCols(MatUtil.getArrayByMat(resampledMatList1.get(0), matVo), MatUtil.getArrayByMat(resampledMatList2.get(0), matVo));
        for (int index = 1; index < resampledMatList1.size(); index++) {
            imgOut = addDataToArrayRows(imgOut, addDataToArrayCols(MatUtil.getArrayByMat(resampledMatList1.get(index), matVo), MatUtil.getArrayByMat(resampledMatList2.get(index), matVo)));
        }
        int w = tarMatVo.getMat().cols();
        imgOut = ArrayUtils.getArrayByRows(imgOut, SatGlobalConstant.CUT_HEIGHT, w + SatGlobalConstant.CUT_HEIGHT);
        if (!isDebug) {
            MatUtil.linearStretchWithData(matVo, imgOut, 0, 255, 0.02, false);
            double[][] outData = matVo.getLineData();
            showImage("result", getMatByArray(outData, CvType.CV_64F));
        }
        showTiff("imgOut", imgOut);
        return imgOut;
    }


    public void showTiff(String name, double[][]... imgOut) {
        String path = IMAGE_PATH + imageIndex + "__" + name + ".tif";
        int h = imgOut[0].length, w = imgOut[0][0].length, bands = imgOut.length;
        Dataset dataset = oDriver.Create(path, w, h, bands, gdalconst.GDT_Int16);
        for (int bandType = 0; bandType < bands; bandType++) {
            Band band = dataset.GetRasterBand(bandType + 1);// 波段 (色彩)
            for (int index = 0; index < h; index++) {
                band.WriteRaster(0, index, w, 1, imgOut[bandType][index]);
            }
        }
        dataset.delete();
    }


    private int getMaxPointIndex(List<Integer> list) {
        list.sort((a, b) -> b.compareTo(a.intValue()));
        Integer max = list.get(0);
        for (int i = 0; i < list.size(); i++) {
            if (max.equals(list.get(0))) {
                return i;
            }
        }
        return 0;
    }

    private void alignBandsTIFCloud(List<Mat> calcMatList, List<Integer> pointSizeList, boolean isStripeStretch, double[][] band_g_part1, double[][] band_b_part1) {
        KpsDetailInfo kspInfo = null;
        if (isStripeStretch) {
            kspInfo = alignRobust2BandsTIFWithStretchCloud(band_b_part1, band_g_part1);
        } else {
            kspInfo = alignRobust2BandsTIFCloud(band_b_part1, band_g_part1);
        }
        pointSizeList.add(kspInfo.getTarPointList().size());
        if (kspInfo.getTarPointList().size() >= 10) {
            int p1Size = kspInfo.getSrcPointList().size(), p2Size = kspInfo.getTarPointList().size();
            MatOfPoint t1Mat = new MatOfPoint(kspInfo.getSrcPointList().stream().toArray(str -> new Point[p1Size])),
                    t2Mat = new MatOfPoint(kspInfo.getTarPointList().stream().toArray(str -> new Point[p2Size]));
            calcMatList.add(Calib3d.estimateAffine2D(t2Mat, t1Mat));
        } else {
            calcMatList.add(new MatOfPoint(new Point(0.00, 0.00)));
        }
    }

    private KpsDetailInfo alignRobust2BandsTIFCloud(double[][] band_b, double[][] band_g) {
        Mat mat1 = getMatByArray(band_g, CvType.CV_8U), mat2 = getMatByArray(band_b, CvType.CV_8U);
        return flannSurfAutoth(mat1, mat2);
    }

    private KpsDetailInfo alignRobust2BandsTIFWithStretchCloud(double[][] band_b, double[][] band_g) {
        // G 基础图
        MatUtil.linearStretchWithDataIng(null, band_g, 1, 255, 0.02, false);
        MatUtil.linearStretchWithDataIng(null, band_b, 1, 255, 0.02, false);
        Mat mat1 = getMatByArray(band_g, CvType.CV_8U), mat2 = getMatByArray(band_b, CvType.CV_8U);
        return flannSurfAutoth(mat1, mat2);
    }


    private KpsDetailInfo flannSurfAutoth(Mat tarMat, Mat srcMat) {
        int surf_th = 1500, surf_th_d = 250, kps_min = 3, kps_max = 10000;
        KpsInfo tarKps = getProperSiftKps(tarMat, surf_th, surf_th_d, kps_min, kps_max);
        KpsInfo srcKps = getProperSiftKps(srcMat, surf_th, surf_th_d, kps_min, kps_max);
        KpsDetailInfo kpsDtl = new KpsDetailInfo();
        List<KeyPoint> tarPointList = tarKps.getKeyPoint().toList();
        List<KeyPoint> srcPointList = srcKps.getKeyPoint().toList();

        if (tarPointList.size() < 3 || srcPointList.size() < 3) {
            showImage("error kps", srcMat, srcMat);
            return kpsDtl;
        }

        List<MatOfDMatch> matches = new LinkedList<>();
        DescriptorMatcher descriptorMatcher = DescriptorMatcher.create(DescriptorMatcher.FLANNBASED);
        descriptorMatcher.knnMatch(srcKps.getDescriptors(), tarKps.getDescriptors(), matches, 2);
        log.info("{} 寻找最佳匹配,计算匹配结果", runBandInfo);

        for (MatOfDMatch match : matches) {
            DMatch[] dmatcharray = match.toArray();
            DMatch m1 = dmatcharray[0];
            DMatch m2 = dmatcharray[1];
            if (m1.distance <= m2.distance * 0.5) {
                kpsDtl.getGoodMatchesList().add(m1);
                kpsDtl.getSrcPointList().add(srcPointList.get(m1.queryIdx).pt);
                kpsDtl.getTarPointList().add(tarPointList.get(m1.trainIdx).pt);
            }
        }

        MatOfDMatch goodMatches = new MatOfDMatch();
        goodMatches.fromList(kpsDtl.getGoodMatchesList());

        Mat matchOutput = new Mat(tarMat.rows() * 2, tarMat.cols() * 2, CvType.CV_16U);
        Features2d.drawMatches(srcMat, srcKps.getKeyPoint(), tarMat, tarKps.getKeyPoint(), goodMatches, matchOutput, new Scalar(0, 255, 0), new Scalar(255, 0, 0), new MatOfByte(), 2);
        showImage("drawMatches", matchOutput);
        return kpsDtl;
    }


    private KpsInfo getProperSiftKps(Mat mat, int surf_th, int surf_th_d, int kps_min, int kps_max) {
        // 即当detector 又当Detector
        SIFT sift = SIFT.create(surf_th);
        MatOfKeyPoint keyPoint = new MatOfKeyPoint();
        Mat descriptors = new Mat(), mark = new Mat();
        sift.detectAndCompute(mat, mark, keyPoint, descriptors);
        log.info("{} 图像特征描述矩阵大小{}，特征向量个数：{}，维数：{}", runBandInfo, descriptors.size(), descriptors.rows(), descriptors.cols());
//        if(keyPoint.total() > kps_max) {
//            return getProperSiftKps(mat, surf_th+surf_th_d, surf_th_d, kps_min, kps_max);
//        }else if(keyPoint.total() < kps_min) {
//            surf_th -= surf_th_d;
//            if(surf_th < surf_th_d) {
//                return getProperSiftKps(mat, surf_th_d, surf_th_d, kps_min, kps_max);
//            }
//            return getProperSiftKps(mat, surf_th, surf_th_d, kps_min, kps_max);
//        }
        return new KpsInfo(keyPoint, descriptors);
    }


    private void showImage(String name, double[][]... datas) {
        for (double[][] data : datas) {
            Mat reMat = getMatByArray(data, CvType.CV_64F);
            showImage(name, reMat);
        }
    }

    private void showImage(String name, Mat... mats) {
        if (true) {
            for (Mat mat : mats) {
                imageIndex++;
                Imgcodecs.imwrite(IMAGE_PATH + imageIndex + "__" + name + ".jpg", mat);
            }
        }
    }

    private Mat getMatByCalc(double[][] data) {
        int h = data.length, w = data[0].length;
        int sh = h / 2 - win_h / 2, eh = h / 2 + win_h / 2,
                sw = w / 2 - win_w / 2, ew = w / 2 + win_w / 2;
        int calcH = sh < 0 ? h + sh : sh, calcW = sw < 0 ? win_w + sw : sw;
        eh = eh > h ? h : eh;
        Mat reMat = new Mat(eh - calcH, ew - sw, CvType.CV_8U);
        int aYi = 0, aXi = 0;
        for (int yIndex = calcH; yIndex < eh; yIndex++) {
            aXi = 0;
            for (int xIndex = calcW; xIndex < ew; xIndex++) {
                reMat.put(aYi, aXi, data[yIndex][xIndex]);
                aXi++;
            }
            aYi++;
        }
        return reMat;
    }

    public Mat getMatByArray(double[][] data, int type) {
        int h = data.length, w = data[0].length;
        Mat reMat = new Mat(h, w, type);
        for (int yIndex = 0; yIndex < h; yIndex++) {
            reMat.put(yIndex, 0, data[yIndex]);
        }
        return reMat;
    }


    private double[][] addDataToArrayRows(double[][] src, double[][] tar) {
        if (src[0].length != tar[0].length) {
            log.info("addDataToArrayCols length 出现问题 {}  ！= {}", src.length, tar.length);
            return null;
        }
        int length = src.length + tar.length;
        double[][] ret = new double[length][src.length];
        for (int index = 0; index < src.length; index++) {
            ret[index] = src[index];
        }
        for (int index = 0; index < tar.length; index++) {
            ret[index + src.length] = tar[index];
        }
        return ret;
    }

    private double[][] addDataToArrayCols(double[][] src, double[][] tar) {
        if (src.length != tar.length) {
            log.info("addDataToArrayRows length 出现问题 {}  ！= {}", src.length, tar.length);
            return null;
        }
        int length = src[0].length + tar[0].length;
        double[][] ret = new double[src.length][length];
        for (int index = 0; index < src.length; index++) {
            double[] data = new double[length];
            System.arraycopy(src[index], 0, data, 0, src[0].length);
            System.arraycopy(tar[index], 0, data, src[0].length, tar[0].length);
            ret[index] = data;
        }
        return ret;
    }


    private void reCalcMatVo(MatVo matVo) {
        Mat reMat = matVo.getMat();
        TimeInterval timer = DateUtil.timer();
        double[][] retArray = new double[reMat.rows()][reMat.cols()],
                lineArray = new double[reMat.rows()][reMat.cols()];
        for (int yIndex = 0; yIndex < reMat.rows(); yIndex++) {
            double[] vals = retArray[yIndex], cpBuf = vals.clone();
            reMat.get(yIndex, 0, vals);
            System.arraycopy(vals, 0, cpBuf, 0, lineArray[yIndex].length);
            for (int xIndex = 0; xIndex < reMat.cols(); xIndex++) {
                double val = vals[xIndex];
                if (val > matVo.getMax()) {
                    matVo.setMax(val);
                } else if (val < matVo.getMin()) {
                    matVo.setMin(val);
                }
            }
            lineArray[yIndex] = cpBuf;
        }
        matVo.setLineData(lineArray);
        matVo.setMatData(retArray);
        log.info("reCalcMatVo max{},min{}", matVo.getMax(), matVo.getMin());
        log.info("getMatArray finsh,耗时 {}ms....", timer.interval());
    }

    public double[][] startHandle(int band, boolean isCameraA, double[][] band2Array, double[][] otherArray) {
        imageIndex = 100 * band;
        log.info("band2Array {}X{} otherArray {}X{}", band2Array.length, band2Array[0].length, otherArray.length, otherArray[0].length);
        MatVo srcMatVo = MatUtil.getMatVo(band2Array);
        MatVo tarMatVo = MatUtil.getMatVo(otherArray);
        return start(band, isCameraA, srcMatVo, tarMatVo);
    }

    public double[][] startHandle(int band, boolean isCameraA, String band2Path, String otherPath) {
        imageIndex = 100 * band;
        log.info("startHandle band2Path{},otherPath{}", band2Path, otherPath);
        MatVo srcMatVo = MatUtil.showDataMat(band2Path, true);
        MatVo tarMatVo = MatUtil.showDataMat(otherPath, true);
        return start(band, isCameraA, srcMatVo, tarMatVo);
    }

}
