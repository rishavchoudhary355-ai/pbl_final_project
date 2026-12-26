"""Only Spring Boot may call the ML endpoints: it must send the shared secret in X-ML-API-Key."""
import hmac

from fastapi import Request

from .errors import MlError


async def require_api_key(request: Request) -> None:
    expected: str = request.app.state.settings.api_key
    supplied = request.headers.get("X-ML-API-Key", "")
    if not hmac.compare_digest(supplied.encode(), expected.encode()):
        raise MlError(401, "UNAUTHORIZED", "Missing or invalid X-ML-API-Key")
