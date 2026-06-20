"""Docker integration package for sandbox lifecycle service."""

from __future__ import annotations

import importlib.machinery
import importlib.util
import os
import sys
from types import SimpleNamespace
from typing import Any


class _DockerUnavailableClient:
    """Fallback client used when docker SDK is not installed."""

    def __init__(self, error: Exception):
        self._error = error
        self.api = SimpleNamespace(
            create_host_config=self._raise,
            create_endpoint_config=self._raise,
            create_networking_config=self._raise,
        )
        self.containers = SimpleNamespace(
            create=self._raise,
            get=self._raise,
            list=self._raise,
        )

    def ping(self) -> bool:
        raise RuntimeError(f"Docker SDK unavailable: {self._error}") from self._error

    def _raise(self, *args: Any, **kwargs: Any):
        raise RuntimeError(f"Docker SDK unavailable: {self._error}") from self._error


def from_env():
    """
    Resolve a Docker client.
    """
    try:
        current_pkg_dir = os.path.dirname(__file__)
        project_root = os.path.dirname(current_pkg_dir)
        blocked_paths = {
            os.path.abspath(project_root),
            os.path.abspath(""),
        }
        search_paths = [p for p in sys.path if os.path.abspath(p) not in blocked_paths]
        spec = importlib.machinery.PathFinder.find_spec("docker", search_paths)
        if spec is None or spec.loader is None:
            raise ModuleNotFoundError("No module named 'docker' in site-packages")

        docker_sdk = importlib.util.module_from_spec(spec)
        # Register the SDK module under the canonical package name so its
        # internal imports (e.g. docker.api.*) resolve correctly.
        previous_docker = sys.modules.get("docker")
        try:
            sys.modules["docker"] = docker_sdk
            spec.loader.exec_module(docker_sdk)
        finally:
            if previous_docker is not None:
                sys.modules["docker"] = previous_docker
            else:
                sys.modules.pop("docker", None)

        if hasattr(docker_sdk, "from_env"):
            return docker_sdk.from_env()
        if hasattr(docker_sdk, "client") and hasattr(docker_sdk.client, "from_env"):
            return docker_sdk.client.from_env()
        raise AttributeError("docker SDK module does not expose from_env")
    except Exception as import_error:
        return _DockerUnavailableClient(import_error)
