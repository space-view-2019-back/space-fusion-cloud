package com.ht.cloud.handle.thread;

import cn.hutool.core.date.TimeInterval;
import com.ht.cloud.factory.CachedThreadPoolSingleton;
import com.ht.cloud.handle.thread.factory.BlockingQueueThreadPool;
import com.ht.cloud.model.bo.BandDataInfo;
import com.ht.cloud.model.bo.BandTiffInfo;
import com.ht.cloud.model.bo.ImageConfig;
import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.model.enums.RadixEnum;
import com.ht.cloud.util.ArrayUtils;
import com.ht.cloud.util.FileUtils;
import com.ht.cloud.util.MatUtil;
import com.ht.cloud.utils.CalculateUtil;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.gdal.gdal.Band;
import org.gdal.gdal.Dataset;
import org.gdal.gdal.Driver;
import org.gdal.gdal.gdal;
import org.gdal.gdalconst.gdalconst;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferUShort;
import java.io.ByteArrayInputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.regex.Matcher;

@Slf4j
@NoArgsConstructor
public class Hn1ImageThread extends Thread {

    private BandDataInfo bandDataInfo;

    private ImageConfig imageConfig;

    private BSatellite satellite;

    private int random = 0, TRANS_DATA_LENGTH = 1024;

    public Hn1ImageThread(BandDataInfo bandDataInfo, ImageConfig imageConfig, BSatellite satellite, int random) {
        super();
        this.bandDataInfo = bandDataInfo;
        this.imageConfig = imageConfig;
        this.satellite = satellite;
        this.random = random;
    }

    private String XOR_KEY = "AABBCCDDEE445566", IMAGE_DATA_START = "0000000C", IMAGE_DATA_END = "FFD9";

    @Override
    public void run() {
        TimeInterval timer = DateUtil.timer();
        gdal.AllRegister();
        gdal.SetConfigOption("GDAL_FILENAME_IS_UTF8", "YES");
        Driver oDriver = gdal.GetDriverByName("GTiff");
        if (oDriver == null) {
            log.error(" GTiff驱动不可用！");
            return;
        }
        Dataset dataset = getDataset(oDriver, bandDataInfo);
        Band band = dataset.GetRasterBand(1);// 波段 (色彩)
        for (String hexData : bandDataInfo.getHexDataList()) {
            Matcher matcher = RegexUtil.getMatcher(IMAGE_DATA_START, hexData);
            List<Integer> posList = new ArrayList<>();
            while (matcher.find()) {
                posList.add(matcher.start());
            }
            short[][] pushImageData = new short[512][imageConfig.getWidth()];
            CountDownLatch count = new CountDownLatch(posList.size());
            for (int index = 0; index < posList.size(); index++) {
                int startIndex = posList.get(index),
                        endIndex = (index + 1) >= posList.size() ? hexData.length() : posList.get(index + 1),
                        pushIndex = imageConfig.getWidth() - TRANS_DATA_LENGTH * index;
                CachedThreadPoolSingleton.getInstance().execute(() -> {
                    String imageData = hexData.substring(startIndex, endIndex);
                    if (IMAGE_DATA_END.equals(imageData.substring(imageData.length() - IMAGE_DATA_END.length()))) {
                        /*去除头部和尾部进行异或加解密*/
                        // log.info("{}###index {} length ===>> {} ",index,startIndex,imageData.length());
                        imageData = imageData.substring(IMAGE_DATA_START.length(), imageData.length() - IMAGE_DATA_END.length());
                        imageData = CalculateUtil.xor(imageData, RadixEnum.HEX, XOR_KEY, RadixEnum.HEX, RadixEnum.HEX);
                        imageData = IMAGE_DATA_START.concat(imageData).concat(IMAGE_DATA_END);
                        byte[] dataByte = HexUtil.hexToBytes(imageData);
                        short[] curData = null;
                        try {
                            BufferedImage readImage = ImageIO.read(new ByteArrayInputStream(dataByte));
                            curData = ((DataBufferUShort) readImage.getData().getDataBuffer()).getData();
                        } catch (Exception e) {
                            log.info(e.getMessage(), e);
                            curData = new short[512 * 1024];
                        }
                        // 左右翻转，并放入数组
                        ArrayUtils.pushFlipData(pushImageData,
                                ArrayUtils.splitData(curData, TRANS_DATA_LENGTH), pushIndex);
                    }
                    count.countDown();
                });
            }
            try {
                count.await();
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
            generateTiff(band, pushImageData, bandDataInfo);
        }
        band.delete();
        dataset.delete();
        oDriver.delete();
        log.info("TIFF图片生成完成=>>{},耗时{}S", bandDataInfo.getTiffInfo().getTiffPath(), timer.intervalSecond());

        BlockingQueueThreadPool.getBlock1().execute(() -> {
            MatUtil.generateQuickView(bandDataInfo.getTiffInfo().getTiffPath(),
                    bandDataInfo.getTiffInfo().getPath().concat(bandDataInfo.getTiffInfo().getSubFolder())
                    , 5120, 1024);
        });
    }

    private void generateTiff(Band band, short[][] pushImageData, BandDataInfo bandDataInfo) {
        int totalIndex = pushImageData.length;
        for (int index = 0; index < totalIndex; index++) {
            // 参数说明： 起始x 起始y x数量(行) y数量(列) 数据类型 数组
            band.WriteRaster(0, bandDataInfo.getRow(), bandDataInfo.getTiffInfo().getWidth(), 1, pushImageData[index]);
            bandDataInfo.addRow();
        }
    }

    private String getCurFolder() {
        return "0002";
    }

    private Dataset getDataset(Driver oDriver, BandDataInfo bandDataInfo) {
        Dataset dataset = null;
        if (!bandDataInfo.isAdd()) {
            BandTiffInfo tiffInfo = bandDataInfo.getTiffInfo();
            tiffInfo.setOutPath(imageConfig.getOutPath());
            tiffInfo.setFolder(getCurFolder());
            String tiffName = String.format(imageConfig.getTiffNameFormat(), satellite.getEnName(),
                    bandDataInfo.getImageCount(), random);
            bandDataInfo.getTiffInfo().setTiffName(tiffName);
            tiffInfo.setSubFolder(tiffName.substring(0, 8));
            FileUtils.checkFolder(bandDataInfo.getTiffInfo().getPath());
            bandDataInfo.setAdd(true);
            log.info("开始生成图片  ==>>  {}", bandDataInfo.getTiffInfo().getTiffPath());
            dataset = oDriver.Create(bandDataInfo.getTiffInfo().getTiffPath(), bandDataInfo.getTiffInfo().getWidth(),
                    bandDataInfo.getTiffInfo().getHeight(), 1, gdalconst.GDT_Int16);
            bandDataInfo.setDataset(dataset);
        } else {
            dataset = bandDataInfo.getDataset();
        }
        return dataset;
    }

}
