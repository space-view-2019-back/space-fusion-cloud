package com.ht.cloud.handle.thread;

import cn.hutool.core.date.TimeInterval;
import com.ht.cloud.factory.CachedThreadPoolSingleton;
import com.ht.cloud.handle.thread.factory.BlockingQueueThreadPool;
import com.ht.cloud.model.bo.BandDataInfo;
import com.ht.cloud.model.bo.BandTiffInfo;
import com.ht.cloud.model.bo.ImageConfig;
import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.util.ArrayUtils;
import com.ht.cloud.util.FileUtils;
import com.ht.cloud.util.MatUtil;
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
import java.util.concurrent.CountDownLatch;

@Slf4j
@NoArgsConstructor
public class Hn2ImageThread extends Thread {

    private BandDataInfo bandDataInfo;

    private ImageConfig imageConfig;

    private BSatellite satellite;

    private int random = 0, TRANS_DATA_LENGTH = 3960;

    public Hn2ImageThread(BandDataInfo bandDataInfo, ImageConfig imageConfig, BSatellite satellite, int random) {
        super();
        this.bandDataInfo = bandDataInfo;
        this.imageConfig = imageConfig;
        this.satellite = satellite;
        this.random = random;
    }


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
        int totalSize = bandDataInfo.getHexDataList().size();
        short[][] pushImageData = new short[imageConfig.getWidth()][imageConfig.getWidth()];
        CountDownLatch count = new CountDownLatch(totalSize);
        for (int index = 0; index < totalSize; index++) {
            int pushIndex = TRANS_DATA_LENGTH * index;
            String imageData = bandDataInfo.getHexDataList().get(index);
            CachedThreadPoolSingleton.getInstance().execute(() -> {
                byte[] dataByte = HexUtil.hexToBytes(imageData);
                short[] curData = null;
                try {
                    BufferedImage readImage = ImageIO.read(new ByteArrayInputStream(dataByte));
                    curData = ((DataBufferUShort) readImage.getData().getDataBuffer()).getData();
                } catch (Exception e) {
                    log.info(e.getMessage(), e);
                    curData = new short[512 * 1024];
                }
                // 左右翻转，按列入数组
                ArrayUtils.pushRowFlipData(pushImageData, ArrayUtils.splitData(curData, TRANS_DATA_LENGTH), pushIndex);
                count.countDown();
            });
        }
        try {
            count.await();
        } catch (InterruptedException e) {
            e.printStackTrace();
        }
        generateTiff(band, pushImageData, bandDataInfo);
        band.delete();
        dataset.delete();
        oDriver.delete();
        log.info("TIFF图片生成完成=>>{},耗时{}S", bandDataInfo.getTiffInfo().getTiffPath(), timer.intervalSecond());
        BlockingQueueThreadPool.getBlock1().execute(() -> {
            MatUtil.generateQuickViewSingle(bandDataInfo.getTiffInfo().getTiffPath(),
                    bandDataInfo.getTiffInfo().getPath().concat(bandDataInfo.getTiffInfo().getSubFolder())
                    , imageConfig.getWidth() / 5, imageConfig.getWidth() / 5);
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
        return "0003";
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
