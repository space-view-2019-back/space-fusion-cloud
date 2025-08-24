import logging
import os
from abc import ABC, abstractmethod
from enum import Enum
from pathlib import Path

from openai import OpenAI

from core.config import settings


class GeminiModel(Enum):
    """
    支持的Google Gemini模型枚举。
    """
    GEMINI_2_5_PRO = "gemini-2.5-pro"
    GEMINI_FLASH = "gemini-2.5-flash"


class QwenModel(Enum):
    """
    支持的阿里云通义千问模型枚举。
    """
    QWEN_PLUS = "qwen-plus"
    QWEN_TURBO = "qwen-turbo"
    QWEN_LONG = "qwen-long"
    QWEN_LONG_2015_01_25 = "qwen-long-2025-01-25"


class LLMBase(ABC):
    """
    语言模型服务的抽象基类。
    定义了所有LLM工具类必须实现的通用接口。
    """

    @abstractmethod
    def generate_content(self, model: Enum, prompt: str | Path, content: str) -> str:
        """
        使用LLM生成内容。

        这是一个抽象方法，所有子类都必须实现此方法。

        Args:
            model (Enum): 要使用的模型，必须是相应提供商的模型枚举。
            prompt (str | Path): 给模型的指令或提示。可以是字符串，也可以是文件路径。
            content (str): 需要处理或总结的文本内容。

        Returns:
            str: 模型生成的文本内容。
        """
        pass


class GeminiUtil(LLMBase):
    """
    用于与Google Gemini模型交互的工具类。
    """

    def __init__(self):
        """
        初始化GeminiUtil。
        """
        self.logger = logging.getLogger(self.__class__.__name__)
        if not self.logger.handlers:
            handler = logging.StreamHandler()
            formatter = logging.Formatter('%(asctime)s - %(name)s - %(levelname)s - %(message)s')
            handler.setFormatter(formatter)
            self.logger.addHandler(handler)
            self.logger.setLevel(logging.INFO)
            self.logger.propagate = False

        # 从全局配置对象获取Gemini配置
        api_key = settings.llm.gemini.api_key

        if not api_key or "YOUR_GEMINI_API_KEY_HERE" in api_key:
            raise ValueError("Gemini API Key未配置或无效，请在config.yaml中设置。")

        try:
            from google import genai
            from google.genai import errors
            self.errors = errors
            genai.configure(api_key=api_key)
            self.client = genai
            self.logger.info("Gemini客户端初始化成功。")
        except Exception as e:
            self.logger.error(f"Gemini客户端初始化失败: {e}")
            raise

    def generate_content(self, model: GeminiModel, prompt: str | Path, content: str) -> str:
        if not isinstance(model, GeminiModel):
            raise TypeError("模型必须是 GeminiModel 枚举的成员。")

        if isinstance(prompt, Path):
            try:
                prompt_text = prompt.read_text(encoding='utf-8')
            except FileNotFoundError:
                self.logger.error(f"提示词文件未找到: {prompt}")
                return f"Error: 提示词文件不存在 - {prompt}"
            except Exception as e:
                self.logger.error(f"读取提示词文件失败: {e}")
                return f"Error: 读取提示词文件失败 - {e}"
        else:
            prompt_text = prompt

        full_prompt = f"{prompt_text}\n\n---\n\n以下是需要处理的内容：\n\n{content}"
        self.logger.info(f"正在向Gemini发送请求，使用模型: {model.value}...")
        
        try:
            genai_model = self.client.GenerativeModel(model.value)
            response = genai_model.generate_content(full_prompt)
            self.logger.info("成功接收到来自Gemini的响应。")
            return response.text
        except self.errors.APIError as e:
            self.logger.error(f"调用Gemini API时发生错误: {e}")
            return f"Error: 调用Gemini API失败 - {e}"
        except Exception as e:
            self.logger.error(f"调用Gemini时发生未知错误: {e}")
            return f"Error: 调用Gemini时发生未知错误 - {e}"


class QwenUtil(LLMBase):
    """
    用于与阿里云通义千问（Qwen）模型交互的工具类。
    （通过DashScope的OpenAI兼容模式调用）
    """

    def __init__(self):
        self.logger = logging.getLogger(self.__class__.__name__)
        if not self.logger.handlers:
            handler = logging.StreamHandler()
            formatter = logging.Formatter('%(asctime)s - %(name)s - %(levelname)s - %(message)s')
            handler.setFormatter(formatter)
            self.logger.addHandler(handler)
            self.logger.setLevel(logging.INFO)
            self.logger.propagate = False

        api_key = os.getenv("DASHSCOPE_API_KEY", settings.llm.qwen.api_key)
        base_url = settings.llm.qwen.base_url

        if not api_key or "YOUR_DASHSCOPE_API_KEY" in api_key:
            raise ValueError("通义千问 API Key未配置或无效，请在环境变量 DASHSCOPE_API_KEY 或 config.yaml 中设置。")

        try:
            self.client = OpenAI(api_key=api_key, base_url=base_url)
            self.logger.info("通义千问客户端初始化成功。")
        except Exception as e:
            self.logger.error(f"通义千问客户端初始化失败: {e}")
            raise

    def generate_content(self, model: QwenModel, prompt: str | Path, content: str) -> str:
        if not isinstance(model, QwenModel):
            raise TypeError("模型必须是 QwenModel 枚举的成员。")

        if isinstance(prompt, Path):
            try:
                prompt_text = prompt.read_text(encoding='utf-8')
            except FileNotFoundError:
                self.logger.error(f"提示词文件未找到: {prompt}")
                return f"Error: 提示词文件不存在 - {prompt}"
            except Exception as e:
                self.logger.error(f"读取提示词文件失败: {e}")
                return f"Error: 读取提示词文件失败 - {e}"
        else:
            prompt_text = prompt

        self.logger.info(f"正在向通义千问发送请求，使用模型: {model.value}...")

        try:
            completion = self.client.chat.completions.create(
                model=model.value,
                messages=[
                    {"role": "system", "content": prompt_text},
                    {"role": "user", "content": content},
                ],
            )
            self.logger.info("成功接收到来自通义千问的响应。")
            return completion.choices[0].message.content
        except Exception as e:
            self.logger.error(f"调用通义千问 API 时发生错误: {e}")
            return f"Error: 调用通义千问 API 失败 - {e}"


class LLMFactory:
    """
    LLM工具类的工厂类。
    提供静态方法以创建不同类型的LLM客户端实例。
    """

    @staticmethod
    def create_gemini_client() -> GeminiUtil:
        """
        创建并返回一个 Gemini 客户端实例。

        Returns:
            GeminiUtil: GeminiUtil 的一个实例。
        """
        return GeminiUtil()

    @staticmethod
    def create_qwen_client() -> QwenUtil:
        """
        创建并返回一个通义千问 (Qwen) 客户端实例。

        Returns:
            QwenUtil: QwenUtil 的一个实例。
        """
        return QwenUtil()


if __name__ == '__main__':
    # 配置日志记录器
    logging.basicConfig(level=logging.INFO, format='%(asctime)s - %(name)s - %(levelname)s - %(message)s')

    # --- 通用测试内容 ---
    test_content = """
    人工智能（AI）正在迅速改变世界。它被广泛应用于各个领域，从自动驾驶汽车到医疗诊断。
    机器学习是AI的一个重要分支，它使计算机能够从数据中学习而无需显式编程。
    深度学习是机器学习的一个子领域，它使用神经网络来模拟人脑的学习过程，特别擅长处理图像和语音等复杂数据。
    """
    from utils.path_util import get_project_path

    prompt_file_path = get_project_path('resources/prompts/summarize_transcript.txt')

    # --- 测试 Gemini ---
    print("--- 创建和测试 Gemini 客户端 ---")
    try:
        gemini_client = LLMFactory.create_gemini_client()
        if prompt_file_path.exists():
            summary = gemini_client.generate_content(GeminiModel.GEMINI_2_5_PRO, prompt_file_path, test_content)
            print("\n--- Gemini (Pro) 摘要结果 ---")
            print(summary)
            print("--------------------------\n")

            summary_flash = gemini_client.generate_content(GeminiModel.GEMINI_FLASH, prompt_file_path, test_content)
            print("\n--- Gemini (Flash) 摘要结果 ---")
            print(summary_flash)
            print("----------------------------\n")
        else:
            print(f"提示词文件不存在，跳过测试: {prompt_file_path}")

    except Exception as e:
        print(f"Gemini 测试期间发生错误: {e}")

    # --- 测试 Qwen ---
    print("\n--- 创建和测试 Qwen 客户端 ---")
    try:
        qwen_client = LLMFactory.create_qwen_client()
        if prompt_file_path.exists():
            summary_qwen = qwen_client.generate_content(QwenModel.QWEN_PLUS, prompt_file_path, test_content)
            print("\n--- Qwen (Plus) 摘要结果 ---")
            print(summary_qwen)
            print("-------------------------\n")
        else:
            print(f"提示词文件不存在，跳过测试: {prompt_file_path}")

    except Exception as e:
        print(f"Qwen 测试期间发生错误: {e}")
