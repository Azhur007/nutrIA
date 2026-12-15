import { FormularioLogin } from "@/components/FormularioLogin";
import { TelaDividida } from "@/components/TelaDividida";

export const metadata = { title: "Entrar — área do profissional | nutria." };

export default function LoginProfissional() {
  return (
    <TelaDividida slogan={["Mais conexão.", "Mais cuidado.", "Mais evolução."]}
      linkTopo={{ href: "/entrar", texto: "Área do paciente" }}>
      <div>
        <p className="eyebrow">Área do profissional</p>
        <h1>Bom ter você de volta.</h1>
        <p className="subtitulo">Acompanhe seus pacientes, revise planos e registre cada evolução.</p>
      </div>
      <FormularioLogin perfil="profissional" />
    </TelaDividida>
  );
}
