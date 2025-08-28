package com.ht.cloud.util;

import cn.hutool.core.util.ArrayUtil;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;

public class ArrayUtils extends ArrayUtil {


    public static double[][] transArray(Double[][] d1) {
        int m = d1.length, n = d1[0].length;
        double[][] ret = new double[m][n];
        for (int i = 0; i < m; i++) {
            for (int j = 0; j < n; j++) {
                ret[i][j] = d1[i][j].doubleValue();
            }
        }
        return ret;
    }


    public static BigDecimal[] newArray(int size) {
        BigDecimal[] ret = new BigDecimal[size];
        for (int i = 0; i < ret.length; i++) {
            ret[i] = BigDecimal.ZERO;
        }
        return ret;
    }

    public static BigDecimal[][] newArray(int cols, int rows) {
        return newArray(cols, rows, BigDecimal.ZERO);
    }

    public static BigDecimal[][] newArray(int cols, int rows, BigDecimal defVal) {
        BigDecimal[][] ret = new BigDecimal[cols][rows];
        for (int i = 0; i < cols; i++) {
            for (int j = 0; j < rows; j++) {
                ret[i][j] = defVal;
            }
        }
        return ret;
    }


    public static double[][] leWhere(double[][] data, double checkNum, double num) {
        int m = data.length, n = data[0].length;
        for (int i = 0; i < m; i++) {
            for (int j = 0; j < n; j++) {
                data[i][j] = data[i][j] < checkNum ? num : data[i][j];
            }
        }
        return data;
    }

    public static double[][] geWhere(double[][] data, double checkNum, double num) {
        int m = data.length, n = data[0].length;
        for (int i = 0; i < m; i++) {
            for (int j = 0; j < n; j++) {
                data[i][j] = data[i][j] > checkNum ? num : data[i][j];
            }
        }
        return data;
    }


    public static double[][] subtract(double[][] data, double num) {
        int m = data.length, n = data[0].length;
        for (int i = 0; i < m; i++) {
            for (int j = 0; j < n; j++) {
                data[i][j] = data[i][j] - num;
            }
        }
        return data;
    }

    public static BigDecimal[][] subtract(BigDecimal[][] d1, BigDecimal[] d2) {
        int m = d1.length, n = d1[0].length;
        for (int i = 0; i < m; i++) {
            for (int j = 0; j < n; j++) {
                d1[i][j] = d1[i][j].subtract(d2[j]);
            }
        }
        return d1;
    }

    public static BigDecimal[] splitListSort(List<BigDecimal[]> list, int cols) {
        BigDecimal[] ret = new BigDecimal[list.size()];
        for (int i = 0; i < ret.length; i++) {
            ret[i] = list.get(i)[cols];
        }
        Arrays.sort(ret);
        return ret;
    }


    public static int binarySearch(BigDecimal[] arr, BigDecimal key) {
        int low = 0;
        int high = arr.length - 1;
        while (low <= high) {
            int mid = (low + high) >>> 1;
            BigDecimal midVal = arr[mid];
            int cmp = midVal.compareTo(key);
            if (cmp < 0)
                low = mid + 1;
            else if (cmp > 0)
                high = mid - 1;
            else
                return mid; // key found
        }
        return -(low + 1);  // key not found
    }

    public static int binaryLikeSearch(BigDecimal[] arr, int l, int r, BigDecimal x) {
        if (r > l) {
            int mid = l + (r - l) / 2;
            if (BigDecimalUtil.lt(arr[mid - 1], x) && BigDecimalUtil.le(x, arr[mid])) {
                return mid;
            } else if (BigDecimalUtil.gt(arr[mid], x)) {
                return binaryLikeSearch(arr, l, mid, x);
            } else {
                return binaryLikeSearch(arr, mid, r, x);
            }
        }
        return 1;
    }


    public static BigDecimal[][] cos(BigDecimal[][] data) {
        int m = data.length, n = data[0].length;
        for (int i = 0; i < m; i++) {
            for (int j = 0; j < n; j++) {
                data[i][j] = BigDecimalUtil.cos(data[i][j]);
            }
        }
        return data;
    }

    public static BigDecimal[][] div(BigDecimal[][] data, BigDecimal num) {
        int m = data.length, n = data[0].length;
        for (int i = 0; i < m; i++) {
            for (int j = 0; j < n; j++) {
                data[i][j] = BigDecimalUtil.divide(data[i][j], num);
            }
        }
        return data;
    }

    public static double[][] div(double[][] data, double num) {
        int m = data.length, n = data[0].length;
        for (int i = 0; i < m; i++) {
            for (int j = 0; j < n; j++) {
                data[i][j] = data[i][j] / num;
            }
        }
        return data;
    }

    public static BigDecimal[][] div(BigDecimal[][] d1, BigDecimal[] d2) {
        int m = d1.length, n = d1[0].length;
        for (int i = 0; i < m; i++) {
            BigDecimal[] sd1 = d1[i];
            for (int j = 0; j < n; j++) {
                d1[i][j] = BigDecimalUtil.divide(sd1[j], d2[j]);
            }
        }
        return d1;
    }

    public static BigDecimal[][] pow(BigDecimal[][] data, int pow) {
        int m = data.length, n = data[0].length;
        for (int i = 0; i < m; i++) {
            for (int j = 0; j < n; j++) {
                data[i][j] = BigDecimalUtil.pow(data[i][j], pow);
            }
        }
        return data;
    }

    public static BigDecimal[] pow(BigDecimal[] data, int pow) {
        int m = data.length;
        for (int i = 0; i < m; i++) {
            data[i] = BigDecimalUtil.pow(data[i], pow);
        }
        return data;
    }

    public static BigDecimal sum(BigDecimal[][] data) {
        int m = data.length, n = data[0].length;
        BigDecimal sum = BigDecimal.ZERO;
        for (int i = 0; i < m; i++) {
            for (int j = 0; j < n; j++) {
                sum = sum.add(data[i][j]);
            }
        }
        return sum;
    }

    public static BigDecimal sum(BigDecimal[] data) {
        int m = data.length;
        BigDecimal sum = BigDecimal.ZERO;
        for (int i = 0; i < m; i++) {
            sum = sum.add(data[i]);
        }
        return sum;
    }

    public static BigDecimal[] div(BigDecimal[] data, BigDecimal num) {
        int m = data.length;
        for (int i = 0; i < m; i++) {
            data[i] = BigDecimalUtil.divide(data[i], num);
        }
        return data;
    }

    public static BigDecimal[][] mul(BigDecimal[][] data, BigDecimal num) {
        int m = data.length, n = data[0].length;
        for (int i = 0; i < m; i++) {
            for (int j = 0; j < n; j++) {
                data[i][j] = BigDecimalUtil.multiply(data[i][j], num);
            }
        }
        return data;
    }


    public static BigDecimal[][] mul(BigDecimal[][] data, double num) {
        return mul(data, BigDecimal.valueOf(num));
    }


    public static double[][] muld(double[][] data, double num) {
        int m = data.length, n = data[0].length;
        for (int i = 0; i < m; i++) {
            for (int j = 0; j < n; j++) {
                data[i][j] = data[i][j] * num;
            }
        }
        return data;
    }

    public static BigDecimal[][] mul(BigDecimal[][] d1, BigDecimal[] d2) {
        int m = d1.length, n = d1[0].length;
        for (int i = 0; i < m; i++) {
            BigDecimal[] sd1 = d1[i];
            for (int j = 0; j < n; j++) {
                d1[i][j] = BigDecimalUtil.multiply(sd1[j], d2[j]);
            }
        }
        return d1;
    }

    public static BigDecimal[] mul(BigDecimal[] data, BigDecimal num) {
        int m = data.length;
        for (int i = 0; i < m; i++) {
            data[i] = BigDecimalUtil.multiply(data[i], num);
        }
        return data;
    }


    public static double[][] add(double[][] data, double num) {
        int m = data.length, n = data[0].length;
        for (int i = 0; i < m; i++) {
            for (int j = 0; j < n; j++) {
                data[i][j] = data[i][j] + num;
            }
        }
        return data;
    }

    public static BigDecimal[][] add(BigDecimal[][] data, BigDecimal num) {
        int m = data.length, n = data[0].length;
        for (int i = 0; i < m; i++) {
            for (int j = 0; j < n; j++) {
                data[i][j] = data[i][j].add(num);
            }
        }
        return data;
    }

    public static BigDecimal[] add(BigDecimal[] d1, BigDecimal[] d2) {
        int m = d1.length;
        BigDecimal[] c = new BigDecimal[m];
        for (int i = 0; i < m; i++) {
            c[i] = d1[i].add(d2[i]);
        }
        return c;
    }

    public static double[] transDoubleArrays(BigDecimal[] d1) {
        int m = d1.length;
        double[] c = new double[m];
        for (int i = 0; i < m; i++) {
            c[i] = d1[i].doubleValue();
        }
        return c;
    }

    public static BigDecimal[][] transBigDecimalArrays(double[][] data) {
        int m = data.length, n = data[0].length;
        BigDecimal[][] c = new BigDecimal[m][n];
        for (int i = 0; i < m; i++) {
            for (int j = 0; j < n; j++) {
                c[i][j] = BigDecimal.valueOf(data[i][j]);
            }
        }
        return c;
    }

    public static double[][] mergeArray(double[][] src, double[][] tar) {
        int srcH = src.length, srcW = src[0].length,
                tarH = tar.length, tarW = tar[0].length;
        double[][] ret = new double[srcH + tarH][srcW > tarW ? srcW : tarW];
        for (int yIndex = 0; yIndex < srcH; yIndex++) {
            for (int xIndex = 0; xIndex < srcW; xIndex++) {
                ret[yIndex][xIndex] = src[yIndex][xIndex];
            }
        }
        for (int yIndex = 0; yIndex < tarH; yIndex++) {
            for (int xIndex = 0; xIndex < tarW; xIndex++) {
                ret[yIndex + srcH][xIndex] = tar[yIndex][xIndex];
            }
        }
        return ret;
    }


    public static double[][] getArrayByCols(double[][] data, int start, int end) {
        double[][] ret = new double[data.length][end - start];
        int h = data.length;
        int aYi = 0;
        for (int yIndex = 0; yIndex < h; yIndex++) {
            for (int xIndex = start; xIndex < end; xIndex++) {
                ret[aYi][xIndex - start] = data[yIndex][xIndex];
            }
            aYi++;
        }
        return ret;
    }


    public static double[][] getArrayByRows(double[][] data, int start, int end) {
        double[][] ret = new double[end - start][data[0].length];
        int w = data[0].length;
        int aYi = 0;
        for (int yIndex = start; yIndex < end; yIndex++) {
            for (int xIndex = 0; xIndex < w; xIndex++) {
                ret[aYi][xIndex] = data[yIndex][xIndex];
            }
            aYi++;
        }
        return ret;
    }


    public static BigDecimal[][] dot(BigDecimal[][] d1, BigDecimal[][] d2) {
        int m = d2.length, n = d2[0].length;
        BigDecimal[][] c = newArray(m, n);
        if (d1.length != d2.length || d1[0].length != d2[0].length) {
            for (int i = 0; i < m; i++) {
                BigDecimal[] sd2 = d2[i];
                for (int p = 0; p < d1.length; p++) {
                    BigDecimal[] sd1 = d1[p];
                    BigDecimal sum = BigDecimal.ZERO;
                    for (int j = 0; j < sd1.length; j++) {
                        sum = sum.add(BigDecimalUtil.multiply(sd1[j], sd2[j]));
                    }
                    c[i][p] = sum;
                }
            }
            return c;
        }
        for (int i = 0; i < m; i++) {
            BigDecimal[] sd1 = d1[i];
            for (int p = 0; p < n; p++) {
                BigDecimal[] sd2 = coslArr(d2, p);
                BigDecimal sum = BigDecimal.ZERO;
                for (int j = 0; j < sd1.length; j++) {
                    sum = sum.add(BigDecimalUtil.multiply(sd1[j], sd2[j]));
                }
                c[i][p] = sum;
            }
        }
        return c;
    }


    public static BigDecimal[][] t(BigDecimal[][] d1) {
        if (d1.length == 0) {
            return null;
        }
        int m = d1.length, n = d1[0].length;
        BigDecimal[][] c = new BigDecimal[n][m];
        for (int i = 0; i < n; i++) {
            BigDecimal[] sd2 = coslArr(d1, i);
            for (int p = 0; p < sd2.length; p++) {
                c[i][p] = sd2[p];
            }
        }
        return c;
    }


    public static BigDecimal[] coslArr(BigDecimal[][] d1, int cols) {
        int m = d1.length;
        BigDecimal[] c = new BigDecimal[m];
        for (int i = 0; i < m; i++) {
            c[i] = d1[i][cols];
        }
        return c;
    }

    public static BigDecimal[] cross(BigDecimal[] d1, BigDecimal[] d2) {
        if (d1.length != d2.length) {
            return null;
        }
        int m = d1.length, mSize = 0;
        for (int i = 0; i < m; i++) {
            mSize += i;
        }
        int addIndex = 0;
        BigDecimal[] c = new BigDecimal[mSize];
        for (int i = 0; i < m; i++) {
            int lastC = m - i - 1;
            if (lastC != -1) {
                for (int si = 0; si < lastC; si++) {
                    int midC = lastC - si - 1;
                    c[addIndex] = BigDecimalUtil.multiply(d2[lastC], d1[midC]).subtract(
                            BigDecimalUtil.multiply(d2[midC], d1[lastC]));
                    addIndex++;
                }
            }
        }
        return c;
    }

    /**
     * 目前只支持一维数组堆叠
     *
     * @param d
     * @return
     */
    public static BigDecimal[][] stack(BigDecimal[]... d) {
        int length = d.length, maxW = 0;
        for (int i = 0; i < length; i++) {
            if (d[i].length > maxW) {
                maxW = d[i].length;
            }
        }
        BigDecimal[][] c = new BigDecimal[length][maxW];
        for (int i = 0; i < length; i++) {
            int lastC = d[i].length;
            for (int si = 0; si < lastC; si++) {
                c[i][si] = d[i][si];
            }
        }
        return c;
    }

    /**
     * 数组拆分，1拆2
     *
     * @param d
     * @param row
     * @param cols
     * @return
     */
    public static BigDecimal[][] reshape(BigDecimal[] d, int cols, int row) {
        BigDecimal[][] d1 = newArray(row, cols);
        int index = 0;
        int m = d1.length;
        for (int i = 0; i < m; i++) {
            for (int i2 = 0; i2 < cols; i2++) {
                if (index >= d.length) {
                    break;
                }
                d1[i][i2] = d[index];
                index++;
            }
        }
        return d1;
    }

    public static int[][] reshape(int[] d, int cols, int row) {
        int[][] d1 = new int[row][cols];
        int index = 0;
        int m = d1.length;
        for (int i = 0; i < m; i++) {
            for (int i2 = 0; i2 < cols; i2++) {
                if (index >= d.length) {
                    break;
                }
                d1[i][i2] = d[index];
                index++;
            }
        }
        return d1;
    }


    public static BigDecimal[] flatten(BigDecimal[][] d1) {
        int size = 0, iSzie = 0;
        int m = d1.length, n = d1[0].length;
        for (int i = 0; i < m; i++) {
            for (int p = 0; p < n; p++) {
                size++;
            }
        }
        BigDecimal[] ret = newArray(size);
        for (int i = 0; i < m; i++) {
            for (int p = 0; p < n; p++) {
                ret[iSzie] = d1[i][p];
                iSzie++;
            }
        }
        return ret;
    }

    public static int[][] splitData(int[] array, int len) {
        int amount = array.length / len;
        final int remainder = array.length % len;
        if (remainder != 0) {
            ++amount;
        }
        final int[][] arrays = new int[amount][];
        int[] arr;
        for (int i = 0; i < amount; i++) {
            // 不足则补0，保持长度一致
            arr = new int[len];
            if (i == amount - 1 && remainder != 0) {
                // 有剩余，按照实际长度创建
                System.arraycopy(array, i * len, arr, 0, remainder);
            } else {
                System.arraycopy(array, i * len, arr, 0, len);
            }
            arrays[i] = arr;
        }
        return arrays;
    }

    public static short[][] splitData(short[] array, int len) {
        int amount = array.length / len;
        final int remainder = array.length % len;
        if (remainder != 0) {
            ++amount;
        }
        final short[][] arrays = new short[amount][];
        short[] arr;
        for (int i = 0; i < amount; i++) {
            // 不足则补0，保持长度一致
            arr = new short[len];
            if (i == amount - 1 && remainder != 0) {
                // 有剩余，按照实际长度创建
                System.arraycopy(array, i * len, arr, 0, remainder);
            } else {
                System.arraycopy(array, i * len, arr, 0, len);
            }
            arrays[i] = arr;
        }
        return arrays;
    }

    /**
     * 从最右边开始填充数值
     *
     * @param dataArr
     * @param datas
     * @param syIndex
     * @return
     */
    public static int pushFlipData(int[][] dataArr, int[][] datas, int syIndex) {
        int x = datas.length, y = datas[0].length;
        for (int xIndex = 0; xIndex < x; xIndex++) {
            int sIndex = syIndex;
            for (int yIndex = 0; yIndex < y; yIndex++) {
                sIndex--;
                if (sIndex >= 0) {
                    try {
                        dataArr[xIndex][sIndex] = datas[xIndex][yIndex];
                    } catch (Exception e) {
                        System.out.println(11111);
                    }
                } else {
                    // 数值溢出，直接跳过
                    break;
                }
            }
        }
        return syIndex - datas[0].length;
    }

    public static int pushData(int[][] dataArr, int[][] datas, int syIndex) {
        int x = datas.length, y = datas[0].length, maxY = dataArr[0].length;
        for (int xIndex = 0; xIndex < x; xIndex++) {
            for (int yIndex = 0; yIndex < y; yIndex++) {
                if (syIndex + yIndex < maxY) {
                    dataArr[xIndex][syIndex + yIndex] = datas[xIndex][yIndex];
                }
            }
        }
        return syIndex + datas[0].length;
    }

    public static int pushData(short[][] dataArr, short[][] datas, int syIndex) {
        int x = datas.length, y = datas[0].length, maxY = dataArr[0].length;
        for (int xIndex = 0; xIndex < x; xIndex++) {
            for (int yIndex = 0; yIndex < y; yIndex++) {
                if (syIndex + yIndex < maxY) {
                    dataArr[xIndex][syIndex + yIndex] = datas[xIndex][yIndex];
                }
            }
        }
        return syIndex + datas[0].length;
    }

    public static int pushFlipData(short[][] dataArr, short[][] datas, int syIndex) {
        int x = datas.length, y = datas[0].length;
        for (int xIndex = 0; xIndex < x; xIndex++) {
            int sIndex = syIndex;
            for (int yIndex = 0; yIndex < y; yIndex++) {
                sIndex--;
                if (sIndex >= 0) {
                    try {
                        dataArr[xIndex][sIndex] = datas[xIndex][yIndex];
                    } catch (Exception e) {
                        System.out.println(11111);
                    }
                } else {
                    // 数值溢出，直接跳过
                    break;
                }
            }
        }
        return syIndex - datas[0].length;
    }

    public static void pushRowFlipData(short[][] dataArr, short[][] datas, int sxIndex) {
        int x = datas.length, y = datas[0].length - 1;
        for (int xIndex = 0; xIndex < x; xIndex++) {
            for (int yIndex = y; yIndex > -1; yIndex--) {
                dataArr[sxIndex][yIndex] = datas[xIndex][yIndex];
            }
            sxIndex++;
        }
    }

    public static void pushRowFlipData(int[][] dataArr, int[][] datas, int sxIndex) {
        int x = datas.length, y = datas[0].length - 1;
        for (int xIndex = 0; xIndex < x; xIndex++) {
            for (int yIndex = y; yIndex > -1; yIndex--) {
                dataArr[sxIndex][yIndex] = datas[xIndex][yIndex];
            }
            sxIndex++;
        }
    }

    public static int pushFlipData(short[][] dataArr, short[] datas, int syIndex, int length) {
        int x = dataArr.length, dataCount = 0, dataLength = datas.length;
        for (int xIndex = 0; xIndex < x; xIndex++) {
            int sIndex = syIndex;
            if (dataCount >= dataLength) {
                break;
            }
            for (int yIndex = 0; yIndex < length; yIndex++) {
                sIndex--;
                dataCount++;
                if (sIndex >= 0) {
                    try {
                        dataArr[xIndex][sIndex] = datas[dataLength - dataCount];
                    } catch (Exception e) {
                        dataArr[xIndex][sIndex] = 0;
                    }
                } else {
                    // 数值溢出，直接跳过
                    break;
                }
            }
        }
        return syIndex - length;
    }

    public static int pushFlipData(int[][] dataArr, int[] datas, int syIndex, int length) {
        int x = dataArr.length, dataCount = 0, dataLength = datas.length;
        for (int xIndex = 0; xIndex < x; xIndex++) {
            int sIndex = syIndex;
            if (dataCount >= dataLength) {
                break;
            }
            for (int yIndex = 0; yIndex < length; yIndex++) {
                sIndex--;
                dataCount++;
                if (sIndex >= 0) {
                    try {
                        dataArr[xIndex][sIndex] = datas[dataLength - dataCount];
                    } catch (Exception e) {
                        dataArr[xIndex][sIndex] = 0;
                    }
                } else {
                    // 数值溢出，直接跳过
                    break;
                }
            }
        }
        return syIndex - length;
    }


    public static double[] histogramCalc(double[][] data, double ratio) {
        int min_gray = 0, max_gray = 0;
        int[] bins = new int[256], hist = new int[256];
        double[] gray = new double[2];

        for (int index = 0; index < bins.length; index++) {
            bins[index] = index;
        }
        int m = data.length, n = data[0].length;
        for (int i = 0; i < m; i++) {
            for (int j = 0; j < n; j++) {
                int calcIndex = (int) data[i][j];
                hist[calcIndex] = hist[calcIndex] + 1;
            }
        }
        int minIndex = (int) (ratio * m * n), maxIndex = (int) ((1 - ratio) * m * n), sum = 0;
        for (int i = 0; i < hist.length; i++) {
            sum += hist[i];
            if (sum > minIndex) {
                min_gray = i;
                break;
            }
        }
        sum = 0;
        for (int i = 0; i < hist.length; i++) {
            sum += hist[i];
            if (sum > maxIndex) {
                max_gray = i;
                break;
            }
        }
        gray[0] = min_gray;
        gray[1] = max_gray;
        return gray;
    }


    public static double[] histogramCalc(int rows, int cols, double ratio, int[] hist) {
        int min_gray = 0, max_gray = 0;
        double[] gray = new double[2];
        int minIndex = (int) (ratio * rows * cols), maxIndex = (int) ((1 - ratio) * rows * cols), sum = 0;
        for (int i = 0; i < hist.length; i++) {
            sum += hist[i];
            if (sum > minIndex) {
                min_gray = i;
                break;
            }
        }
        sum = 0;
        for (int i = 0; i < hist.length; i++) {
            sum += hist[i];
            if (sum > maxIndex) {
                max_gray = i;
                break;
            }
        }
        gray[0] = min_gray;
        gray[1] = max_gray;
        return gray;
    }

    /**
     * 是用于统计数组中非零元素的个数
     *
     * @param data
     * @return
     */

    public static int countNonzero(double[][] data) {
        int h = data.length, w = data[0].length;
        int count = 0;
        for (int yIndex = 0; yIndex < h; yIndex++) {
            for (int xIndex = 0; xIndex < w; xIndex++) {
                if (data[yIndex][xIndex] > 0) {
                    count++;
                }
            }
        }
        return count;
    }

    public static void main(String[] args) throws Exception {
        int[] datas = {1, 2, 3, 4, 5, 6, 7, 8};
        int[][] sData = splitData(datas, 4);
        int[][] testData = new int[4][4];
        int index = testData[0].length;
        System.out.println(JacksonUtil.toJsonString(sData));
        pushRowFlipData(testData, sData, 0);

        System.out.println(JacksonUtil.toJsonString(testData));
//         index = pushFlipData(testData, datas, index,4);
//         System.out.println(BCrypt.hashpw("123456"));
    }

}
