package com.ht.cloud.model.bo;

import lombok.Data;
import lombok.NoArgsConstructor;
import org.gdal.gdal.Dataset;

import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
public class BandDataInfo {

    private StringBuffer content = new StringBuffer();

    private Integer row = 0;

    private Integer startRow = 0;

    private boolean isStart = false;

    private boolean isComplete = false;

    private Integer band = 0;

    private Integer imageCount = 1;

    private Integer startCacheRow = 0;

    private Dataset dataset;

    private BandDataInfo copyBandData;

    private CameraData cameraData;

    private BandTiffInfo tiffInfo;

//    private BandDataInfo oldBandData;

    private boolean isAdd = false;

    private List<double[]> dataList = null;

    private List<String> hexDataList = new ArrayList<>();

//    private double[][] dataArray = null;

    public Integer getBandRow() {
        return content.length() / (tiffInfo.getWidth() * 4);
    }

    public void appendContent(String content) {
        if (isStart) {
            this.content.append(content);
            return;
        }
        addRow();
        if (row >= startRow) {
            isStart = true;
            row = -1;
            this.content.append(content);
        }
    }

    public void addRow() {
        row++;
    }

    public String getBandContent() {
        int calcWidth = tiffInfo.getWidth() * 4;
        String bandContent = content.substring(0, calcWidth);
        content.delete(0, calcWidth);
        row++;
        if (null != copyBandData) {
            copyBandData.setRow(copyBandData.getRow() + 1);
        }
        return bandContent;
    }

    public void setTiffInfo(BandTiffInfo tiffInfo) {
        this.tiffInfo = tiffInfo;
        this.startCacheRow = tiffInfo.getHeight() - tiffInfo.getRepeatHeight();
        dataList = new ArrayList<>(tiffInfo.getHeight());
//        dataArray =  new double[tiffInfo.getHeight()][tiffInfo.getWidth()];
    }

    public void clearDataset() {
        if (dataset != null) {
            dataset.delete();
            dataset = null;
        }
    }

    public void clearList() {
        dataList = null;
    }

    public BandDataInfo(Integer band) {
        super();
        this.band = band;
    }

    public BandDataInfo newTiff() {
        copyBandData = new BandDataInfo(this.band);
        copyBandData.setRow(0);
        copyBandData.setStart(true);
        copyBandData.setImageCount(this.imageCount + 1);
        copyBandData.setTiffInfo(new BandTiffInfo(tiffInfo.getWidth(), tiffInfo.getHeight(), tiffInfo.getRepeatHeight()));
        copyBandData.getTiffInfo().setWidth(tiffInfo.getWidth());
        return copyBandData;
    }

    @Override
    public String toString() {
        return "BandDataInfo [row=" + row + ", startRow=" + startRow + ", isStart=" + isStart + ", isComplete="
                + isComplete + ", band=" + band + ", imageCount=" + imageCount + ", startCacheRow=" + startCacheRow
                + ", dataset=" + dataset + ", tiffInfo=" + tiffInfo + "]";
    }

}
