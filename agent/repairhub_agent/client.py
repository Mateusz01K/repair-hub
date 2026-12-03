"""Sends reports to the RepairHub API."""
from __future__ import annotations

from typing import Any, Dict, Optional

import requests


class AgentError(Exception):
    pass


def post_diagnostics(api_url: str, api_key: Optional[str], order: str, report: Dict[str, Any],
                     session: Optional[requests.Session] = None, timeout: float = 10.0) -> Dict[str, Any]:
    if not api_key:
        raise AgentError("No API key: set REPAIRHUB_API_KEY or pass --api-key")
    http = session or requests.Session()
    url = f"{api_url.rstrip('/')}/api/orders/{order}/diagnostics"
    try:
        response = http.post(url, json=report, headers={"X-Api-Key": api_key}, timeout=timeout)
    except requests.RequestException as error:
        raise AgentError(f"Cannot reach {api_url}: {error}") from error
    if response.status_code >= 400:
        try:
            detail = response.json().get("detail") or response.text
        except ValueError:
            detail = response.text
        raise AgentError(f"API answered {response.status_code}: {detail}".strip())
    return response.json()
