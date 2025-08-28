package com.ht.cloud.model.bo;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.File;

@Data
@NoArgsConstructor
public class BandTiffInfo {

    private String tiffName;

    private String outPath;

    private String folder;

    private String subFolder;

    private Integer width;

    private Integer height;

    private Integer repeatHeight;

    public BandTiffInfo(Integer width, Integer height, Integer repeatHeight) {
        super();
        this.width = width;
        this.height = height;
        this.repeatHeight = repeatHeight;
    }

    public String getPath() {
        return this.outPath.concat(File.separator).concat(this.folder).concat(File.separator).concat(this.subFolder).concat(File.separator);
    }

    public String getTiffPath() {
        return this.getPath().concat(this.getTiffName());
    }

    public String getEmptyPath() {
        return this.getPath().concat(subFolder);
    }

    public String getPathX() {
        return getEmptyPath().concat("_VIS_L1A.tif");
    }

    public String getPathS() {
        return getEmptyPath().concat("_NIR_L1A.tif");
    }

    @Override
    public String toString() {
        return "BandTiffInfo [tiffName=" + tiffName + ", outPath=" + outPath + ", folder=" + folder + ", subFolder="
                + subFolder + ", width=" + width + ", height=" + height + ", repeatHeight=" + repeatHeight + "]";
    }

}
