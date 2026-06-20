from __future__ import annotations

from typing import Any, Dict, Optional, Tuple

from docker.container_crud import DockerContainerCRUD
from models.container import (
    Container,
    EndpointConfig,
    HostConfig,
    LogConfig,
    NetworkingConfig,
    RestartPolicy,
)


class SandboxExecutionService:
    """Create locked-down Docker containers for code execution."""

    _RUNTIME_CONFIG = {
        "python": {
            "image": "python:3.12-slim",
            "startup_command": ["sh", "-c", "while true; do sleep 3600; done"],
            "exec_command": lambda code: ["python", "-c", SandboxExecutionService._python_runner(code)],
            "env": ["PYTHONUNBUFFERED=1"],
        },
        "nodejs": {
            "image": "node:22-alpine",
            "startup_command": ["sh", "-c", "while true; do sleep 3600; done"],
            "exec_command": lambda code: ["node", "-e", code],
            "env": ["NODE_OPTIONS=--max-old-space-size=256"],
        },
    }

    def __init__(self, crud: Optional[DockerContainerCRUD] = None, default_timeout: int = 10):
        self.crud = crud or DockerContainerCRUD()
        self.default_timeout = default_timeout

    @staticmethod
    def _python_runner(code: str) -> str:
        return (
            "import ast as _ast, contextlib as _ctx, io as _io, json as _json\n"
            "_sf_code = " + repr(code) + "\n"
            "_sf_ns = {}\n"
            "_sf_stdout = _io.StringIO()\n"
            "_sf_last_target = None\n"
            "def _sf_emit(value):\n"
            "    if isinstance(value, str):\n"
            "        print(value)\n"
            "    else:\n"
            "        print(_json.dumps(value, ensure_ascii=False, default=str))\n"
            "try:\n"
            "    _sf_targets = []\n"
            "    for _sf_node in _ast.walk(_ast.parse(_sf_code)):\n"
            "        _sf_raw_targets = []\n"
            "        if isinstance(_sf_node, _ast.Assign):\n"
            "            _sf_raw_targets = list(_sf_node.targets)\n"
            "        elif isinstance(_sf_node, _ast.AnnAssign):\n"
            "            _sf_raw_targets = [_sf_node.target]\n"
            "        elif isinstance(_sf_node, _ast.AugAssign):\n"
            "            _sf_raw_targets = [_sf_node.target]\n"
            "        for _sf_target in _sf_raw_targets:\n"
            "            if isinstance(_sf_target, _ast.Name):\n"
            "                _sf_targets.append((getattr(_sf_node, 'lineno', 0), getattr(_sf_node, 'col_offset', 0), _sf_target.id))\n"
            "    if _sf_targets:\n"
            "        _sf_last_target = max(_sf_targets)[2]\n"
            "except Exception:\n"
            "    pass\n"
            "with _ctx.redirect_stdout(_sf_stdout):\n"
            "    exec(compile(_sf_code, '<sandbox>', 'exec'), _sf_ns, _sf_ns)\n"
            "_sf_output = _sf_stdout.getvalue()\n"
            "if _sf_output:\n"
            "    print(_sf_output, end='')\n"
            "else:\n"
            "    _sf_public = {\n"
            "        k: v for k, v in _sf_ns.items()\n"
            "        if not k.startswith('_') and k not in {'inputs'}\n"
            "    }\n"
            "    if 'result' in _sf_ns:\n"
            "        _sf_emit(_sf_ns['result'])\n"
            "    elif 'output' in _sf_ns:\n"
            "        _sf_emit(_sf_ns['output'])\n"
            "    elif _sf_last_target in _sf_ns:\n"
            "        _sf_emit(_sf_ns[_sf_last_target])\n"
            "    elif len(_sf_public) == 1:\n"
            "        _sf_emit(next(iter(_sf_public.values())))\n"
            "    elif _sf_public:\n"
            "        _sf_emit(_sf_public)\n"
        )

    def execute(
        self,
        code: str = "",
        runtime: str = "python",
        memory_mb: int = 256,
        cpu_cores: float = 0.5,
    ) -> Dict[str, Any]:
        runtime_key = (runtime or "").strip().lower()
        if runtime_key not in self._RUNTIME_CONFIG:
            return {
                "success": False,
                "runtime": runtime_key,
                "output": f"Unsupported runtime: {runtime}. Supported: python, nodejs",
                "exit_code": -1,
            }

        container_model = self._build_container_model(
            code=code,
            runtime=runtime_key,
            memory_mb=memory_mb,
            cpu_cores=cpu_cores,
        )

        created = self.crud.create_container_from_model(container_model)
        if not created.get("success"):
            return {
                "success": False,
                "runtime": runtime_key,
                "output": f"Failed to create container: {created.get('error', 'unknown error')}",
                "exit_code": -1,
            }

        container_id = created.get("id")
        started = self.crud.start_container(container_id)
        if not started.get("success"):
            return {
                "success": False,
                "runtime": runtime_key,
                "container_id": container_id,
                "output": f"Container created but failed to start: {started.get('error', 'unknown error')}",
                "exit_code": -1,
            }

        return {
            "success": True,
            "runtime": runtime_key,
            "container_id": container_id,
            "container_name": created.get("name"),
            "image": created.get("image"),
            "status": started.get("status", "running"),
            "exit_code": None,
            "output": "Container created and started. Ready to work.",
        }

    def run_code_in_container(
        self,
        container_id: Optional[str],
        code: str,
        runtime: str,
        timeout_seconds: Optional[int] = None,
    ) -> Dict[str, Any]:
        runtime_key = (runtime or "").strip().lower()
        if runtime_key not in self._RUNTIME_CONFIG:
            return {
                "success": False,
                "container_id": container_id,
                "runtime": runtime_key,
                "output": f"Unsupported runtime: {runtime}. Supported: python, nodejs",
                "exit_code": -1,
            }

        timeout = timeout_seconds if timeout_seconds and timeout_seconds > 0 else self.default_timeout

        try:
            resolved_container_id = container_id
            if not resolved_container_id:
                resolved_container_id, discovery_error = self._discover_container_id_for_runtime(runtime_key)
                if discovery_error:
                    return {
                        "success": False,
                        "container_id": None,
                        "runtime": runtime_key,
                        "output": discovery_error,
                        "exit_code": -1,
                    }

            container = self.crud.client.containers.get(resolved_container_id)
            container.reload()
            if container.status != "running":
                return {
                    "success": False,
                    "container_id": resolved_container_id,
                    "runtime": runtime_key,
                    "output": f"Container is not running (status={container.status})",
                    "exit_code": -1,
                }

            cmd = self._RUNTIME_CONFIG[runtime_key]["exec_command"](code)
            result = container.exec_run(cmd=cmd, stdout=True, stderr=True, demux=False, tty=False, stream=False)
            exit_code = int(result.exit_code if result.exit_code is not None else -1)
            output = result.output.decode("utf-8", errors="replace") if isinstance(result.output, (bytes, bytearray)) else str(result.output)

            return {
                "success": exit_code == 0,
                "container_id": resolved_container_id,
                "runtime": runtime_key,
                "output": output,
                "exit_code": exit_code,
                "timeout_seconds": timeout,
            }
        except Exception as exc:
            return {
                "success": False,
                "container_id": container_id,
                "runtime": runtime_key,
                "output": f"Exec error: {exc}",
                "exit_code": -1,
            }

    def run_python_in_container(
        self,
        container_id: str,
        code: str,
        timeout_seconds: Optional[int] = None,
    ) -> Dict[str, Any]:
        return self.run_code_in_container(
            container_id=container_id,
            code=code,
            runtime="python",
            timeout_seconds=timeout_seconds,
        )

    def run_nodejs_in_container(
        self,
        container_id: str,
        code: str,
        timeout_seconds: Optional[int] = None,
    ) -> Dict[str, Any]:
        return self.run_code_in_container(
            container_id=container_id,
            code=code,
            runtime="nodejs",
            timeout_seconds=timeout_seconds,
        )

    def run_code_auto(
        self,
        code: str,
        runtime: str,
        timeout_seconds: Optional[int] = None,
    ) -> Dict[str, Any]:
        created = self.execute(runtime=runtime)
        if not created.get("success"):
            return created

        container_id = created.get("container_id")
        try:
            return self.run_code_in_container(
                container_id=container_id,
                code=code,
                runtime=runtime,
                timeout_seconds=timeout_seconds,
            )
        finally:
            if container_id:
                self.crud.delete_container(container_id, force=True)

    def run_python_auto(self, code: str, timeout_seconds: Optional[int] = None) -> Dict[str, Any]:
        return self.run_code_auto(code=code, runtime="python", timeout_seconds=timeout_seconds)

    def run_nodejs_auto(self, code: str, timeout_seconds: Optional[int] = None) -> Dict[str, Any]:
        return self.run_code_auto(code=code, runtime="nodejs", timeout_seconds=timeout_seconds)

    def _discover_container_id_for_runtime(self, runtime: str) -> Tuple[Optional[str], Optional[str]]:
        try:
            candidates = self.crud.client.containers.list(
                all=False,
                filters={
                    "label": [
                        "sandbox.type=code_execution",
                        f"sandbox.runtime={runtime}",
                    ]
                },
            )
        except Exception as exc:
            return None, f"Container discovery error: {exc}"

        if not candidates:
            return None, (
                f"No running sandbox container available for runtime={runtime}. "
                "Create one first via POST /sandbox/containers."
            )
        return candidates[0].id, None

    def _build_container_model(
        self,
        code: str,
        runtime: str,
        memory_mb: int,
        cpu_cores: float,
    ) -> Container:
        runtime_cfg = self._RUNTIME_CONFIG[runtime]
        host_config = HostConfig(
            binds=[],
            links=[],
            memory=max(memory_mb, 64) * 1024 * 1024,
            memorySwap=0,
            memoryReservation=0,
            nanoCpus=max(int(cpu_cores * 1_000_000_000), 100_000_000),
            cpuPercent=0,
            cpuShares=512,
            cpuPeriod=0,
            cpuRealtimePeriod=0,
            cpuRealtimeRuntime=0,
            cpuQuota=0,
            cpusetCpus="",
            cpusetMems="",
            maximumIOps=0,
            maximumIOBps=0,
            blkioWeight=0,
            blkioWeightDevice=[],
            blkioDeviceReadBps=[],
            blkioDeviceReadIOps=[],
            blkioDeviceWriteBps=[],
            blkioDeviceWriteIOps=[],
            deviceRequests=[],
            memorySwappiness=0,
            oomKillDisable=False,
            oomScoreAdj=500,
            pidMode="",
            pidsLimit=128,
            portBindings={},
            publishAllPorts=False,
            privileged=False,
            readonlyRootfs=True,
            dns=[],
            dnsOptions=[],
            dnsSearch=[],
            volumesFrom=[],
            capAdd=[],
            capDrop=["ALL"],
            groupAdd=[],
            restartPolicy=RestartPolicy(name="no", maximumRetryCount=0),
            autoRemove=False,
            networkMode="none",
            devices=[],
            ulimits=[],
            logConfig=LogConfig(type="json-file", config={}),
            securityOpt=["no-new-privileges:true"],
            storageOpt={},
            cgroupParent="",
            volumeDriver="",
            shmSize=64 * 1024 * 1024,
        )

        return Container(
            hostname="sandbox",
            domainname="",
            user="nobody",
            attachStdin=False,
            attachStdout=True,
            attachStderr=True,
            tty=False,
            openStdin=False,
            stdinOnce=False,
            env=list(runtime_cfg["env"]),
            cmd=runtime_cfg["startup_command"],
            entrypoint="",
            image=runtime_cfg["image"],
            labels={
                "sandbox.type": "code_execution",
                "sandbox.runtime": runtime,
                "sandbox.lockdown": "true",
            },
            volumes={},
            workingDir="/tmp",
            networkDisabled=True,
            exposedPorts={},
            stopSignal="SIGKILL",
            stopTimeout=2,
            hostConfig=host_config,
            networkingConfig=NetworkingConfig(
                endpointsConfig={
                    "none": EndpointConfig(ipamConfig=None, links=[], aliases=[]),
                }
            ),
        )
