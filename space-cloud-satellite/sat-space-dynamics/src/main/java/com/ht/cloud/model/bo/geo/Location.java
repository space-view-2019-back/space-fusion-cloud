package com.ht.cloud.model.bo.geo;

import lombok.Data;
import org.orekit.bodies.GeodeticPoint;

/**
 * @program: sat-manager-cloud
 * @description: 点
 * @author: JiachengLai
 * @create: 2022-04-22
 **/

@Data
public class Location {

    /**
     * latitude/longitude unit type
     */
    private boolean isRad;

    /**
     * longitude of the point (°)
     */
    private double longitude;

    /**
     * latitude of the point (°)
     */
    private double latitude;

    /**
     * altitude of the point (m)
     */
    private double altitude;

    public Location(GeodeticPoint geodeticPoint) {
        // 将GeodeticPoint中的纬度和经度从弧度转换为度
        double latitudeInDegrees = Math.toDegrees(geodeticPoint.getLatitude());
        double longitudeInDegrees = Math.toDegrees(geodeticPoint.getLongitude());

        this.isRad = false;
        this.longitude = longitudeInDegrees;
        this.latitude = latitudeInDegrees;
        this.altitude = geodeticPoint.getAltitude();
    }

    public Location(double longitude, double latitude) {
        this.isRad = false;
        this.longitude = longitude;
        this.latitude = latitude;
    }

    public Location(boolean isRad, double longitude, double latitude, double altitude) {
        this.isRad = isRad;
        this.altitude = altitude;
        if (isRad) {
            /* when the unit is rad */
            this.latitude = Math.toDegrees(latitude);
            this.longitude = Math.toDegrees(longitude);
            return;
        }
        /* when the unit is deg */
        this.latitude = latitude;
        this.longitude = longitude;
    }

    public GeodeticPoint getGeodeticPoint() {
        return new GeodeticPoint(Math.toRadians(this.latitude), Math.toRadians(this.longitude), this.altitude);
    }
}
