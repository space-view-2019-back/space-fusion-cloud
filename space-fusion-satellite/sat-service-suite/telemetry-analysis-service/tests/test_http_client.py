"""
HttpClient 单元测试
使用 pytest + unittest.mock 模拟 httpx 请求，验证各场景下的行为
"""

import logging
from unittest.mock import MagicMock, patch

import httpx
import pytest

from utils.http_client import HttpClient


# ─── Fixtures ────────────────────────────────────────────────

@pytest.fixture(autouse=True)
def _setup_logging():
    """每个测试用例开启日志，便于调试时观察"""
    logging.basicConfig(level=logging.DEBUG)


@pytest.fixture
def mock_settings():
    """
    模拟 Settings 配置，避免依赖 .env 文件
    返回 (base_url, token) 以便在断言中使用
    """
    base_url = "http://mock-api.example.com"
    token = "mock-test-token-123"

    with patch("utils.http_client.settings") as fake_settings:
        fake_settings.external_api_base_url = base_url
        fake_settings.system_key = token
        # 重新赋值类属性，使类使用模拟值
        HttpClient.BASE_URL = base_url
        HttpClient.TOKEN = token
        yield base_url, token


@pytest.fixture
def mock_httpx_client():
    """
    模拟 httpx.Client，拦截所有真实网络请求
    返回 mock_client 对象，可在测试中自定义响应行为
    """
    with patch("utils.http_client.httpx.Client") as mock_client_cls:
        mock_client = MagicMock()
        mock_client_cls.return_value.__enter__ = MagicMock(return_value=mock_client)
        mock_client_cls.return_value.__exit__ = MagicMock(return_value=False)
        yield mock_client


# ─── 测试 _build_headers ─────────────────────────────────────

class TestBuildHeaders:
    """验证请求头构建逻辑"""

    def test_headers_contains_content_type(self, mock_settings):
        """请求头应包含 Content-Type: application/json"""
        _, token = mock_settings
        headers = HttpClient._build_headers()
        assert headers["Content-Type"] == "application/json"

    def test_headers_contains_authorization(self, mock_settings):
        """请求头应包含 Authorization，值为配置的 Token"""
        _, token = mock_settings
        headers = HttpClient._build_headers()
        assert headers["Authorization"] == token


# ─── 测试 post_json 成功场景 ─────────────────────────────────

class TestPostJsonSuccess:
    """验证 POST 请求成功时的行为"""

    def test_relative_url_auto_concat(self, mock_settings, mock_httpx_client):
        """相对路径应自动拼接 BASE_URL"""
        base_url, token = mock_settings

        # 构造模拟成功响应
        mock_response = MagicMock()
        mock_response.status_code = 200
        mock_response.json.return_value = {"code": 0, "data": "ok"}
        mock_response.raise_for_status = MagicMock()
        mock_httpx_client.post.return_value = mock_response

        result = HttpClient.post_json("/api/test", {"key": "value"})

        # 验证 URL 拼接
        call_args = mock_httpx_client.post.call_args
        assert call_args[0][0] == f"{base_url}/api/test"
        # 验证结果返回
        assert result == {"code": 0, "data": "ok"}

    def test_absolute_url_no_concat(self, mock_settings, mock_httpx_client):
        """完整 URL（http/https 开头）不应拼接 BASE_URL"""
        full_url = "https://other-service.com/api/data"

        mock_response = MagicMock()
        mock_response.status_code = 200
        mock_response.json.return_value = {"result": "success"}
        mock_response.raise_for_status = MagicMock()
        mock_httpx_client.post.return_value = mock_response

        result = HttpClient.post_json(full_url, {"query": "test"})

        # 验证 URL 未拼接
        call_args = mock_httpx_client.post.call_args
        assert call_args[0][0] == full_url
        assert result == {"result": "success"}

    def test_request_body_passed_as_json(self, mock_settings, mock_httpx_client):
        """请求体应以 json 参数传递给 httpx.Client.post"""
        body = {"satelliteId": "SAT-01", "paramCode": "P001"}

        mock_response = MagicMock()
        mock_response.status_code = 200
        mock_response.json.return_value = {"data": []}
        mock_response.raise_for_status = MagicMock()
        mock_httpx_client.post.return_value = mock_response

        HttpClient.post_json("/api/query", body)

        call_kwargs = mock_httpx_client.post.call_args[1]
        assert call_kwargs["json"] == body

    def test_headers_passed_to_post(self, mock_settings, mock_httpx_client):
        """构建的 headers 应传入 httpx.Client.post"""
        _, token = mock_settings

        mock_response = MagicMock()
        mock_response.status_code = 200
        mock_response.json.return_value = {}
        mock_response.raise_for_status = MagicMock()
        mock_httpx_client.post.return_value = mock_response

        HttpClient.post_json("/api/test", {})

        call_kwargs = mock_httpx_client.post.call_args[1]
        assert call_kwargs["headers"]["Content-Type"] == "application/json"
        assert call_kwargs["headers"]["Authorization"] == token


# ─── 测试 post_json 错误场景 ─────────────────────────────────

class TestPostJsonErrors:
    """验证 POST 请求各种失败场景的处理"""

    def test_http_status_error_returns_none(self, mock_settings, mock_httpx_client):
        """HTTP 状态码错误（如 404、500）时应返回 None"""

        # 构造模拟 404 响应
        mock_response = MagicMock()
        mock_response.status_code = 404
        mock_response.text = "Not Found"
        # raise_for_status 抛出 HTTPStatusError
        mock_response.raise_for_status.side_effect = httpx.HTTPStatusError(
            message="404 Not Found",
            request=MagicMock(),
            response=mock_response,
        )
        mock_httpx_client.post.return_value = mock_response

        result = HttpClient.post_json("/api/not-exist", {"key": "val"})
        assert result is None

    def test_request_error_returns_none(self, mock_settings, mock_httpx_client):
        """网络请求异常（如连接超时、DNS 解析失败）时应返回 None"""
        mock_httpx_client.post.side_effect = httpx.ConnectError("Connection refused")

        result = HttpClient.post_json("/api/test", {"key": "val"})
        assert result is None

    def test_timeout_error_returns_none(self, mock_settings, mock_httpx_client):
        """请求超时时应返回 None"""
        mock_httpx_client.post.side_effect = httpx.TimeoutException("Request timed out")

        result = HttpClient.post_json("/api/slow", {"key": "val"})
        assert result is None

    def test_unexpected_exception_returns_none(self, mock_settings, mock_httpx_client):
        """未知异常时应返回 None，不应抛出给调用方"""
        mock_httpx_client.post.side_effect = RuntimeError("unexpected crash")

        result = HttpClient.post_json("/api/test", {"key": "val"})
        assert result is None


# ─── 手动验证测试（需真实环境）─────────────────────────────────

def manual_test_real_api():
    """
    手动测试：连接真实 API 进行验证。
    仅在本地开发时使用，不在 pytest 中自动运行。

    使用方法：
        python -c "from tests.test_http_client import manual_test_real_api; manual_test_real_api()"
    """
    logging.basicConfig(level=logging.INFO, format="%(asctime)s - %(name)s - %(levelname)s - %(message)s")

    # 测试相对路径请求
    print("--- 测试 1: 相对路径请求 ---")
    result1 = HttpClient.post_json("/api/satellite/query", {"satelliteId": 20})
    print(f"结果: {result1}")

    # 测试完整 URL 请求
    print("--- 测试 2: 完整 URL 请求 ---")
    result2 = HttpClient.post_json("https://httpbin.org/post", {"test": "hello"})
    print(f"结果: {result2}")

    # 测试不存在的路径（应返回 None）
    print("--- 测试 3: 不存在的路径 ---")
    result3 = HttpClient.post_json("/api/not/exist", {"test": "fail"})
    print(f"结果: {result3} (期望为 None)")


if __name__ == "__main__":
    # 仅运行手动测试，pytest 会自动发现 Test* 类
    manual_test_real_api()