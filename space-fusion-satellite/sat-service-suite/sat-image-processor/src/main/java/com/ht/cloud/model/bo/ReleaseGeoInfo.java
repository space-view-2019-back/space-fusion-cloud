package com.ht.cloud.model.bo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ReleaseGeoInfo {

    private Long satelliteId;

    private String releasePath;

    private String releaseFile;

    private String absolutePath;

}
