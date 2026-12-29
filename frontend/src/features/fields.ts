import type { Module, Row, Values } from "../lib/api";
import { money, date } from "../lib/api";
export const labels: Values = {
  nome: "Nome",
  email: "E-mail",
  telefone: "Telefone",
  criadoEm: "Cadastro",
  atualizadoEm: "Atualização",
  descricao: "Descrição",
  categoria: "Categoria",
  preco: "Preço",
  duracaoMinutos: "Duração (min)",
  ativo: "Situação",
  data: "Data",
  horario: "Horário",
  cliente: "Cliente",
  procedimento: "Procedimento",
  procedimentoId: "Procedimento ativo",
  valor: "Valor",
  meioDePagamento: "Meio de pagamento",
  tipo: "Tipo",
  situacao: "Situação",
  valorPrevisto: "Valor previsto",
  vencimento: "Vencimento",
  dataPagamento: "Data de pagamento",
  valorPago: "Valor pago",
  fornecedor: "Fornecedor",
  observacoes: "Observações",
  dataInicio: "De",
  dataFim: "Até",
  criadoEmInicio: "Cadastro de",
  criadoEmFim: "Cadastro até",
  atualizadoEmInicio: "Atualização de",
  atualizadoEmFim: "Atualização até",
};
export const columns: Record<Module, string[]> = {
  clientes: ["nome", "telefone", "email", "criadoEm"],
  procedimentos: ["nome", "categoria", "duracaoMinutos", "preco", "ativo"],
  faturamentos: [
    "cliente",
    "procedimento",
    "data",
    "horario",
    "meioDePagamento",
    "valor",
  ],
  despesas: [
    "descricao",
    "vencimento",
    "categoria",
    "valorPrevisto",
    "valorPago",
    "situacao",
  ],
};
export const filters: Record<Module, string[]> = {
  clientes: [
    "nome",
    "email",
    "telefone",
    "criadoEmInicio",
    "criadoEmFim",
    "atualizadoEmInicio",
    "atualizadoEmFim",
  ],
  procedimentos: ["nome", "categoria", "ativo"],
  faturamentos: [
    "cliente",
    "procedimento",
    "valor",
    "meioDePagamento",
    "dataInicio",
    "dataFim",
  ],
  despesas: [
    "descricao",
    "categoria",
    "tipo",
    "situacao",
    "fornecedor",
    "meioDePagamento",
    "dataInicio",
    "dataFim",
  ],
};
export const payment = ["dataPagamento", "valorPago", "meioDePagamento"];
export const fields: Record<Module, string[]> = {
  clientes: ["nome", "telefone", "email"],
  procedimentos: ["nome", "categoria", "preco", "duracaoMinutos", "descricao"],
  faturamentos: [
    "data",
    "horario",
    "cliente",
    "procedimentoId",
    "valor",
    "meioDePagamento",
  ],
  despesas: [
    "descricao",
    "categoria",
    "tipo",
    "situacao",
    "valorPrevisto",
    "vencimento",
    "fornecedor",
    "observacoes",
  ],
};
export const singular = {
  clientes: "cliente",
  procedimentos: "procedimento",
  faturamentos: "faturamento",
  despesas: "despesa",
};
export const add = {
  clientes: "Novo cliente",
  procedimentos: "Novo procedimento",
  faturamentos: "Novo faturamento",
  despesas: "Nova despesa",
};
export const options: Record<string, Values> = {
  tipo: { FIXA: "Fixa", VARIAVEL: "Variável" },
  situacao: {
    PENDENTE: "Pendente",
    PAGA: "Paga",
    CANCELADA: "Cancelada",
    VENCIDA: "Vencida",
  },
  ativo: { true: "Ativo", false: "Inativo" },
};
export const numeric = [
  "preco",
  "valor",
  "valorPrevisto",
  "valorPago",
  "duracaoMinutos",
];
export function inputType(k: string) {
  if (numeric.includes(k)) return "number";
  if (/^(data|vencimento|criadoEm|atualizadoEm)/.test(k)) return "date";
  return (
    ({ horario: "time", telefone: "tel", email: "email" } as Values)[k] ||
    "text"
  );
}
export function display(row: Row, k: string) {
  const val = row[k];
  if (val == null || val === "") return "—";
  if (k === "duracaoMinutos") return val + " min";
  if (k === "horario") return String(val).slice(0, 5);
  if (inputType(k) === "number") return money(val);
  if (inputType(k) === "date") return date(val);
  return options[k]?.[String(val)] ?? String(val);
}
export function phone(value: string) {
  const digits = value.replace(/\D/g, "").slice(0, 11);
  return digits
    .replace(/^(\d{2})(\d)/, "($1) $2")
    .replace(/(\d{4,5})(\d{4})$/, "$1-$2");
}
