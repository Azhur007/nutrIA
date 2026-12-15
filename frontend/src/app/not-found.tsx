import Link from "next/link";

export default function NaoEncontrado() {
  return (
    <main className="carregando">
      <div className="pilha">
        <p className="eyebrow">Página não encontrada</p>
        <h1>Esse caminho não existe.</h1>
        <Link className="botao" href="/entrar">Voltar ao início</Link>
      </div>
    </main>
  );
}
