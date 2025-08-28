package com.ht.cloud.utils.geojson;

import org.geotools.api.feature.simple.SimpleFeature;
import org.geotools.api.feature.simple.SimpleFeatureType;
import org.geotools.api.referencing.FactoryException;
import org.geotools.api.referencing.crs.CoordinateReferenceSystem;
import org.geotools.feature.simple.SimpleFeatureBuilder;
import org.geotools.feature.simple.SimpleFeatureTypeBuilder;
import org.geotools.geojson.feature.FeatureJSON;
import org.geotools.referencing.CRS;
import org.locationtech.jts.geom.Geometry;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.Polygon;

import java.io.IOException;
import java.io.StringReader;
import java.io.StringWriter;
import java.util.List;

/**
 * @program: sat-manager-cloud
 * @description:
 * @author: JiachengLai
 * @create: 2024-02-20
 **/
public class GeoToolsUtil {
    /**
     * 从GeoJSON字符串读取并解析Feature。
     * 该方法使用GeoTools库中的FeatureJSON类来解析GeoJSON格式的字符串，
     * 并将其转换为Feature对象。
     *
     * @param geoJsonString GeoJSON格式的字符串
     * @return 解析得到的Feature对象
     * @throws IOException 如果读取或解析GeoJSON字符串时发生错误
     */
    public static SimpleFeature readFeature(String geoJsonString) throws IOException {
        return new FeatureJSON().readFeature(new StringReader(geoJsonString));
    }

    /**
     * 从GeoJSON字符串中读取唯一的多边形。
     * <p>
     * 此方法解析一个GeoJSON字符串，尝试从中提取第一个地理特征，并将其转换为Polygon对象。
     * 如果成功找到多边形，则返回该多边形；如果没有找到或者特征不是多边形，返回null。
     *
     * @param geoJsonString 待解析的GeoJSON字符串
     * @return 如果存在且唯一，返回Polygon对象；否则返回null。
     * @throws IOException 如果读取或解析GeoJSON字符串时出现错误。
     */
    public static Polygon readUniquePolygon(String geoJsonString) throws IOException {
        // 将GeoJSON字符串转换为Feature对象
        SimpleFeature simpleFeature = readFeature(geoJsonString);

        // 获取SimpleFeature的默认几何对象
        Object geometry = simpleFeature.getDefaultGeometry();

        // 检查几何对象是否为Polygon类型
        if (geometry instanceof Polygon polygon) {
            return polygon; // 如果是，返回Polygon对象
        }

        // 如果不是Polygon类型，返回null
        return null;
    }

    /**
     * 使用 GeoTools 将给定的 Geometry 对象转换为可以被 Leaflet 加载的 feature GeoJSON 字符串。
     *
     * @param geometry 要转换的 Geometry 对象
     * @return 转换后的 feature GeoJSON 字符串，如果转换过程中出现错误，则返回 null
     */
    public static String toFeatureGeoJson(Geometry geometry) {
        try {
            // 创建一个简单特征类型构建器，并设置名称和几何属性类型
            SimpleFeatureTypeBuilder typeBuilder = new SimpleFeatureTypeBuilder();
            typeBuilder.setName("Location");
            if (geometry.getSRID() != 0) {
                try {
                    // 从 SRID 创建 CoordinateReferenceSystem
                    CoordinateReferenceSystem crs = CRS.decode("EPSG:" + geometry.getSRID());
                    typeBuilder.setCRS(crs); // 设置坐标参考系统
                } catch (FactoryException e) {
                    e.printStackTrace(); // 处理可能的 CRS 解码错误
                    return null;
                }
            }
            typeBuilder.add("location", geometry.getClass());

            // 创建简单特征类型
            SimpleFeatureType type = typeBuilder.buildFeatureType();

            // 使用 SimpleFeatureBuilder 根据简单特征类型和几何对象创建特征
            SimpleFeatureBuilder featureBuilder = new SimpleFeatureBuilder(type);
            featureBuilder.add(geometry);
            SimpleFeature feature = featureBuilder.buildFeature(null);

            // 使用 FeatureJSON 将 feature 转换为 GeoJSON
            FeatureJSON fjson = new FeatureJSON();
            StringWriter writer = new StringWriter();
            fjson.writeFeature(feature, writer);

            return writer.toString();
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    /**
     * 将多个时刻的FOV几何对象合并为一个总的几何对象。
     *
     * @param fovGeometries 表示各个时刻FOV的几何对象列表
     * @return 合并后的总几何对象，表示整个时间段内的FOV覆盖区域
     */
    public static Geometry union(List<Geometry> fovGeometries) {
        GeometryFactory geometryFactory = new GeometryFactory();
        // 初始化一个空的几何对象作为合并的基础
        Geometry combinedGeometry = geometryFactory.createGeometryCollection(null);

        // 遍历列表中的每个几何对象，并将它们与当前的合并结果进行并集操作
        for (Geometry geometry : fovGeometries) {
            // 如果当前几何对象不为空，则与之前的合并结果进行并集操作
            if (geometry != null) {
                combinedGeometry = combinedGeometry.union(geometry);
            }
        }

        return combinedGeometry;
    }
}
