package com.ht.cloud.model.bo;

import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Transient;

@Data
@NoArgsConstructor
public class AssistXmlData {

    @Transient
    private String xmlName;

    private String taskID;
    private String satellite;
    private String orbitalAltitude;
    private String receiveStation;
    private String sensor = "CMOS";
    private String frameIndexofTask;
    private String productID;
    private String imageName;
    private String timeType = "UTC";
    private String imagingTime;
    private String produceTime;
    private String productLevel = "L1A";
    private String productType = "GEOTIFF";
    private String dataBits;
    private String bands;
    private String imageGSD;
    private String widthInPixels;
    private String heightInPixels;
    private String wavelength;
    private String FWHM;
    private String satellitePositionMode;
    private String satelliteX;
    private String satelliteY;
    private String satelliteZ;
    private String satelliteVelX;
    private String satelliteVelY;
    private String satelliteVelZ;
    private String satelliteLat;
    private String satelliteLon;
    private String satelliteAlt;
    private String orbitalElements;
    private String semimajorAxis;
    private String eccentricity;
    private String inclination;
    private String RAAN;
    private String argumentofPeriapsis;
    private String meanAnomaly;
    private String positioningStatus;
    private String attitudeType1;
    private String roll;
    private String pitch;
    private String yaw;
    private String attitudeType2;
    private String starSensor;
    private String Q4;
    private String Q1;
    private String Q2;
    private String Q3;
    private String SolarAzimuth;
    private String SolarElevation;
    private String SatelliteAzimuth;
    private String SatelliteElevation;
    private String CenterLatitude;
    private String CenterLongitude;
    private String UpperLeftLatitude;
    private String UpperLeftLongitude;
    private String UpperRightLatitude;
    private String UpperRightLongitude;
    private String LowerRightLatitude;
    private String LowerRightLongitude;
    private String LowerLeftLatitude;
    private String LowerLeftLongitude;
    private String CloudPercent = "0";

    public void initXmu() {
        this.satellite = "XMU1";
        this.orbitalAltitude = "499.70";
        this.timeType = "UTC";
        this.productLevel = "L1A";
        this.productType = "GEOTIFF";
        this.dataBits = "12";
        this.bands = "B01, B02, B03, B04, B05, B06, B07, B08";
        this.imageGSD = "20.0, 20.0, 20.0, 20.0, 20.0, 20.0, 40.0, 40.0";
        this.widthInPixels = "5056, 5056, 5056, 5056, 5056, 5056, 2528, 2528";
        this.heightInPixels = "5056, 5056, 5056, 5056, 5056, 5056, 2528, 2528";
        this.wavelength = "450, 490, 570, 625, 680, 710, 745, 865";
        this.FWHM = "30, 30, 30, 30, 20, 18, 25, 50";
        this.satellitePositionMode = "GNSS";
        this.positioningStatus = "normal positioning";
        this.attitudeType1 = "Euler Angle private";
        this.attitudeType2 = "Quater";
        this.orbitalElements = "Mean";
    }

    public void initMd() {
        this.satellite = "MD";
        this.orbitalAltitude = "499.70";
        this.timeType = "UTC";
        this.productLevel = "L1A";
        this.productType = "GEOTIFF";
        this.dataBits = "12";
        this.bands = "B01, B02, B03, B04, B05, B06, B07, B08";
        this.imageGSD = "20.0, 20.0, 20.0, 20.0, 20.0, 20.0, 40.0, 40.0";
        this.widthInPixels = "5056, 5056, 5056, 5056, 5056, 5056, 2528, 2528";
        this.heightInPixels = "5056, 5056, 5056, 5056, 5056, 5056, 2528, 2528";
        this.wavelength = "450, 490, 570, 625, 680, 710, 745, 865";
        this.FWHM = "30, 30, 30, 30, 20, 18, 25, 50";
        this.satellitePositionMode = "GNSS";
        this.positioningStatus = "normal positioning";
        this.attitudeType1 = "Euler Angle private";
        this.attitudeType2 = "Quater";
        this.orbitalElements = "Mean";
    }

}
