FROM python:3.6.5

MAINTAINER python-api

ENV PATH = /usr/local/bin:$PATH

ADD . /pythonCode
WORKDIR /pythonCode
RUN pip install -r requirement.txt
CMD python ApiServer.py