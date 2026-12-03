"""Settings from environment variables, optionally loaded from a .env file."""
from __future__ import annotations

import os
from dataclasses import dataclass
from pathlib import Path
from typing import Dict, Optional

DEFAULT_API_URL = "http://localhost:8280"


def read_env_file(path: Path) -> Dict[str, str]:
    """Parses KEY=VALUE lines; ignores comments and blank lines."""
    values: Dict[str, str] = {}
    if not path.is_file():
        return values
    for raw in path.read_text(encoding="utf-8").splitlines():
        line = raw.strip()
        if not line or line.startswith("#") or "=" not in line:
            continue
        key, value = line.split("=", 1)
        values[key.strip()] = value.strip().strip('"').strip("'")
    return values


@dataclass
class Settings:
    api_url: str
    api_key: Optional[str]


def load_settings(api_url: Optional[str] = None, api_key: Optional[str] = None,
                  env_file: Path = Path(".env")) -> Settings:
    file_values = read_env_file(env_file)

    def pick(name: str) -> Optional[str]:
        return os.environ.get(name) or file_values.get(name)

    return Settings(
        api_url=(api_url or pick("REPAIRHUB_API_URL") or DEFAULT_API_URL).rstrip("/"),
        api_key=api_key or pick("REPAIRHUB_API_KEY") or pick("MACHINE_API_KEY"),
    )
