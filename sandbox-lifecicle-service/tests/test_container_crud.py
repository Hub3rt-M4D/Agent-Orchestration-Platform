from pathlib import Path
import sys
from types import SimpleNamespace
from unittest.mock import Mock


SERVICE_ROOT = Path(__file__).resolve().parents[1]
if str(SERVICE_ROOT) not in sys.path:
    sys.path.insert(0, str(SERVICE_ROOT))

from docker.container_crud import DockerContainerCRUD
from models.container import (
    Container,
    EndpointConfig,
    HostConfig,
    LogConfig,
    NetworkingConfig,
    RestartPolicy,
)


def build_container_model() -> Container:
    host_config = HostConfig(
        binds=[],
        links=[],
        memory=256 * 1024 * 1024,
        memorySwap=0,
        memoryReservation=0,
        nanoCpus=500_000_000,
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
        oomScoreAdj=0,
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
        env=["PYTHONUNBUFFERED=1"],
        cmd=["python", "-c", "print('ok')"],
        entrypoint="",
        image="python:3.11-slim",
        labels={"sandbox.type": "code_execution"},
        volumes={},
        workingDir="/tmp",
        networkDisabled=True,
        exposedPorts={},
        stopSignal="SIGKILL",
        stopTimeout=2,
        hostConfig=host_config,
        networkingConfig=NetworkingConfig(
            endpointsConfig={"none": EndpointConfig(ipamConfig=None, links=[], aliases=[])}
        ),
    )


def test_create_container_from_model_success(monkeypatch):
    fake_images = SimpleNamespace(
        get=Mock(return_value=SimpleNamespace()),
        pull=Mock(),
    )
    fake_api = SimpleNamespace(
        create_host_config=Mock(return_value={"host": "cfg"}),
        create_endpoint_config=Mock(return_value={"endpoint": "cfg"}),
        create_networking_config=Mock(return_value={"net": "cfg"}),
        create_container=Mock(return_value={"Id": "abc123"}),
    )
    fake_created = SimpleNamespace(id="abc123", name="sandbox-1", image="python:3.11-slim", status="created")
    fake_containers = SimpleNamespace(get=Mock(return_value=fake_created))
    fake_client = SimpleNamespace(api=fake_api, containers=fake_containers, images=fake_images)

    import docker.container_crud as crud_module

    monkeypatch.setattr(crud_module.docker, "from_env", Mock(return_value=fake_client))
    crud = DockerContainerCRUD()

    result = crud.create_container_from_model(build_container_model())

    assert result["success"] is True
    assert result["id"] == "abc123"
    fake_images.get.assert_called_once_with("python:3.11-slim")
    fake_images.pull.assert_not_called()
    assert fake_api.create_container.call_count == 1
    assert fake_containers.get.call_count == 1


def test_create_container_from_model_pulls_missing_image(monkeypatch):
    fake_images = SimpleNamespace(
        get=Mock(side_effect=Exception("missing image")),
        pull=Mock(return_value=SimpleNamespace()),
    )
    fake_api = SimpleNamespace(
        create_host_config=Mock(return_value={"host": "cfg"}),
        create_endpoint_config=Mock(return_value={"endpoint": "cfg"}),
        create_networking_config=Mock(return_value={"net": "cfg"}),
        create_container=Mock(return_value={"Id": "abc123"}),
    )
    fake_created = SimpleNamespace(id="abc123", name="sandbox-1", image="python:3.11-slim", status="created")
    fake_containers = SimpleNamespace(get=Mock(return_value=fake_created))
    fake_client = SimpleNamespace(api=fake_api, containers=fake_containers, images=fake_images)

    import docker.container_crud as crud_module

    monkeypatch.setattr(crud_module.docker, "from_env", Mock(return_value=fake_client))
    crud = DockerContainerCRUD()

    result = crud.create_container_from_model(build_container_model())

    assert result["success"] is True
    fake_images.get.assert_called_once_with("python:3.11-slim")
    fake_images.pull.assert_called_once_with("python:3.11-slim")


def test_start_stop_delete_and_list(monkeypatch):
    c1 = SimpleNamespace(
        id="id1",
        name="sandbox-a",
        image=SimpleNamespace(tags=["python:3.11-slim"]),
        status="running",
        start=Mock(),
        stop=Mock(),
        remove=Mock(),
    )
    c2 = SimpleNamespace(id="id2", name="sandbox-b", image=SimpleNamespace(tags=[]), status="exited")
    fake_containers = SimpleNamespace(
        get=Mock(return_value=c1),
        list=Mock(return_value=[c1, c2]),
    )
    fake_client = SimpleNamespace(containers=fake_containers, api=SimpleNamespace())

    import docker.container_crud as crud_module

    monkeypatch.setattr(crud_module.docker, "from_env", Mock(return_value=fake_client))
    crud = DockerContainerCRUD()

    started = crud.start_container("id1")
    stopped = crud.stop_container("id1", timeout=3)
    deleted = crud.delete_container("id1", force=True)
    listed = crud.list_containers(all=True)

    assert started["success"] is True
    assert stopped["success"] is True
    assert deleted["success"] is True
    assert isinstance(listed, list) and len(listed) == 2
    c1.start.assert_called_once()
    c1.stop.assert_called_once_with(timeout=3)
    c1.remove.assert_called_once_with(force=True)
