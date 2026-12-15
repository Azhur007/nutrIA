"""Serviço de IA da nutrIA.

Versão inicial: calcula indicadores antropométricos (IMC e relação cintura/estatura) a partir das
medidas enviadas pela API. A estimativa por fotos (MediaPipe/OpenCV/PyTorch) entra neste mesmo
contrato em uma próxima etapa. É um serviço interno: só responde com a chave compartilhada.
"""
import hmac
import os
from decimal import ROUND_HALF_UP, Decimal
from typing import Annotated

from fastapi import Depends, FastAPI, Header, HTTPException, Request
from fastapi.responses import JSONResponse
from pydantic import BaseModel, ConfigDict, Field, PlainSerializer
from pydantic.alias_generators import to_camel

AVISO = "Indicadores calculados automaticamente (IMC e relação cintura/altura), apenas para acompanhamento. Não constituem diagnóstico clínico."
TAMANHO_MAXIMO_CORPO = 4096
DUAS_CASAS = Decimal("0.01")
Numero = Annotated[Decimal, PlainSerializer(float, return_type=float, when_used="json")]

app = FastAPI(title="nutrIA - serviço de IA", docs_url=None, redoc_url=None, openapi_url=None)


class Pedido(BaseModel):
    model_config = ConfigDict(extra="forbid")

    altura: Decimal = Field(ge=Decimal("0.5"), le=Decimal("2.6"), description="Altura em metros")
    peso: Decimal = Field(ge=Decimal("20"), le=Decimal("400"), description="Peso em kg")
    barriga: Decimal = Field(ge=Decimal("20"), le=Decimal("300"), description="Circunferência da barriga em cm")


class Composicao(BaseModel):
    model_config = ConfigDict(alias_generator=to_camel, populate_by_name=True)

    imc: Numero
    classificacao_imc: str
    relacao_cintura_altura: Numero
    risco_cintura_altura: str
    fonte: str
    aviso: str


def classificar_imc(imc: Decimal) -> str:
    faixas = [(Decimal("18.5"), "Abaixo do peso"), (Decimal("25"), "Peso adequado"), (Decimal("30"), "Sobrepeso"),
              (Decimal("35"), "Obesidade grau I"), (Decimal("40"), "Obesidade grau II")]
    for limite, rotulo in faixas:
        if imc < limite:
            return rotulo
    return "Obesidade grau III"


def classificar_rcest(rcest: Decimal) -> str:
    if rcest < Decimal("0.5"):
        return "Adequada"
    if rcest < Decimal("0.6"):
        return "Atenção"
    return "Elevada"


def calcular(pedido: Pedido) -> Composicao:
    imc = (pedido.peso / (pedido.altura * pedido.altura)).quantize(DUAS_CASAS, rounding=ROUND_HALF_UP)
    rcest = (pedido.barriga / (pedido.altura * 100)).quantize(DUAS_CASAS, rounding=ROUND_HALF_UP)
    return Composicao(imc=imc, classificacao_imc=classificar_imc(imc), relacao_cintura_altura=rcest,
                      risco_cintura_altura=classificar_rcest(rcest), fonte="ia-service", aviso=AVISO)


def exigir_chave(x_chave_interna: str = Header(default="", alias="X-Chave-Interna")) -> None:
    esperada = os.environ.get("IA_CHAVE", "")
    if len(esperada) < 32:
        raise HTTPException(status_code=503, detail="Serviço sem chave configurada.")
    if not hmac.compare_digest(x_chave_interna.encode(), esperada.encode()):
        raise HTTPException(status_code=401, detail="Não autorizado.")


@app.middleware("http")
async def limitar_e_proteger(request: Request, call_next):
    tamanho = request.headers.get("content-length")
    if tamanho is not None and (not tamanho.isdigit() or int(tamanho) > TAMANHO_MAXIMO_CORPO):
        return JSONResponse(status_code=413, content={"detail": "Requisição muito grande."})
    resposta = await call_next(request)
    resposta.headers["X-Content-Type-Options"] = "nosniff"
    resposta.headers["Cache-Control"] = "no-store"
    return resposta


@app.get("/saude")
def saude() -> dict:
    return {"status": "ok"}


@app.post("/v1/composicao", response_model=Composicao, dependencies=[Depends(exigir_chave)])
def composicao(pedido: Pedido) -> Composicao:
    return calcular(pedido)
