"use client";

import { useId, useState, type InputHTMLAttributes, type ReactNode } from "react";
import { IconeOlho, IconeOlhoFechado } from "./Icones";

interface CampoProps extends InputHTMLAttributes<HTMLInputElement> {
  rotulo: string;
  erro?: string;
  ajuda?: ReactNode;
}

export function Campo({ rotulo, erro, ajuda, required, id, ...resto }: CampoProps) {
  const gerado = useId();
  const campoId = id ?? gerado;
  const erroId = `${campoId}-erro`;
  return (
    <div className="campo">
      <label htmlFor={campoId}>
        {rotulo} {required && <span className="obrigatorio" aria-hidden="true">*</span>}
      </label>
      <input id={campoId} className="entrada" required={required} aria-invalid={erro ? true : undefined}
        aria-describedby={erro ? erroId : undefined} {...resto} />
      {ajuda && <span className="muted">{ajuda}</span>}
      {erro && <span id={erroId} className="erro-campo">{erro}</span>}
    </div>
  );
}

export function CampoSenha({ rotulo, erro, id, ...resto }: Omit<CampoProps, "type">) {
  const gerado = useId();
  const campoId = id ?? gerado;
  const [visivel, setVisivel] = useState(false);
  return (
    <div className="campo">
      <label htmlFor={campoId}>{rotulo}</label>
      <div className="senha-envoltorio">
        <input id={campoId} className="entrada" type={visivel ? "text" : "password"} aria-invalid={erro ? true : undefined}
          {...resto} />
        <button type="button" className="botao-icone" onClick={() => setVisivel((v) => !v)}
          aria-label={visivel ? "Ocultar senha" : "Mostrar senha"}>
          {visivel ? <IconeOlhoFechado tamanho={18} /> : <IconeOlho tamanho={18} />}
        </button>
      </div>
      {erro && <span className="erro-campo">{erro}</span>}
    </div>
  );
}

export function AreaTexto({ rotulo, erro, id, ...resto }: { rotulo: string; erro?: string } & React.TextareaHTMLAttributes<HTMLTextAreaElement>) {
  const gerado = useId();
  const campoId = id ?? gerado;
  return (
    <div className="campo">
      <label htmlFor={campoId}>{rotulo}</label>
      <textarea id={campoId} className="entrada" rows={3} aria-invalid={erro ? true : undefined} {...resto} />
      {erro && <span className="erro-campo">{erro}</span>}
    </div>
  );
}
