from typing import Dict, List, Optional, Any
from datetime import datetime
from pydantic import BaseModel

class BlkioDevice(BaseModel):
    pass

class DeviceRequest(BaseModel):
    driver: str
    count: int
    deviceIds: List[str]
    capabilities: List[List[str]]
    options: Dict[str, str]

class PortBinding(BaseModel):
    hostPort: str

class RestartPolicy(BaseModel):
    name: str
    maximumRetryCount: int

class LogConfig(BaseModel):
    type: str
    config: Dict[str, Any]

class HostConfig(BaseModel):
    binds: List[str]
    links: List[str]
    memory: int
    memorySwap: int
    memoryReservation: int
    nanoCpus: int
    cpuPercent: int
    cpuShares: int
    cpuPeriod: int
    cpuRealtimePeriod: int
    cpuRealtimeRuntime: int
    cpuQuota: int
    cpusetCpus: str
    cpusetMems: str
    maximumIOps: int
    maximumIOBps: int
    blkioWeight: int
    blkioWeightDevice: List[BlkioDevice]
    blkioDeviceReadBps: List[BlkioDevice]
    blkioDeviceReadIOps: List[BlkioDevice]
    blkioDeviceWriteBps: List[BlkioDevice]
    blkioDeviceWriteIOps: List[BlkioDevice]
    deviceRequests: List[DeviceRequest]
    memorySwappiness: int
    oomKillDisable: bool
    oomScoreAdj: int
    pidMode: str
    pidsLimit: int
    portBindings: Dict[str, List[PortBinding]]
    publishAllPorts: bool
    privileged: bool
    readonlyRootfs: bool
    dns: List[str]
    dnsOptions: List[str]
    dnsSearch: List[str]
    volumesFrom: List[str]
    capAdd: List[str]
    capDrop: List[str]
    groupAdd: List[str]
    restartPolicy: RestartPolicy
    autoRemove: bool
    networkMode: str
    devices: List[Any]
    ulimits: List[Any]
    logConfig: LogConfig
    securityOpt: List[str]
    storageOpt: Dict[str, Any]
    cgroupParent: str
    volumeDriver: str
    shmSize: int

class IPAMConfig(BaseModel):
    ipv4Address: str
    ipv6Address: str
    linkLocalIPs: List[str]

class EndpointConfig(BaseModel):
    ipamConfig: Optional[IPAMConfig] = None
    links: List[str]
    aliases: List[str]

class NetworkingConfig(BaseModel):
    endpointsConfig: Dict[str, EndpointConfig]

class Container(BaseModel):
    hostname: str
    domainname: str
    user: str
    attachStdin: bool
    attachStdout: bool
    attachStderr: bool
    tty: bool
    openStdin: bool
    stdinOnce: bool
    env: List[str]
    cmd: List[str]
    entrypoint: str
    image: str
    labels: Dict[str, str]
    volumes: Dict[str, Dict[Any, Any]]
    workingDir: str
    networkDisabled: bool
    exposedPorts: Dict[str, Dict[Any, Any]]
    stopSignal: str
    stopTimeout: int
    hostConfig: HostConfig
    networkingConfig: NetworkingConfig
