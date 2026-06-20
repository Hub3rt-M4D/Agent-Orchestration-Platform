import docker
from typing import Dict, List, Optional, Any
from datetime import datetime
import json
from pydantic import BaseModel

from models.container import Container, DeviceRequest, PortBinding, RestartPolicy, LogConfig, HostConfig,IPAMConfig, EndpointConfig, NetworkingConfig

class DockerContainerCRUD:
    """
    CRUD para contenedores Docker usando modelos Pydantic
    """
    
    def __init__(self):
        self.client = docker.from_env()

    def _ensure_image_available(self, image: str) -> None:
        images = getattr(self.client, "images", None)
        if images is None:
            return

        try:
            images.get(image)
        except Exception:
            images.pull(image)
    
    def create_container_from_model(self, container_model: Container) -> Dict[str, Any]:
        """
        Crea un contenedor usando el modelo Container
        
        Args:
            container_model: Instancia del modelo Container
        
        Returns:
            Información del contenedor creado
        """
        try:
            self._ensure_image_available(container_model.image)

            # Preparar configuración del host
            hc = container_model.hostConfig
            
            # Configurar host config para Docker SDK
            host_config = self.client.api.create_host_config(
                binds=hc.binds if hc.binds else None,
                links=hc.links if hc.links else None,
                mem_limit=hc.memory if hc.memory > 0 else None,
                memswap_limit=hc.memorySwap if hc.memorySwap > 0 else None,
                mem_reservation=hc.memoryReservation if hc.memoryReservation > 0 else None,
                nano_cpus=hc.nanoCpus if hc.nanoCpus > 0 else None,
                cpu_percent=hc.cpuPercent if hc.cpuPercent > 0 else None,
                cpu_shares=hc.cpuShares if hc.cpuShares > 0 else None,
                cpu_period=hc.cpuPeriod if hc.cpuPeriod > 0 else None,
                cpu_quota=hc.cpuQuota if hc.cpuQuota > 0 else None,
                cpuset_cpus=hc.cpusetCpus if hc.cpusetCpus else None,
                cpuset_mems=hc.cpusetMems if hc.cpusetMems else None,
                blkio_weight=hc.blkioWeight if hc.blkioWeight > 0 else None,
                mem_swappiness=hc.memorySwappiness if hc.memorySwappiness > 0 else None,
                oom_kill_disable=hc.oomKillDisable,
                oom_score_adj=hc.oomScoreAdj,
                pid_mode=hc.pidMode if hc.pidMode else None,
                pids_limit=hc.pidsLimit if hc.pidsLimit > 0 else None,
                publish_all_ports=hc.publishAllPorts,
                privileged=hc.privileged,
                read_only=hc.readonlyRootfs,
                dns=hc.dns if hc.dns else None,
                dns_opt=hc.dnsOptions if hc.dnsOptions else None,
                dns_search=hc.dnsSearch if hc.dnsSearch else None,
                volumes_from=hc.volumesFrom if hc.volumesFrom else None,
                cap_add=hc.capAdd if hc.capAdd else None,
                cap_drop=hc.capDrop if hc.capDrop else None,
                group_add=hc.groupAdd if hc.groupAdd else None,
                auto_remove=hc.autoRemove,
                network_mode=hc.networkMode if hc.networkMode else None,
                security_opt=hc.securityOpt if hc.securityOpt else None,
                shm_size=hc.shmSize if hc.shmSize > 0 else None,
                log_config=hc.logConfig.model_dump() if hc.logConfig else None,
                restart_policy=hc.restartPolicy.model_dump() if hc.restartPolicy else None
            )
            
            # Configurar networking
            networking_config = None
            if container_model.networkingConfig and container_model.networkingConfig.endpointsConfig:
                endpoints = {}
                for name, endpoint in container_model.networkingConfig.endpointsConfig.items():
                    endpoint_kwargs = {}
                    if endpoint.links:
                        endpoint_kwargs['links'] = endpoint.links
                    if endpoint.aliases:
                        endpoint_kwargs['aliases'] = endpoint.aliases
                    if endpoint.ipamConfig:
                        endpoint_kwargs['ipam_config'] = {
                            'IPv4Address': endpoint.ipamConfig.ipv4Address,
                            'IPv6Address': endpoint.ipamConfig.ipv6Address,
                            'LinkLocalIPs': endpoint.ipamConfig.linkLocalIPs
                        }
                    endpoints[name] = self.client.api.create_endpoint_config(**endpoint_kwargs)
                networking_config = self.client.api.create_networking_config(endpoints)
            
            # Crear contenedor usando la API de bajo nivel para soportar
            # host_config y networking_config de forma consistente.
            created = self.client.api.create_container(
                image=container_model.image,
                command=container_model.cmd,
                name=None,  # Docker asignará nombre automático
                hostname=container_model.hostname if container_model.hostname else None,
                user=container_model.user if container_model.user else None,
                environment=container_model.env if container_model.env else None,
                labels=container_model.labels if container_model.labels else None,
                volumes=container_model.volumes if container_model.volumes else None,
                working_dir=container_model.workingDir if container_model.workingDir else None,
                tty=container_model.tty,
                stdin_open=container_model.openStdin,
                ports=container_model.exposedPorts if container_model.exposedPorts else None,
                host_config=host_config,
                networking_config=networking_config,
                stop_signal=container_model.stopSignal if container_model.stopSignal else None,
                stop_timeout=container_model.stopTimeout if container_model.stopTimeout > 0 else None
            )
            container = self.client.containers.get(created["Id"])
            
            image_ref = None
            if getattr(container, "image", None) is not None:
                # Docker SDK exposes an Image object; return JSON-safe fields.
                image_ref = (getattr(container.image, "tags", None) or [None])[0] or getattr(container.image, "id", None)

            return {
                'success': True,
                'id': container.id,
                'name': container.name,
                'image': image_ref,
                'status': container.status
            }
            
        except Exception as e:
            return {
                'success': False,
                'error': str(e)
            }
    
    def get_container_as_model(self, container_id: str) -> Dict[str, Any]:
        """Obtiene un contenedor y lo convierte al modelo Container"""
        try:
            container = self.client.containers.get(container_id)
            attrs = container.attrs
            
            # Construir HostConfig
            host_config = HostConfig(
                binds=attrs.get('HostConfig', {}).get('Binds', []),
                links=attrs.get('HostConfig', {}).get('Links', []),
                memory=attrs.get('HostConfig', {}).get('Memory', 0),
                memorySwap=attrs.get('HostConfig', {}).get('MemorySwap', 0),
                memoryReservation=attrs.get('HostConfig', {}).get('MemoryReservation', 0),
                nanoCpus=attrs.get('HostConfig', {}).get('NanoCpus', 0),
                cpuPercent=attrs.get('HostConfig', {}).get('CpuPercent', 0),
                cpuShares=attrs.get('HostConfig', {}).get('CpuShares', 0),
                cpuPeriod=attrs.get('HostConfig', {}).get('CpuPeriod', 0),
                cpuRealtimePeriod=attrs.get('HostConfig', {}).get('CpuRealtimePeriod', 0),
                cpuRealtimeRuntime=attrs.get('HostConfig', {}).get('CpuRealtimeRuntime', 0),
                cpuQuota=attrs.get('HostConfig', {}).get('CpuQuota', 0),
                cpusetCpus=attrs.get('HostConfig', {}).get('CpusetCpus', ''),
                cpusetMems=attrs.get('HostConfig', {}).get('CpusetMems', ''),
                maximumIOps=0,
                maximumIOBps=0,
                blkioWeight=attrs.get('HostConfig', {}).get('BlkioWeight', 0),
                blkioWeightDevice=[],
                blkioDeviceReadBps=[],
                blkioDeviceReadIOps=[],
                blkioDeviceWriteBps=[],
                blkioDeviceWriteIOps=[],
                deviceRequests=[],
                memorySwappiness=attrs.get('HostConfig', {}).get('MemorySwappiness', 0),
                oomKillDisable=attrs.get('HostConfig', {}).get('OomKillDisable', False),
                oomScoreAdj=attrs.get('HostConfig', {}).get('OomScoreAdj', 0),
                pidMode=attrs.get('HostConfig', {}).get('PidMode', ''),
                pidsLimit=attrs.get('HostConfig', {}).get('PidsLimit', 0),
                portBindings={},
                publishAllPorts=attrs.get('HostConfig', {}).get('PublishAllPorts', False),
                privileged=attrs.get('HostConfig', {}).get('Privileged', False),
                readonlyRootfs=attrs.get('HostConfig', {}).get('ReadonlyRootfs', False),
                dns=attrs.get('HostConfig', {}).get('Dns', []),
                dnsOptions=attrs.get('HostConfig', {}).get('DnsOptions', []),
                dnsSearch=attrs.get('HostConfig', {}).get('DnsSearch', []),
                volumesFrom=attrs.get('HostConfig', {}).get('VolumesFrom', []),
                capAdd=attrs.get('HostConfig', {}).get('CapAdd', []),
                capDrop=attrs.get('HostConfig', {}).get('CapDrop', []),
                groupAdd=attrs.get('HostConfig', {}).get('GroupAdd', []),
                restartPolicy=RestartPolicy(
                    name=attrs.get('HostConfig', {}).get('RestartPolicy', {}).get('Name', ''),
                    maximumRetryCount=attrs.get('HostConfig', {}).get('RestartPolicy', {}).get('MaximumRetryCount', 0)
                ),
                autoRemove=attrs.get('HostConfig', {}).get('AutoRemove', False),
                networkMode=attrs.get('HostConfig', {}).get('NetworkMode', ''),
                devices=attrs.get('HostConfig', {}).get('Devices', []),
                ulimits=attrs.get('HostConfig', {}).get('Ulimits', []),
                logConfig=LogConfig(
                    type=attrs.get('HostConfig', {}).get('LogConfig', {}).get('Type', ''),
                    config=attrs.get('HostConfig', {}).get('LogConfig', {}).get('Config', {})
                ),
                securityOpt=attrs.get('HostConfig', {}).get('SecurityOpt', []),
                storageOpt=attrs.get('HostConfig', {}).get('StorageOpt', {}),
                cgroupParent=attrs.get('HostConfig', {}).get('CgroupParent', ''),
                volumeDriver=attrs.get('HostConfig', {}).get('VolumeDriver', ''),
                shmSize=attrs.get('HostConfig', {}).get('ShmSize', 0)
            )
            
            # Construir NetworkingConfig
            networking_config = NetworkingConfig(endpointsConfig={})
            
            # Construir Container
            container_model = Container(
                hostname=attrs.get('Config', {}).get('Hostname', ''),
                domainname=attrs.get('Config', {}).get('Domainname', ''),
                user=attrs.get('Config', {}).get('User', ''),
                attachStdin=attrs.get('Config', {}).get('AttachStdin', False),
                attachStdout=attrs.get('Config', {}).get('AttachStdout', False),
                attachStderr=attrs.get('Config', {}).get('AttachStderr', False),
                tty=attrs.get('Config', {}).get('Tty', False),
                openStdin=attrs.get('Config', {}).get('OpenStdin', False),
                stdinOnce=attrs.get('Config', {}).get('StdinOnce', False),
                env=attrs.get('Config', {}).get('Env', []),
                cmd=attrs.get('Config', {}).get('Cmd', []),
                entrypoint=attrs.get('Config', {}).get('Entrypoint', ''),
                image=attrs.get('Config', {}).get('Image', ''),
                labels=attrs.get('Config', {}).get('Labels', {}),
                volumes=attrs.get('Config', {}).get('Volumes', {}),
                workingDir=attrs.get('Config', {}).get('WorkingDir', ''),
                networkDisabled=attrs.get('Config', {}).get('NetworkDisabled', False),
                exposedPorts=attrs.get('Config', {}).get('ExposedPorts', {}),
                stopSignal=attrs.get('Config', {}).get('StopSignal', ''),
                stopTimeout=attrs.get('Config', {}).get('StopTimeout', 0),
                hostConfig=host_config,
                networkingConfig=networking_config
            )
            
            return {
                'success': True,
                'container': container_model,
                'id': container.id,
                'name': container.name,
                'status': container.status
            }
            
        except Exception as e:
            return {
                'success': False,
                'error': str(e)
            }
    
    def start_container(self, container_id: str) -> Dict[str, Any]:
        """Inicia un contenedor"""
        try:
            container = self.client.containers.get(container_id)
            container.start()
            return {'success': True, 'id': container_id, 'status': container.status}
        except Exception as e:
            return {'success': False, 'error': str(e)}
    
    def stop_container(self, container_id: str, timeout: int = 10) -> Dict[str, Any]:
        """Detiene un contenedor"""
        try:
            container = self.client.containers.get(container_id)
            container.stop(timeout=timeout)
            return {'success': True, 'id': container_id, 'status': container.status}
        except Exception as e:
            return {'success': False, 'error': str(e)}
    
    def delete_container(self, container_id: str, force: bool = False) -> Dict[str, Any]:
        """Elimina un contenedor"""
        try:
            container = self.client.containers.get(container_id)
            container.remove(force=force)
            return {'success': True, 'id': container_id, 'deleted': True}
        except Exception as e:
            return {'success': False, 'error': str(e)}
    
    def list_containers(self, all: bool = True) -> List[Dict[str, Any]]:
        """Lista todos los contenedores"""
        try:
            containers = self.client.containers.list(all=all)
            return [{
                'id': c.id,
                'name': c.name,
                'image': c.image.tags[0] if c.image.tags else str(c.image),
                'status': c.status
            } for c in containers]
        except Exception as e:
            return [{'success': False, 'error': str(e)}]
