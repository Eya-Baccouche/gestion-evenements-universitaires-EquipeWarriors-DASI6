import asyncio
import logging
import httpx

from app.config import settings

logger = logging.getLogger("logistique.eureka")


class EurekaClient:
    def __init__(self) -> None:
        self._heartbeat_task: asyncio.Task | None = None
        self._running = False

    @property
    def app_upper(self) -> str:
        return settings.app_name.upper()

    @property
    def instance_id(self) -> str:
        return f"{settings.eureka_instance_ip_address}:{settings.app_name}:{settings.server_port}"

    def _registration_payload(self) -> dict:
        ip = settings.eureka_instance_ip_address
        port = settings.server_port
        return {
            "instance": {
                "instanceId": self.instance_id,
                "hostName": ip,
                "app": self.app_upper,
                "ipAddr": ip,
                "status": "UP",
                "overriddenStatus": "UNKNOWN",
                "port": {"$": port, "@enabled": "true"},
                "securePort": {"$": 443, "@enabled": "false"},
                "countryId": 1,
                "dataCenterInfo": {
                    "@class": "com.netflix.appinfo.InstanceInfo$DefaultDataCenterInfo",
                    "name": "MyOwn",
                },
                "leaseInfo": {
                    "renewalIntervalInSecs": 30,
                    "durationInSecs": 90,
                },
                "homePageUrl": f"http://{ip}:{port}/docs",
                "statusPageUrl": f"http://{ip}:{port}/actuator/info",
                "healthCheckUrl": f"http://{ip}:{port}/actuator/health",
                "vipAddress": settings.app_name,
                "secureVipAddress": settings.app_name,
            }
        }

    async def register(self) -> bool:
        if not settings.eureka_enabled:
            return False
        url = f"{settings.eureka_base_url}/apps/{self.app_upper}"
        try:
            async with httpx.AsyncClient(timeout=5.0) as client:
                resp = await client.post(url, json=self._registration_payload())
                if resp.status_code in (200, 204):
                    logger.info("Enregistré sur Eureka (%s) sous %s", settings.eureka_base_url, self.instance_id)
                    return True
                logger.warning("Réponse inattendue Eureka (%s) : %s", resp.status_code, resp.text)
        except Exception as exc:
            logger.warning("Impossible de joindre Eureka (%s) : %s", url, exc)
        return False

    async def _heartbeat_loop(self) -> None:
        heartbeat_url = f"{settings.eureka_base_url}/apps/{self.app_upper}/{self.instance_id}"
        while self._running:
            await asyncio.sleep(25)
            if not self._running:
                break
            try:
                async with httpx.AsyncClient(timeout=5.0) as client:
                    resp = await client.put(heartbeat_url)
                    if resp.status_code == 404:
                        logger.info("Instance absente sur Eureka, ré-enregistrement...")
                        await self.register()
                    elif resp.status_code != 200:
                        logger.warning("Heartbeat Eureka statut %s", resp.status_code)
            except Exception as exc:
                logger.warning("Échec heartbeat Eureka : %s", exc)

    async def start(self) -> None:
        if not settings.eureka_enabled:
            logger.info("Enregistrement Eureka désactivé (EUREKA_ENABLED=false)")
            return
        self._running = True
        await self.register()
        self._heartbeat_task = asyncio.create_task(self._heartbeat_loop())

    async def stop(self) -> None:
        self._running = False
        if self._heartbeat_task:
            self._heartbeat_task.cancel()
            try:
                await self._heartbeat_task
            except asyncio.CancelledError:
                pass
        if not settings.eureka_enabled:
            return
        url = f"{settings.eureka_base_url}/apps/{self.app_upper}/{self.instance_id}"
        try:
            async with httpx.AsyncClient(timeout=3.0) as client:
                await client.delete(url)
                logger.info("Désenregistré proprement de Eureka (%s)", self.instance_id)
        except Exception:
            pass

    def discover_service_url(self, service_name: str, fallback_url: str) -> str:
        """Découvre dynamiquement l'URL d'un microservice via Eureka avec fallback local."""
        if not settings.eureka_enabled:
            return fallback_url
        url = f"{settings.eureka_base_url}/apps/{service_name.upper()}"
        try:
            with httpx.Client(timeout=3.0) as client:
                resp = client.get(url, headers={"Accept": "application/json"})
                if resp.status_code == 200:
                    data = resp.json()
                    instances = data.get("application", {}).get("instance", [])
                    if isinstance(instances, dict):
                        instances = [instances]
                    for inst in instances:
                        if inst.get("status") == "UP":
                            ip = inst.get("ipAddr") or inst.get("hostName")
                            port = inst.get("port", {}).get("$")
                            if ip and port:
                                return f"http://{ip}:{port}"
        except Exception as exc:
            logger.debug("Découverte Eureka indisponible pour %s (%s), fallback %s", service_name, exc, fallback_url)
        return fallback_url


eureka_client = EurekaClient()
