#!/usr/bin/python3
# encoding:utf-8
import re
from datetime import datetime as dt
import flask
import json
import numpy as np
import math
import pymap3d as pm
from astropy import units as u
from astropy.coordinates import get_sun, AltAz, EarthLocation
from astropy.time import Time
from sklearn import linear_model

# 实例化api，把当前这个python文件当作一个服务，__name__代表当前这个python文件
api = flask.Flask(__name__)


# WGS84地心直角坐标系到WGS84地理坐标系转换
@api.route('/ecef2geodetic', methods=['post'])
def ecef2geodetic():
    reqJson = flask.request.json
    try:
        x = float(reqJson.get('x'))
        y = float(reqJson.get('y'))
        z = float(reqJson.get('z'))
        print(x,y,z)
        wgs84 = pm.Ellipsoid('wgs84')
        ren = pm.ecef2geodetic(x, y, z, ell=wgs84)
        if math.isnan(ren[0]) or math.isnan(ren[1]) or math.isnan(ren[2]):
            return json.dumps([0.01,0.01,0.01])
        return json.dumps(ren)
    except:
        return json.dumps([0.01,0.01,0.01])


# 最小二乘法估计--岭回归算法
@api.route('/ridgeRegres', methods=['post'])
def ridgeRegres():
    lam = 0.01
    reqJson = flask.request.json
    xArray = np.array(reqJson.get('xArray'))
    yArray = np.array(reqJson.get('yArray'))
    xMat = np.mat(xArray)
    yMat = np.mat(yArray.reshape((xArray.__len__(), 1)))
    xTx = xMat.T * xMat
    denom = xTx + np.eye(np.shape(xMat)[1]) * lam
    if np.linalg.det(denom) == 0.0:
        return json.dumps([1.00])
    ws = np.linalg.inv(denom) * (xMat.T * yMat)
    wsArray = ws.flatten().A[0]
    return json.dumps(wsArray.tolist())


# 计算太阳方向脚信息
@api.route('/calcSolarInfo', methods=['post'])
def calcSolarInfo():
    reqJson = flask.request.json
    dateTime = int(reqJson.get('dateTime'))
    lonCenter = float(reqJson.get('lonCenter'))
    latCenter = float(reqJson.get('latCenter'))
    satInfo = reqJson.get('satInfo')
    satelliteX, satelliteY, satelliteZ = satInfo
    imageDateArray = dt.fromtimestamp(dateTime)
    wgs84 = pm.Ellipsoid('wgs84')
    sun_time = Time(imageDateArray.strftime("%Y-%m-%d %H:%M:%S"))
    loc = EarthLocation(lon=lonCenter, lat=latCenter)
    altaz = AltAz(obstime=sun_time, location=loc)
    solarInfo = get_sun(sun_time).transform_to(altaz)
    matchObj = re.match('(.+)d(.+)m(.+)s', str(solarInfo.az))
    solarAzimuth = int(matchObj.group(1)) + int(matchObj.group(2)) / 60.0 + float(matchObj.group(3)) / 3600.0
    matchObj = re.match('(.+)d(.+)m(.+)s', str(solarInfo.alt))
    solarElevation = int(matchObj.group(1)) + int(matchObj.group(2)) / 60.0 + float(matchObj.group(3)) / 3600.0

    lat, lon, alt = pm.ecef2geodetic(satelliteX, satelliteY, satelliteZ, ell=wgs84)
    satellite = EarthLocation.from_geodetic(lat=lat * u.deg, lon=lon * u.deg, height=alt * u.meter)
    try:
        satelliteInfo = satellite.get_itrs().transform_to(AltAz(location=loc))
        matchObj = re.match('(.+)d(.+)m(.+)s', str(satelliteInfo.az))
        satelliteAzimuth = int(matchObj.group(1)) + int(matchObj.group(2)) / 60.0 + float(matchObj.group(3)) / 3600.0
        matchObj = re.match('(.+)d(.+)m(.+)s', str(satelliteInfo.alt))
        satelliteElevation = int(matchObj.group(1)) + int(matchObj.group(2)) / 60.0 + float(matchObj.group(3)) / 3600.0
    except ValueError:
        satelliteAzimuth = 0.0
        satelliteElevation = 0.0

    return json.dumps({
        'solarAzimuth': solarAzimuth,
        'solarElevation': solarElevation,
        'satelliteAzimuth': satelliteAzimuth,
        'satelliteElevation': satelliteElevation
    })

@api.route('/linalgNorm', methods=['post'])
def linalgNorm():
    reqJson = flask.request.json
    arrayInfo = reqJson.get('arrayInfo')
    return json.dumps(np.linalg.norm(arrayInfo))

@api.route('/eci2ecef', methods=['post'])
# J2000地心惯性协议坐标系到WGS84地心直角坐标系转换
def eci2ecef():
    reqJson = flask.request.json
    UTCTime = float(reqJson.get('utcTime'))
    a1, b1, c1 = pm.eci2ecef(1.0, 0.0, 0.0, dt.utcfromtimestamp(UTCTime))
    a2, b2, c2 = pm.eci2ecef(0.0, 1.0, 0.0, dt.utcfromtimestamp(UTCTime))
    a3, b3, c3 = pm.eci2ecef(0.0, 0.0, 1.0, dt.utcfromtimestamp(UTCTime))
    return json.dumps([[a1, a2, a3], [b1, b2, b3], [c1, c2, c3]])


# 计算投影六参数
@api.route('/calcTransform', methods=['post'])
def calcTransform():
    reqJson = flask.request.json
    lineWidth = reqJson.get('width')
    latLonList = np.array(reqJson.get('latInfo'))
    latUL, lonUL, latUR, lonUR, latLR, lonLR, latLL, lonLL, latCenter, lonCenter = latLonList
    try:
        X = np.array([[1, 1], [lineWidth, 1], [lineWidth, lineWidth], [1, lineWidth],
                      [(1 + lineWidth) / 2, (1 + lineWidth) / 2]])
        Y1 = np.array([lonUL, lonUR, lonLR, lonLL, lonCenter]).reshape([5, 1])
        regrLon = linear_model.LinearRegression()
        regrLon.fit(X, Y1)
        a0 = regrLon.intercept_[0]
        a1, a2 = regrLon.coef_[0]
        Y2 = np.array([latUL, latUR, latLR, latLL, latCenter]).reshape([5, 1])
        regrLat = linear_model.LinearRegression()
        regrLat.fit(X, Y2)
        a3 = regrLat.intercept_[0]
        a4, a5 = regrLat.coef_[0]
    except ValueError:
        a0 = 0.0
        a1 = 0.001
        a2 = 0.001
        a3 = 0.0
        a4 = 0.001
        a5 = 0.001
    return json.dumps([a0, a1, a2, a3, a4, a5])
    
@api.route('/check', methods=['post','get'])
def check():
    return "ok"


if __name__ == '__main__':
    api.run(port=8798, debug=True, host='0.0.0.0')  # 启动服务
