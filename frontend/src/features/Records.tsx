import { useState, useEffect } from "react";
import { useSearchParams } from "react-router-dom";
import {
  Plus,
  Pencil,
  Trash2,
  Eye,
  SlidersHorizontal,
  Search,
} from "lucide-react";
import { Button } from "../components/ui/button";
import { Modal, Status } from "../components/common";
import {
  cache,
  paths,
  useData,
  type Module,
  type Values,
  type Page,
  type Row,
} from "../lib/api";
import { Editor, type Task } from "./Editor";
import {
  labels,
  columns,
  filters,
  display,
  inputType,
  options,
  add,
} from "./fields";
export function Records({ kind, title }: { kind: Module; title: string }) {
  const [params, setParams] = useSearchParams();
  const [task, setTask] = useState<Task | undefined>(
    params.has("novo") ? { action: "edit" } : undefined,
  );
  const [detail, setDetail] = useState<Row>();
  const [notice, notify] = useState(false);
  const [expanded, toggle] = useState(false);
  const initial: Values = kind === "procedimentos" ? { ativo: "true" } : {};
  const [filter, set] = useState<Values>(initial);
  const [page, go] = useState(0);
  const [search, ...more] = filters[kind];
  const categories = useData<string[]>(
    "/procedimentos/categorias",
    {},
    kind === "procedimentos",
  );
  const q = useData<Page>(paths[kind], {
    ...filter,
    page: String(page),
    size: "15",
  });
  const data = q.data;
  useEffect(() => {
    if (data && page > 0 && !data.content.length) go(page - 1);
  }, [data, page]);
  useEffect(() => {
    if (notice) {
      const t = setTimeout(() => notify(false), 3000);
      return () => clearTimeout(t);
    }
  }, [notice]);
  function close() {
    setTask(undefined);
    setParams({}, { replace: true });
  }
  function field(k: string) {
    const attrs = {
      value: filter[k] || "",
      onChange: (e: { target: { value: string } }) => {
        set({ ...filter, [k]: e.target.value });
        go(0);
      },
    };
    const choices =
      k === "categoria" && kind === "procedimentos" && categories.data
        ? Object.fromEntries(categories.data.map((v) => [v, v]))
        : options[k];
    return (
      <label key={k}>
        {labels[k]}
        {choices ? (
          <select {...attrs}>
            <option value="">Todos</option>
            {Object.entries(choices).map(([v, t]) => (
              <option key={v} value={v}>
                {String(t)}
              </option>
            ))}
          </select>
        ) : (
          <input {...attrs} type={inputType(k)} step="any" />
        )}
      </label>
    );
  }
  return (
    <>
      <header>
        <div>
          <small>Meu Studio</small>
          <h1>{title}</h1>
        </div>
        <Button onClick={() => setTask({ action: "edit" })}>
          <Plus />
          {add[kind]}
        </Button>
      </header>
      <section className="panel">
        <div className="toolbar">
          <label className="search">
            <Search />
            <input
              type="search"
              value={filter[search] || ""}
              placeholder={"Buscar por " + labels[search].toLowerCase()}
              onChange={(e) => {
                set({ ...filter, [search]: e.target.value });
                go(0);
              }}
            />
          </label>
          <Button
            variant="outline"
            aria-expanded={expanded}
            onClick={() => toggle(!expanded)}
          >
            <SlidersHorizontal />
            Filtros
          </Button>
          {Object.keys({ ...filter, ...initial }).some(
            (k) => filter[k] !== initial[k],
          ) && (
            <button
              className="link"
              onClick={() => {
                set(initial);
                go(0);
              }}
            >
              Limpar filtros
            </button>
          )}
        </div>
        {expanded && <div className="filters">{more.map(field)}</div>}
        <Status query={q} empty={!data?.content.length} />
        {data && data.content.length > 0 && (
          <>
            <div className="scroll">
              <table>
                <thead>
                  <tr>
                    {columns[kind].map((k) => (
                      <th key={k}>{labels[k]}</th>
                    ))}
                    <th>Ações</th>
                  </tr>
                </thead>
                <tbody>
                  {data.content.map((row) => (
                    <tr key={row.id}>
                      {columns[kind].map((k) => (
                        <td data-label={labels[k]} key={k}>
                          <span
                            className={
                              ["ativo", "situacao"].includes(k)
                                ? "badge s" + row[k]
                                : ""
                            }
                          >
                            {display(row, k)}
                          </span>
                        </td>
                      ))}
                      <td>
                        <div className="rowActions">
                          <Button
                            variant="ghost"
                            aria-label="Ver detalhes"
                            onClick={() => setDetail(row)}
                          >
                            <Eye />
                          </Button>
                          <Button
                            variant="ghost"
                            aria-label="Editar"
                            onClick={() => setTask({ action: "edit", row })}
                          >
                            <Pencil />
                          </Button>
                          {kind === "procedimentos" ? (
                            <button
                              className="link"
                              onClick={() => setTask({ action: "status", row })}
                            >
                              {row.ativo ? "Desativar" : "Reativar"}
                            </button>
                          ) : (
                            <Button
                              variant="ghost"
                              aria-label="Excluir"
                              onClick={() => setTask({ action: "delete", row })}
                            >
                              <Trash2 />
                            </Button>
                          )}
                          {kind === "despesas" && (
                            <>
                              {row.situacao !== "CANCELADA" && (
                                <button
                                  className="link"
                                  onClick={() =>
                                    setTask({
                                      row,
                                      action:
                                        row.situacao === "PAGA"
                                          ? "undo"
                                          : "pay",
                                    })
                                  }
                                >
                                  {row.situacao === "PAGA"
                                    ? "Desfazer pagamento"
                                    : "Pagar"}
                                </button>
                              )}
                              <button
                                className="link"
                                onClick={() =>
                                  setTask({
                                    row,
                                    action:
                                      row.situacao === "CANCELADA"
                                        ? "restore"
                                        : "cancel",
                                  })
                                }
                              >
                                {row.situacao === "CANCELADA"
                                  ? "Restaurar"
                                  : "Cancelar"}
                              </button>
                            </>
                          )}
                        </div>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            <div className="pager">
              <span>{data.totalElements} registro(s)</span>
              <Button
                variant="outline"
                disabled={!page}
                onClick={() => go(page - 1)}
              >
                Anterior
              </Button>
              {page + 1} / {data.totalPages}
              <Button
                variant="outline"
                disabled={page + 1 >= data.totalPages}
                onClick={() => go(page + 1)}
              >
                Próxima
              </Button>
            </div>
          </>
        )}
      </section>
      {task && (
        <Editor
          kind={kind}
          task={task}
          close={close}
          done={() => {
            close();
            notify(true);
            cache.invalidateQueries({ queryKey: ["data"] });
          }}
        />
      )}
      {detail && (
        <Modal title="Detalhes" close={() => setDetail(undefined)}>
          <dl>
            {Object.keys(detail)
              .filter((k) => labels[k] && !k.endsWith("Id"))
              .map((k) => (
                <div key={k}>
                  <dt>{labels[k]}</dt>
                  <dd>{display(detail, k)}</dd>
                </div>
              ))}
          </dl>
        </Modal>
      )}
      {notice && (
        <div role="status" className="toast">
          Alteração salva com sucesso.
        </div>
      )}
    </>
  );
}
