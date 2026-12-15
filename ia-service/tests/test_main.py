import pytest
from fastapi.testclient import TestClient

from app.main import app

CHAVE = "k" * 40


@pytest.fixture()
def cliente(monkeypatch):
    monkeypatch.setenv("IA_CHAVE", CHAVE)
    return TestClient(app)


def test_saude_nao_exige_chave(cliente):
    assert cliente.get("/saude").json() == {"status": "ok"}


def test_calcula_imc_e_rcest(cliente):
    r = cliente.post("/v1/composicao", json={"altura": 1.65, "peso": 72.4, "barriga": 84},
                     headers={"X-Chave-Interna": CHAVE})
    assert r.status_code == 200
    corpo = r.json()
    assert corpo["imc"] == 26.59
    assert corpo["classificacaoImc"] == "Sobrepeso"
    assert corpo["relacaoCinturaAltura"] == 0.51
    assert corpo["riscoCinturaAltura"] == "Atenção"
    assert "Não constituem diagnóstico" in corpo["aviso"]


def test_exige_chave(cliente):
    corpo = {"altura": 1.65, "peso": 72.4, "barriga": 84}
    assert cliente.post("/v1/composicao", json=corpo).status_code == 401
    assert cliente.post("/v1/composicao", json=corpo, headers={"X-Chave-Interna": "errada"}).status_code == 401


def test_sem_chave_configurada_recusa(monkeypatch):
    monkeypatch.setenv("IA_CHAVE", "curta")
    r = TestClient(app).post("/v1/composicao", json={"altura": 1.65, "peso": 72.4, "barriga": 84},
                             headers={"X-Chave-Interna": "curta"})
    assert r.status_code == 503


@pytest.mark.parametrize("corpo", [
    {"altura": 0, "peso": 70, "barriga": 80},
    {"altura": 1.7, "peso": -5, "barriga": 80},
    {"altura": 1.7, "peso": 70, "barriga": 5000},
    {"altura": "abc", "peso": 70, "barriga": 80},
    {"altura": 1.7, "peso": 70, "barriga": 80, "extra": "x"},
    {"altura": 1.7, "peso": 70},
])
def test_valida_entrada(cliente, corpo):
    r = cliente.post("/v1/composicao", json=corpo, headers={"X-Chave-Interna": CHAVE})
    assert r.status_code == 422


def test_recusa_corpo_grande(cliente):
    r = cliente.post("/v1/composicao", content=b"{" + b" " * 10000 + b"}",
                     headers={"X-Chave-Interna": CHAVE, "Content-Type": "application/json"})
    assert r.status_code == 413


def test_documentacao_desligada(cliente):
    assert cliente.get("/docs").status_code == 404
    assert cliente.get("/openapi.json").status_code == 404


def test_cabecalhos(cliente):
    r = cliente.get("/saude")
    assert r.headers["X-Content-Type-Options"] == "nosniff"
