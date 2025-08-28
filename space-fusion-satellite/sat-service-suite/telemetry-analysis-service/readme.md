# 使用说明

## 安装与运行

### 1. 安装 UV

如果您的系统中还未安装 `uv`，请执行以下命令进行安装：

```powershell
powershell -ExecutionPolicy ByPass -c "irm https://astral.sh/uv/install.ps1 | iex"
```

### 2. 激活虚拟环境

项目根目录下已包含 `.venv` 虚拟环境，请根据您的终端选择相应的命令激活：

- **Windows (PowerShell):**
  ```powershell
  .venv\Scripts\Activate.ps1
  ```
- **Windows (CMD):**
  ```cmd
  .venv\Scripts\activate.bat
  ```

### 3. 同步依赖

激活虚拟环境后，执行以下命令来安装项目所需的所有依赖：

```shell
uv sync
```

### 4. 运行程序

完成依赖安装后，可以通过以下命令启动应用：

```shell
uv run python main.py
```

或者，在您偏好的 IDE (如 VSCode, PyCharm) 中打开项目，并确保解释器已设置为项目根目录下的 `.venv` 环境。之后直接运行 `main.py` 文件即可。
