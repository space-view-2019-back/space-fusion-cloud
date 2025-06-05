# 启动项目

1. 使用`pycharm`打开此服务
2. 自行搜索教程安装`CUDA 12.6`版本
3. 安装依赖`pip install -r requirements.txt`
4. 若`torch`安装失败，自行运行命令
   `pip install torch==2.6.0 torchvision==0.21.0 torchaudio==2.6.0 --index-url https://download.pytorch.org/whl/cu126`
4. 检查已安装的库`pip list`
5. 首次使用运行`download_models.py`下载模型

# 更新依赖

1. `.\venv\Scripts\activate`
2. `pip freeze > requirements.txt`