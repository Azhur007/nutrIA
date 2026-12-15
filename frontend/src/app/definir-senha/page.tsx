import { FormularioDefinirSenha } from "@/components/FormularioDefinirSenha";
import { TelaDividida } from "@/components/TelaDividida";

export const metadata = { title: "Criar senha | nutria.", referrer: "no-referrer" };

export default async function DefinirSenha({ searchParams }: { searchParams: Promise<{ token?: string }> }) {
  const { token } = await searchParams;
  return (
    <TelaDividida slogan={["Seu cuidado", "começa com", "você."]}>
      <p className="eyebrow">Primeiro acesso e recuperação</p>
      <FormularioDefinirSenha token={typeof token === "string" ? token.slice(0, 64) : ""} />
    </TelaDividida>
  );
}
