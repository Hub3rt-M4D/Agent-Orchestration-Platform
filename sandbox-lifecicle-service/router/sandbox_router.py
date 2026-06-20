from typing import Any, Dict, Literal, Optional

from fastapi import APIRouter
from pydantic import BaseModel, Field

from service import SandboxExecutionService

router = APIRouter(prefix="/sandbox", tags=["sandbox"])
service = SandboxExecutionService()


class CreateSandboxRequest(BaseModel):
    runtime: Literal["python", "nodejs"] = "python"
    memory_mb: int = Field(default=256, ge=64, le=4096)
    cpu_cores: float = Field(default=0.5, gt=0.0, le=4.0)


class ExecCodeRequest(BaseModel):
    code: str = Field(min_length=1)
    runtime: Optional[Literal["python", "nodejs"]] = None
    timeout_seconds: Optional[int] = Field(default=None, ge=1, le=120)


@router.get("/health")
def health() -> Dict[str, Any]:
    return {"success": True, "service": "sandbox-lifecycle-service"}


@router.post("/containers")
def create_sandbox_container(request: CreateSandboxRequest) -> Dict[str, Any]:
    return service.execute(
        runtime=request.runtime,
        memory_mb=request.memory_mb,
        cpu_cores=request.cpu_cores,
    )


@router.post("/containers/{container_id}/exec")
def exec_code(container_id: str, request: ExecCodeRequest) -> Dict[str, Any]:
    if request.runtime is None:
        return {
            "success": False,
            "container_id": container_id,
            "output": "runtime is required for this endpoint (python|nodejs)",
            "exit_code": -1,
        }
    return service.run_code_in_container(
        container_id=container_id,
        code=request.code,
        runtime=request.runtime,
        timeout_seconds=request.timeout_seconds,
    )


@router.post("/exec")
def exec_code_auto(request: ExecCodeRequest) -> Dict[str, Any]:
    if request.runtime is None:
        return {
            "success": False,
            "container_id": None,
            "output": "runtime is required for this endpoint (python|nodejs)",
            "exit_code": -1,
        }
    return service.run_code_auto(
        code=request.code,
        runtime=request.runtime,
        timeout_seconds=request.timeout_seconds,
    )


@router.post("/containers/{container_id}/exec/python")
def exec_python(container_id: str, request: ExecCodeRequest) -> Dict[str, Any]:
    return service.run_python_in_container(
        container_id=container_id,
        code=request.code,
        timeout_seconds=request.timeout_seconds,
    )


@router.post("/exec/python")
def exec_python_auto(request: ExecCodeRequest) -> Dict[str, Any]:
    return service.run_python_auto(
        code=request.code,
        timeout_seconds=request.timeout_seconds,
    )


@router.post("/containers/{container_id}/exec/nodejs")
def exec_nodejs(container_id: str, request: ExecCodeRequest) -> Dict[str, Any]:
    return service.run_nodejs_in_container(
        container_id=container_id,
        code=request.code,
        timeout_seconds=request.timeout_seconds,
    )


@router.post("/exec/nodejs")
def exec_nodejs_auto(request: ExecCodeRequest) -> Dict[str, Any]:
    return service.run_nodejs_auto(
        code=request.code,
        timeout_seconds=request.timeout_seconds,
    )


@router.post("/containers/{container_id}/stop")
def stop_container(container_id: str) -> Dict[str, Any]:
    return service.crud.stop_container(container_id=container_id)


@router.delete("/containers/{container_id}")
def delete_container(container_id: str, force: bool = True) -> Dict[str, Any]:
    return service.crud.delete_container(container_id=container_id, force=force)


@router.get("/containers")
def list_containers(all: bool = True) -> Dict[str, Any]:
    return {"success": True, "containers": service.crud.list_containers(all=all)}
