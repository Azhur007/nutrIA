import Link from "next/link";
import { FormularioRecuperar } from "@/components/FormularioRecuperar";
import { TelaDividida } from "@/components/TelaDividida";

export const metadata = { title: "Recuperar acesso | nutria." };

export default async function RecuperarSenha({ searchParams }: { searchParams: Promise<{ area?: string }> }) {
  const { area } = await searchParams;
  const profissional = area === "profissional";
  return (
    <TelaDividida slogan={["O cuidado começa", "com um pequeno", "passo seu."]}
      linkTopo={profissional ? { href: "/entrar", texto: "Área do paciente" } : { href: "/login", texto: "Área do profissional" }}>
      <div>
        <p className="eyebrow">{profissional ? "Área do profissional" : "Espaço do paciente"}</p>
        <h1>Vamos recuperar seu acesso.</h1>
        <p className="subtitulo">Informe o e-mail da sua conta. Se ele estiver cadastrado, enviaremos um link para criar uma nova senha.</p>
      </div>
      <FormularioRecuperar />
      <p className="muted">
        Já tem uma conta? <Link href={profissional ? "/login" : "/entrar"}>Entrar</Link>
      </p>
    </TelaDividida>
  );
}
