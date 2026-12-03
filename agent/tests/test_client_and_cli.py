import json

import pytest
import responses

from repairhub_agent import cli
from repairhub_agent.client import AgentError, post_diagnostics
from repairhub_agent.config import load_settings, read_env_file

API = "http://api.test"


@responses.activate
def test_posts_report_with_api_key():
    responses.post(f"{API}/api/orders/WO-2026-0007/diagnostics",
                   json={"id": 5, "orderNumber": "WO-2026-0007", "overallResult": "PASS"}, status=201)
    saved = post_diagnostics(API, "key-1", "WO-2026-0007", {"source": "PC_AGENT"})
    assert saved["id"] == 5
    request = responses.calls[0].request
    assert request.headers["X-Api-Key"] == "key-1"
    assert json.loads(request.body) == {"source": "PC_AGENT"}


@responses.activate
def test_api_error_detail_is_reported():
    responses.post(f"{API}/api/orders/WO-1/diagnostics", json={"detail": "Work order WO-1 not found"}, status=404)
    with pytest.raises(AgentError, match="404: Work order WO-1 not found"):
        post_diagnostics(API, "key", "WO-1", {})


def test_missing_api_key_is_an_error():
    with pytest.raises(AgentError, match="No API key"):
        post_diagnostics(API, None, "WO-1", {})


def test_env_file_and_overrides(tmp_path, monkeypatch):
    monkeypatch.delenv("REPAIRHUB_API_URL", raising=False)
    monkeypatch.delenv("REPAIRHUB_API_KEY", raising=False)
    monkeypatch.delenv("MACHINE_API_KEY", raising=False)
    env = tmp_path / ".env"
    env.write_text('# comment\nREPAIRHUB_API_URL=http://x:1/\nMACHINE_API_KEY="abc"\n', encoding="utf-8")
    assert read_env_file(env)["MACHINE_API_KEY"] == "abc"
    settings = load_settings(env_file=env)
    assert settings.api_url == "http://x:1"
    assert settings.api_key == "abc"
    assert load_settings(api_url="http://y", env_file=env).api_url == "http://y"


def test_cli_dry_run_prints_report(monkeypatch, capsys, snapshot):
    monkeypatch.setattr(cli, "collect", lambda: snapshot)
    assert cli.main(["--dry-run"]) == 0
    report = json.loads(capsys.readouterr().out)
    assert report["source"] == "PC_AGENT"
    assert report["overallResult"] == "PASS"
    assert len(report["payload"]["checks"]) == 7


def test_cli_requires_order_without_dry_run():
    with pytest.raises(SystemExit):
        cli.main([])


@responses.activate
def test_cli_sends_report(monkeypatch, snapshot):
    monkeypatch.setattr(cli, "collect", lambda: snapshot)
    monkeypatch.setenv("REPAIRHUB_API_URL", API)
    monkeypatch.setenv("REPAIRHUB_API_KEY", "k")
    responses.post(f"{API}/api/orders/WO-2026-0001/diagnostics",
                   json={"id": 1, "orderNumber": "WO-2026-0001"}, status=201)
    assert cli.main(["--order", "WO-2026-0001"]) == 0
