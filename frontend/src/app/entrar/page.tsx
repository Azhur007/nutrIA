import { FormularioLogin } from "@/components/FormularioLogin";
import { TelaDividida } from "@/components/TelaDividida";

export const metadata = { title: "Entrar — espaço do paciente | nutria." };

export default function LoginPaciente() {
  return (
    <TelaDividida slogan={["O cuidado começa", "com um pequeno", "passo seu."]}
      linkTopo={{ href: "/login", texto: "Área do profissional" }}>
      <div>
        <p className="eyebrow">Espaço do paciente</p>
        <h1>Que bom te ver por aqui.</h1>
        <p className="subtitulo">Entre para ver seu plano alimentar e acompanhar sua evolução.</p>
      </div>
      <FormularioLogin perfil="paciente" />
      <p className="muted">Primeiro acesso? Use o link que você recebeu por e-mail da sua nutricionista.</p>
    </TelaDividida>
  );
}
