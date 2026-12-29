import { useState } from "react";
import { useForm } from "react-hook-form";
import { Button } from "../components/ui/button";
import { Modal, Status } from "../components/common";
import {
  paths,
  useData,
  api,
  today,
  money,
  message,
  type Row,
  type Module,
  type Values,
  type Page,
} from "../lib/api";
import {
  labels,
  fields,
  payment,
  numeric,
  options,
  inputType,
  phone,
  singular,
  add,
} from "./fields";
export type Action =
  "edit" | "pay" | "delete" | "status" | "cancel" | "restore" | "undo";
export type Task = { action: Action; row?: Row };
const captions = {
  pay: "Registrar pagamento",
  delete: "Excluir",
  status: "Alterar situação",
  cancel: "Cancelar despesa",
  restore: "Restaurar despesa",
  undo: "Desfazer pagamento",
  edit: "Editar",
};
export function Lookup({
  clients,
  select,
}: {
  clients: boolean;
  select: (r: Row) => void;
}) {
  const [name, setName] = useState("");
  const [page, setPage] = useState(0);
  const q = useData<Page>(clients ? paths.clientes : paths.procedimentos, {
    nome: name,
    page: String(page),
    size: "5",
    ativo: clients ? "" : "true",
  });
  return (
    <div className="lookup">
      <input
        type="search"
        value={name}
        placeholder={clients ? "Buscar cliente" : "Buscar procedimento"}
        aria-label={clients ? "Buscar cliente" : "Buscar procedimento"}
        onChange={(e) => {
          setName(e.target.value);
          setPage(0);
        }}
      />
      <Status query={q} empty={!q.data?.content.length} />
      {q.data?.content.map((r) => (
        <button type="button" key={r.id} onClick={() => select(r)}>
          {r.nome}{" "}
          <span>
            {clients ? r.telefone || r.email || "#" + r.id : money(r.preco)}
          </span>
        </button>
      ))}
      {q.data && q.data.totalPages > 1 && (
        <div className="pager">
          <button
            type="button"
            disabled={!page}
            onClick={() => setPage(page - 1)}
          >
            Anterior
          </button>
          {page + 1}/{q.data.totalPages}
          <button
            type="button"
            disabled={page + 1 >= q.data.totalPages}
            onClick={() => setPage(page + 1)}
          >
            Próxima
          </button>
        </div>
      )}
    </div>
  );
}
export function Editor({
  kind,
  task,
  close,
  done,
}: {
  kind: Module;
  task: Task;
  close: () => void;
  done: () => void;
}) {
  const { row, action } = task;
  const [lookup, setLookup] = useState("");
  const [proc, setProc] = useState(String(row?.procedimento ?? ""));
  const [client, setClient] = useState(row?.clienteId);
  const defaults: Values = {
    data: today(),
    tipo: "FIXA",
    situacao: "PENDENTE",
    meioDePagamento: "PIX",
  };
  if (row)
    for (const [key, v] of Object.entries(row))
      defaults[key] = v == null ? "" : String(v);
  if (defaults.situacao === "VENCIDA") defaults.situacao = "PENDENTE";
  if (action === "pay")
    Object.assign(defaults, {
      dataPagamento: today(),
      valorPago: defaults.valorPrevisto,
      meioDePagamento: "PIX",
    });
  const {
    register,
    setValue,
    watch,
    handleSubmit,
    formState: { isSubmitting, errors },
    setError,
  } = useForm<Values>({ defaultValues: defaults });
  const paid = watch("situacao") === "PAGA";
  const keys =
    action === "pay"
      ? payment
      : action === "edit"
        ? [...fields[kind], ...(kind === "despesas" && paid ? payment : [])]
        : [];
  const title =
    action === "edit"
      ? row
        ? "Editar " + singular[kind]
        : add[kind]
      : action === "status"
        ? (row?.ativo ? "Desativar" : "Reativar") + " procedimento"
        : captions[action];
  const optional = [
    "email",
    "telefone",
    "horario",
    "fornecedor",
    "observacoes",
    ...(kind === "procedimentos" ? ["descricao", "categoria"] : []),
  ];
  const required = (k: string) => !optional.includes(k);
  async function save(values: Values) {
    const base = paths[kind] + (row ? "/" + row.id : "");
    const body: Record<string, unknown> = {};
    for (const k of keys) {
      const v = values[k]?.trim();
      if (!v && required(k)) {
        setError("root", { message: "Preencha o campo " + labels[k] + "." });
        return;
      }
      body[k] = !v ? null : numeric.includes(k) ? Number(v) : v;
    }
    if (kind === "faturamentos") body.clienteId = client ?? null;
    try {
      switch (action) {
        case "delete":
          await api(base, "DELETE");
          break;
        case "cancel":
        case "restore":
          await api(
            base + "/cancelamento",
            action === "cancel" ? "PUT" : "DELETE",
          );
          break;
        case "status":
          await api(base + "/status", "PUT", { ativo: !row?.ativo });
          break;
        case "pay":
        case "undo":
          await api(
            base + "/pagamento",
            action === "pay" ? "PUT" : "DELETE",
            action === "pay" ? body : undefined,
          );
          break;
        case "edit":
          await api(
            !row && kind === "faturamentos" ? "/financeiro/lancar" : base,
            row ? "PUT" : "POST",
            body,
          );
      }
      done();
    } catch (e) {
      setError("root", { message: message(e) });
    }
  }
  return (
    <Modal title={title} close={() => !isSubmitting && close()}>
      <form onSubmit={handleSubmit(save)}>
        {!keys.length && (
          <p>
            Confirmar a ação em{" "}
            <strong>{row?.nome || row?.descricao || row?.cliente}</strong>?{" "}
            {action === "delete"
              ? "A exclusão é definitiva."
              : action === "cancel" && row?.situacao === "PAGA"
                ? "O pagamento também será removido."
                : ""}
          </p>
        )}
        <div className="gridFields">
          {keys.map((k) => {
            const attrs = { required: required(k), ...register(k) };
            const type = inputType(k);
            const picker = k === "cliente" || k === "procedimentoId";
            return (
              <div
                key={k}
                className={picker || k === "observacoes" ? "full" : ""}
              >
                <label>
                  {labels[k]}
                  {required(k) && " *"}
                  {options[k] ? (
                    <select {...attrs}>
                      {Object.entries(options[k])
                        .filter(
                          ([v]) =>
                            v !== "VENCIDA" &&
                            (v !== "CANCELADA" ||
                              !row ||
                              row.situacao === "CANCELADA"),
                        )
                        .map(([v, t]) => (
                          <option value={v} key={v}>
                            {t}
                          </option>
                        ))}
                    </select>
                  ) : k === "procedimentoId" ? (
                    <>
                      <input type="hidden" {...attrs} />
                      <Button
                        aria-label={proc || "Selecionar procedimento"}
                        type="button"
                        variant="outline"
                        onClick={() => setLookup(lookup === k ? "" : k)}
                      >
                        {proc || "Selecionar procedimento"}
                      </Button>
                    </>
                  ) : k === "observacoes" ? (
                    <textarea {...attrs} />
                  ) : (
                    <input
                      {...attrs}
                      type={type}
                      min={
                        type === "number"
                          ? k === "duracaoMinutos"
                            ? 1
                            : 0.01
                          : undefined
                      }
                      step={
                        type === "number"
                          ? k === "duracaoMinutos"
                            ? 1
                            : 0.01
                          : undefined
                      }
                      max={k === "data" ? today() : undefined}
                      list={k === "meioDePagamento" ? "methods" : undefined}
                      onChange={(e) => {
                        if (k === "telefone")
                          e.target.value = phone(e.target.value);
                        if (k === "cliente") setClient(null);
                        attrs.onChange(e);
                      }}
                    />
                  )}
                </label>
                {k === "cliente" && (
                  <button
                    className="link"
                    type="button"
                    onClick={() => setLookup(lookup === k ? "" : k)}
                  >
                    {client
                      ? "Cliente vinculado · Trocar"
                      : "Selecionar cliente cadastrado"}
                  </button>
                )}
                {picker && lookup === k && (
                  <Lookup
                    key={k}
                    clients={k === "cliente"}
                    select={(r) => {
                      if (k === "cliente") {
                        setValue("cliente", String(r.nome));
                        setClient(r.id);
                      } else {
                        setValue(k, String(r.id));
                        setProc(String(r.nome));
                        setValue("valor", String(r.preco));
                      }
                      setLookup("");
                    }}
                  />
                )}
              </div>
            );
          })}
        </div>
        <datalist id="methods">
          {["PIX", "Dinheiro", "Crédito", "Débito"].map((m) => (
            <option key={m}>{m}</option>
          ))}
        </datalist>
        {errors.root && <p role="alert">{errors.root.message}</p>}
        <div className="actions">
          <Button
            type="button"
            variant="outline"
            disabled={isSubmitting}
            onClick={close}
          >
            Voltar
          </Button>
          <Button
            variant={action === "delete" ? "destructive" : "default"}
            disabled={isSubmitting}
          >
            {isSubmitting ? "Salvando…" : keys.length ? "Salvar" : "Confirmar"}
          </Button>
        </div>
      </form>
    </Modal>
  );
}
