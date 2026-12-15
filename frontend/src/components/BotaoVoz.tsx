"use client";

import { useEffect, useRef, useState, useSyncExternalStore } from "react";
import { useRouter } from "next/navigation";
import { interpretar } from "@/lib/voz";
import { IconeMicrofone } from "./Icones";

interface ResultadoVoz {
  results: ArrayLike<ArrayLike<{ transcript: string }>>;
}

interface Reconhecimento {
  lang: string;
  interimResults: boolean;
  maxAlternatives: number;
  onresult: ((evento: ResultadoVoz) => void) | null;
  onend: (() => void) | null;
  onerror: (() => void) | null;
  start: () => void;
  stop: () => void;
}

type Construtor = new () => Reconhecimento;

function obterConstrutor(): Construtor | null {
  if (typeof window === "undefined") return null;
  const w = window as unknown as { SpeechRecognition?: Construtor; webkitSpeechRecognition?: Construtor };
  return w.SpeechRecognition ?? w.webkitSpeechRecognition ?? null;
}

export function BotaoVoz({ aoSair }: { aoSair: () => void }) {
  const router = useRouter();
  const [ouvindo, setOuvindo] = useState(false);
  const [mensagem, setMensagem] = useState("");
  const suportado = useSyncExternalStore(
    () => () => {},
    () => obterConstrutor() !== null,
    () => false,
  );
  const reconhecimento = useRef<Reconhecimento | null>(null);

  useEffect(() => {
    const atual = reconhecimento;
    return () => atual.current?.stop();
  }, []);

  function alternar() {
    const Classe = obterConstrutor();
    if (!Classe) return;
    if (ouvindo) {
      reconhecimento.current?.stop();
      return;
    }
    const r = new Classe();
    r.lang = "pt-BR";
    r.interimResults = false;
    r.maxAlternatives = 1;
    r.onresult = (evento) => {
      const frase = evento.results[0]?.[0]?.transcript ?? "";
      const destino = interpretar(frase);
      if (destino === "sair") {
        aoSair();
      } else if (destino) {
        setMensagem(`Abrindo: ${frase}`);
        router.push(destino);
      } else {
        setMensagem("Não entendi. Tente “abrir meu plano” ou “minha evolução”.");
      }
    };
    r.onend = () => setOuvindo(false);
    r.onerror = () => {
      setOuvindo(false);
      setMensagem("Não foi possível usar o microfone.");
    };
    reconhecimento.current = r;
    setMensagem("Ouvindo…");
    setOuvindo(true);
    r.start();
  }

  if (!suportado) return null;
  return (
    <>
      <button type="button" className={`botao-icone${ouvindo ? " microfone-ativo" : ""}`} onClick={alternar}
        aria-pressed={ouvindo} aria-label={ouvindo ? "Parar comando de voz" : "Usar comando de voz"}>
        <IconeMicrofone />
      </button>
      <span className="sr-only" role="status" aria-live="polite">{mensagem}</span>
    </>
  );
}
