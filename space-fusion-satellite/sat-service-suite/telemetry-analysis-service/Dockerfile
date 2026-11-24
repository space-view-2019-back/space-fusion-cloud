FROM swr.cn-south-1.myhuaweicloud.com/sat-manager-cloud/python:3.11.9

MAINTAINER telemetry-analysis-service-api

ENV PATH = /usr/local/bin:$PATH

ADD . /pythonCode
WORKDIR /pythonCode
RUN pip install -r requirements.txt
EXPOSE 8000
CMD python main.py