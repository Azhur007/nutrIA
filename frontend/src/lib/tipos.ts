export type Perfil = "profissional" | "paciente";

export interface Usuario {
  id: number;
  nome: string;
  email: string;
  perfil: Perfil;
  comandoVoz: boolean;
}

export type StatusPaciente = "AGUARDANDO_ENVIO" | "AVALIACAO_PENDENTE" | "EM_ACOMPANHAMENTO";

export interface PacienteItem {
  id: number;
  nome: string;
  email: string;
  objetivo: string | null;
  status: StatusPaciente;
  ultimoRegistro: string | null;
  consentimento: boolean;
}

export interface Atualizacao {
  pacienteId: number;
  paciente: string;
  tipo: "REGISTRO" | "CONSULTA";
  data: string;
}

export interface Painel {
  totalPacientes: number;
  emAcompanhamento: number;
  avaliacoesPendentes: number;
  aguardandoEnvio: number;
  pacientes: PacienteItem[];
  atualizacoes: Atualizacao[];
}

export interface Medidas {
  altura: number;
  peso: number;
  tronco: number;
  barriga: number;
  anteBraco: number;
  panturrilha: number;
  coxa: number;
  braco: number;
}

export interface Foto {
  id: number;
  posicao: "frente" | "lateral" | "costas" | "foto";
}

export interface Registro {
  id: number;
  data: string;
  medidas: Medidas;
  fotos: Foto[];
}

export interface Composicao {
  imc: number;
  classificacaoImc: string;
  relacaoCinturaAltura: number;
  riscoCinturaAltura: string;
  fonte: string;
  aviso: string;
}

export interface Variacao {
  peso: number;
  barriga: number;
  tronco: number;
  braco: number;
  coxa: number;
}

export interface Evolucao {
  registros: Registro[];
  composicaoAtual: Composicao | null;
  variacao: Variacao | null;
  registroDoMesEnviado: boolean;
}

export interface ItemPlano {
  alimentoId: number;
  alimento: string;
  caloriaPorcao: number;
}

export interface RefeicaoPlano {
  id: number;
  ordem: number;
  horario: string;
  totalCalorias: number;
  itens: ItemPlano[];
}

export interface Plano {
  id: number;
  caloriaDiaria: number;
  obsProfissional: string | null;
  aprovado: boolean;
  dataAprovacao: string | null;
  dataCriacao: string;
  totalCalorias: number;
  refeicoes: RefeicaoPlano[];
}

export interface Consulta {
  id: number;
  dataHora: string;
  observacao: string | null;
}

export interface PacienteDetalhe {
  id: number;
  nome: string;
  email: string;
  telefone: string;
  cpf: string | null;
  dataNasc: string | null;
  idade: number | null;
  altura: number | null;
  peso: number | null;
  objetivo: string | null;
  rotina: string | null;
  restricaoAlimentar: string | null;
  dataConsentimento: string | null;
  status: StatusPaciente;
  registros: Registro[];
  composicao: Composicao | null;
  variacao: Variacao | null;
  plano: Plano | null;
  consultas: Consulta[];
}

export interface Alimento {
  id: number;
  nome: string;
}

export interface MembroEquipe {
  id: number;
  nome: string;
  email: string;
  crnNumero: string;
  crnRegional: string;
  ativo: boolean;
  pacientes: number;
}

export interface Indicadores {
  profissionaisAtivos: number;
  pacientesAtivos: number;
  planosAprovados: number;
  planosPendentes: number;
  consultasAtivas: number;
  estimativasAtivas: number;
}

export interface HomePaciente {
  nome: string;
  pesoAtual: number | null;
  variacaoPeso: number | null;
  metaCalorias: number | null;
  refeicoes: number;
  planoAprovado: boolean;
  ultimoRegistro: string | null;
  registroDoMesEnviado: boolean;
  onboardingCompleto: boolean;
  registros: Registro[];
  plano: Plano | null;
}

export interface PerfilPaciente {
  id: number;
  nome: string;
  email: string;
  telefone: string;
  cpf: string | null;
  dataNasc: string | null;
  altura: number | null;
  peso: number | null;
  objetivo: string | null;
  rotina: string | null;
  restricaoAlimentar: string | null;
  comandoVoz: boolean;
  dataConsentimento: string | null;
  onboardingCompleto: boolean;
}

export interface Nutricionista {
  nome: string;
  crn: string;
  email: string;
  telefone: string;
  planoAprovado: boolean;
  dataAprovacao: string | null;
  restricaoAlimentar: string | null;
  ultimoRegistro: string | null;
  composicao: Composicao | null;
}

export interface TokenInfo {
  nome: string;
  perfil: Perfil;
  precisaConsentimento: boolean;
}
