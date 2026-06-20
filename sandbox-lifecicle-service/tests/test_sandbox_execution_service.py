from pathlib import Path
import sys
from types import SimpleNamespace
from unittest.mock import Mock


SERVICE_ROOT = Path(__file__).resolve().parents[1]
if str(SERVICE_ROOT) not in sys.path:
    sys.path.insert(0, str(SERVICE_ROOT))

from service.sandbox_execution_service import SandboxExecutionService


def test_execute_creates_and_starts_container():
    fake_crud = Mock()
    fake_crud.create_container_from_model.return_value = {
        "success": True,
        "id": "cid-1",
        "name": "sandbox-1",
        "image": "python:3.11-slim",
        "status": "created",
    }
    fake_crud.start_container.return_value = {"success": True, "id": "cid-1", "status": "running"}

    service = SandboxExecutionService(crud=fake_crud)
    result = service.execute(runtime="python")

    assert result["success"] is True
    assert result["container_id"] == "cid-1"
    fake_crud.create_container_from_model.assert_called_once()
    fake_crud.start_container.assert_called_once_with("cid-1")


def test_execute_invalid_runtime():
    service = SandboxExecutionService(crud=Mock())
    result = service.execute(runtime="ruby")

    assert result["success"] is False
    assert result["exit_code"] == -1


def test_run_code_in_container_success():
    exec_result = SimpleNamespace(exit_code=0, output=b"ok\n")
    fake_container = SimpleNamespace(
        status="running",
        reload=Mock(),
        exec_run=Mock(return_value=exec_result),
    )
    fake_crud = Mock()
    fake_crud.client = SimpleNamespace(containers=SimpleNamespace(get=Mock(return_value=fake_container)))

    service = SandboxExecutionService(crud=fake_crud)
    result = service.run_python_in_container("cid-1", "print('ok')")

    assert result["success"] is True
    assert result["exit_code"] == 0
    assert "ok" in result["output"]
    fake_container.exec_run.assert_called_once()


def test_python_runner_prints_result_variable_when_stdout_is_empty(capsys):
    exec(SandboxExecutionService._python_runner("n = 0\nfor _ in range(5):\n    n += 1\nresult = n"))

    assert capsys.readouterr().out == "5\n"


def test_python_runner_prints_last_assigned_variable_when_no_result(capsys):
    exec(SandboxExecutionService._python_runner("n = 0\nfor i in range(5):\n    n += 1"))

    assert capsys.readouterr().out == "5\n"


def test_python_runner_preserves_explicit_stdout(capsys):
    exec(SandboxExecutionService._python_runner("result = 5\nprint('visible')"))

    assert capsys.readouterr().out == "visible\n"


def test_python_runner_prints_string_result_without_json_quotes(capsys):
    exec(SandboxExecutionService._python_runner("result = 'visible'"))

    assert capsys.readouterr().out == "visible\n"


def test_run_code_in_container_not_running():
    fake_container = SimpleNamespace(status="exited", reload=Mock())
    fake_crud = Mock()
    fake_crud.client = SimpleNamespace(containers=SimpleNamespace(get=Mock(return_value=fake_container)))

    service = SandboxExecutionService(crud=fake_crud)
    result = service.run_nodejs_in_container("cid-2", "console.log('x')")

    assert result["success"] is False
    assert result["exit_code"] == -1
    assert "not running" in result["output"]


def test_run_python_auto_creates_executes_and_deletes_container():
    exec_result = SimpleNamespace(exit_code=0, output=b"auto\n")
    fake_container = SimpleNamespace(
        id="cid-auto",
        status="running",
        reload=Mock(),
        exec_run=Mock(return_value=exec_result),
    )
    fake_containers = SimpleNamespace(
        get=Mock(return_value=fake_container),
    )
    fake_crud = Mock()
    fake_crud.create_container_from_model.return_value = {
        "success": True,
        "id": "cid-auto",
        "name": "sandbox-auto",
        "image": "python:3.12-slim",
        "status": "created",
    }
    fake_crud.start_container.return_value = {"success": True, "id": "cid-auto", "status": "running"}
    fake_crud.client = SimpleNamespace(containers=fake_containers)

    service = SandboxExecutionService(crud=fake_crud)
    result = service.run_python_auto("print('auto')")

    assert result["success"] is True
    assert result["container_id"] == "cid-auto"
    fake_containers.get.assert_called_once_with("cid-auto")
    fake_crud.delete_container.assert_called_once_with("cid-auto", force=True)


def test_run_python_auto_returns_create_failure():
    fake_crud = Mock()
    fake_crud.create_container_from_model.return_value = {
        "success": False,
        "error": "image not found",
    }

    service = SandboxExecutionService(crud=fake_crud)
    result = service.run_python_auto("print('auto')")

    assert result["success"] is False
    assert result["exit_code"] == -1
    assert "Failed to create container" in result["output"]
    fake_crud.delete_container.assert_not_called()
