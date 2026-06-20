from pathlib import Path
import sys

import pytest


SERVICE_ROOT = Path(__file__).resolve().parents[1]
if str(SERVICE_ROOT) not in sys.path:
    sys.path.insert(0, str(SERVICE_ROOT))

from service.sandbox_execution_service import SandboxExecutionService


def _docker_available(service: SandboxExecutionService) -> bool:
    try:
        service.crud.client.ping()
        return True
    except Exception:
        return False


@pytest.mark.integration
def test_python_container_exec_integration():
    service = SandboxExecutionService()
    if not _docker_available(service):
        pytest.skip("Docker daemon not available")

    created = service.execute(runtime="python", memory_mb=128, cpu_cores=0.5)
    assert created["success"] is True
    container_id = created["container_id"]

    try:
        result = service.run_python_in_container(
            container_id=container_id,
            code="print('hello from python sandbox')",
            timeout_seconds=10,
        )
        assert result["success"] is True
        assert result["exit_code"] == 0
        assert "hello from python sandbox" in result["output"]
    finally:
        service.crud.delete_container(container_id, force=True)


@pytest.mark.integration
def test_nodejs_container_exec_integration():
    service = SandboxExecutionService()
    if not _docker_available(service):
        pytest.skip("Docker daemon not available")

    created = service.execute(runtime="nodejs", memory_mb=128, cpu_cores=0.5)
    assert created["success"] is True
    container_id = created["container_id"]

    try:
        result = service.run_nodejs_in_container(
            container_id=container_id,
            code="console.log('hello from node sandbox')",
            timeout_seconds=10,
        )
        assert result["success"] is True
        assert result["exit_code"] == 0
        assert "hello from node sandbox" in result["output"]
    finally:
        service.crud.delete_container(container_id, force=True)
