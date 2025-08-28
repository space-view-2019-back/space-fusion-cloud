package com.ht.cloud.util;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.opencv.core.Mat;
import org.opencv.core.MatOfKeyPoint;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class KpsInfo {

    private MatOfKeyPoint keyPoint;

    private Mat descriptors;

}
