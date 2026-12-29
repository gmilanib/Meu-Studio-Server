import { useEffect, useState } from "react";
import { useQuery } from "@tanstack/react-query";
import {
  CalendarDays,
  ChevronLeft,
  ChevronRight,
  Plus,
  RefreshCw,
} from "lucide-react";
import { api, cache, date, message } from "../lib/api";
import { Button } from "../components/ui/button";
import { Modal, Status } from "../components/common";
import { Lookup } from "./Editor";

type EventItem = {
  id: string;
  titulo: string;
  inicio: string;
  fim: string;
  versao: string;
  diaInteiro: boolean;
  recorrente: boolean;
};
type Week = { configurada: boolean; eventos: EventItem[] };
type Connection = {
  pronto: boolean;
  agenda: string | null;
  escolhendo: boolean;
  opcoes: { id: string; summary: string }[];
};
const root = "/agenda/google";
const day = (n: number) => new Date(n).toISOString().slice(0, 10);
const shift = (value: string, n: number) =>
  day(Date.parse(value) + 86400000 * n);
const now = () =>
  new Date().toLocaleDateString("sv-SE", { timeZone: "America/Sao_Paulo" });
const monday = (d: string) => shift(d, -((new Date(d).getUTCDay() + 6) % 7));
const clock = (s: string) => s.slice(11, 16);
const refresh = () => cache.invalidateQueries({ queryKey: ["data"] });

function GoogleButton({ click, busy }: { click: () => void; busy: boolean }) {
  return (
    <Button
      variant="outline"
      className="google"
      disabled={busy}
      onClick={click}
    >
      <svg aria-hidden="true" width="18" height="18" viewBox="0 0 18 18">
        <path
          fill="#4285F4"
          d="M17.64 9.2q0-.95-.16-1.84H9v3.48h4.84a4.14 4.14 0 0 1-1.8 2.72v2.26h2.91q2.69-2.47 2.69-6.62"
        />
        <path
          fill="#34A853"
          d="M9 18c2.43 0 4.47-.8 5.96-2.18l-2.92-2.26c-.8.54-1.84.86-3.04.86a5.4 5.4 0 0 1-5.07-3.74H.92v2.33A9 9 0 0 0 9 18"
        />
        <path
          fill="#FBBC05"
          d="M3.93 10.68a5.4 5.4 0 0 1 0-3.36V4.99H.92a9 9 0 0 0 0 8.02z"
        />
        <path
          fill="#EA4335"
          d="M9 3.58c1.32 0 2.51.46 3.44 1.35L15.02 2.35A8.7 8.7 0 0 0 9 0 9 9 0 0 0 .92 4.99l3.01 2.33A5.4 5.4 0 0 1 9 3.58"
        />
      </svg>
      Conectar com o Google
    </Button>
  );
}
function ConnectionPanel({ username }: { username: string }) {
  const q = useQuery({
    queryKey: ["data", "google", username],
    queryFn: () => api<Connection>(root),
  });
  const c = q.data;
  const [busy, setBusy] = useState(false);
  const [help, setHelp] = useState(false);
  const [error, setError] = useState(
    location.search.includes("google=erro")
      ? "Login cancelado ou expirado. Tente novamente."
      : "",
  );
  async function action(
    op: "conectar" | "selecionar" | "desconectar",
    id?: string,
  ) {
    setBusy(true);
    setError("");
    try {
      if (op === "conectar") {
        if (!c?.pronto) {
          setHelp(true);
          return;
        }
        const { url } = await api<{ url: string }>(root + "/conectar", "POST");
        const target = new URL(url);
        if (
          target.searchParams.get("redirect_uri") !==
          location.origin + "/agenda/google/callback"
        ) {
          setError(
            "Para conectar, abra o Studio em " +
              new URL(target.searchParams.get("redirect_uri")!).origin +
              "/app/agenda e entre na sua conta.",
          );
          return;
        }
        location.assign(url);
      } else {
        if (op === "desconectar") {
          if (
            !confirm(
              "Desconectar sua agenda do Studio? Os eventos continuarão no Google.",
            )
          )
            return;
          await api(root, "DELETE");
        } else if (
          confirm(
            "Conectar esta agenda ao seu login do Studio e permitir edições?",
          )
        )
          await api(root + "/selecionar", "POST", { id });
        await refresh();
      }
    } catch (e) {
      setError(message(e));
    } finally {
      setBusy(false);
    }
  }
  return (
    <section className="panel connect">
      <Status query={q} />
      {c && (
        <>
          <div className="toolbar">
            <div>
              <h2>
                {c.escolhendo
                  ? "Escolha a agenda"
                  : c.agenda || "Google Agenda"}
              </h2>
              <p>
                {c.agenda
                  ? "Conectada à sua conta do Studio"
                  : "Conecte sua agenda para gerenciar seus horários."}
              </p>
            </div>
            <GoogleButton busy={busy} click={() => action("conectar")} />
            {c.agenda && (
              <button
                className="link"
                disabled={busy}
                onClick={() => action("desconectar")}
              >
                Desconectar
              </button>
            )}
          </div>
          {c.escolhendo && (
            <>
              <p>
                A agenda principal fica privada. Escolha uma agenda secundária
                com permissão de edição.
              </p>
              {!c.opcoes.length && (
                <p>
                  Crie uma agenda de teste no Google Agenda e atualize esta
                  página em até 10 minutos.
                </p>
              )}
              {c.opcoes.map((o) => (
                <Button
                  key={o.id}
                  variant="outline"
                  disabled={busy}
                  onClick={() => action("selecionar", o.id)}
                >
                  {o.summary}
                </Button>
              ))}
            </>
          )}
        </>
      )}
      {error && <p role="alert">{error}</p>}
      {help && (
        <Modal title="Configurar o login Google" close={() => setHelp(false)}>
          <p>
            O servidor ainda não tem o cliente OAuth do Google. Configure-o uma
            vez para liberar o login Google.
          </p>
          <ol className="list-decimal pl-5 my-4 space-y-2">
            <li>
              Ative a Google Calendar API no Google Cloud e adicione sua conta
              como usuário de teste.
            </li>
            <li>
              Crie um cliente OAuth do tipo Aplicativo da Web com o retorno
              indicado na documentação do servidor.
            </li>
            <li>Instale o JSON no servidor e atualize a página.</li>
          </ol>
          <Button asChild>
            <a
              href="https://console.cloud.google.com/auth/clients"
              target="_blank"
              rel="noreferrer"
            >
              Abrir Google Cloud
            </a>
          </Button>
        </Modal>
      )}
    </section>
  );
}

function Appointment({
  item,
  initial,
  close,
}: {
  item?: EventItem;
  initial: string;
  close: () => void;
}) {
  const [title, setTitle] = useState(item?.titulo ?? "");
  const [start, setStart] = useState(
    item?.inicio.slice(0, 16) ?? initial + "T09:00",
  );
  const [end, setEnd] = useState(item?.fim.slice(0, 16) ?? initial + "T10:00");
  const [key] = useState(() => crypto.randomUUID());
  const [pick, setPick] = useState("");
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  const [client, setClient] = useState("");
  const [procedure, setProcedure] = useState("");
  const [duration, setDuration] = useState(60);
  const finish = (s: string, m: number) =>
    s
      ? new Date(Date.parse(s + "Z") + m * 60000).toISOString().slice(0, 16)
      : "";
  async function save(remove = false) {
    if (remove && !confirm("Excluir este evento também do Google Agenda?"))
      return;
    setBusy(true);
    try {
      if (remove && item)
        await api(
          "/agenda/" + item.id + "?versao=" + encodeURIComponent(item.versao),
          "DELETE",
        );
      else
        await api(
          item ? "/agenda/" + item.id : "/agenda",
          item ? "PUT" : "POST",
          {
            titulo: title,
            inicio: start,
            fim: end,
            versao: item?.versao,
            chave: key,
          },
        );
      await refresh();
      close();
    } catch (e) {
      setError(message(e));
    } finally {
      setBusy(false);
    }
  }
  return (
    <Modal
      title={item ? "Editar evento" : "Novo agendamento"}
      close={() => !busy && close()}
    >
      <form
        onSubmit={(e) => {
          e.preventDefault();
          save();
        }}
      >
        {item?.recorrente && <p>Apenas esta ocorrência será alterada.</p>}
        {!item && (
          <div>
            <div className="quick">
              {["Cliente", "Procedimento"].map((k) => (
                <Button
                  key={k}
                  variant="outline"
                  type="button"
                  onClick={() => setPick(pick === k ? "" : k)}
                >
                  {k}
                </Button>
              ))}
            </div>
            {pick && (
              <Lookup
                key={pick}
                clients={pick === "Cliente"}
                select={(r) => {
                  const name = String(r.nome);
                  if (pick === "Cliente") {
                    setClient(name);
                    setTitle([name, procedure].filter(Boolean).join(" · "));
                  } else {
                    setProcedure(name);
                    setTitle([client, name].filter(Boolean).join(" · "));
                    setDuration(Number(r.duracaoMinutos));
                    setEnd(finish(start, Number(r.duracaoMinutos)));
                  }
                  setPick("");
                }}
              />
            )}
          </div>
        )}
        <label>
          Título no Google Agenda
          <input
            required
            maxLength={300}
            value={title}
            onChange={(e) => setTitle(e.target.value)}
          />
        </label>
        <label>
          Início
          <input
            required
            type="datetime-local"
            value={start}
            onChange={(e) => {
              setStart(e.target.value);
              if (!item) setEnd(finish(e.target.value, duration));
            }}
          />
        </label>
        <label>
          Término
          <input
            required
            type="datetime-local"
            value={end}
            onChange={(e) => setEnd(e.target.value)}
          />
        </label>
        <p>
          Horário de São Paulo. O título e os horários ficam visíveis para quem
          tem acesso à agenda.
        </p>
        {error && <p role="alert">{error}</p>}
        <div className="actions">
          {item && (
            <Button
              type="button"
              variant="destructive"
              disabled={busy}
              onClick={() => save(true)}
            >
              Excluir
            </Button>
          )}
          <Button disabled={busy || end <= start}>Salvar no Google</Button>
        </div>
      </form>
    </Modal>
  );
}

export default function Agenda({ username }: { username: string }) {
  const [start, setStart] = useState(monday(now()));
  const [form, setForm] = useState<{ item?: EventItem; initial: string }>();
  const q = useQuery({
    queryKey: ["data", "week", username, start],
    queryFn: () => api<Week>("/agenda?inicio=" + start),
    refetchInterval: 60000,
  });
  useEffect(() => {
    if (!q.data?.configurada) setForm(undefined);
  }, [q.data?.configurada]);
  return (
    <>
      <header>
        <div>
          <small>Meu Studio</small>
          <h1>Agenda</h1>
        </div>
        {q.data?.configurada && (
          <Button
            onClick={() =>
              setForm({ initial: monday(now()) === start ? now() : start })
            }
          >
            <Plus />
            Novo agendamento
          </Button>
        )}
      </header>
      <ConnectionPanel username={username} />
      <Status query={q} />
      {q.data && !q.data.configurada && (
        <section className="panel notice">
          <CalendarDays className="mx-auto mb-3" />
          <h2>Agenda ainda não conectada</h2>
          <p>Escolha uma agenda do Google para começar.</p>
        </section>
      )}
      {q.data?.configurada && (
        <section className="panel">
          <div className="toolbar">
            <Button variant="outline" onClick={() => setStart(monday(now()))}>
              Hoje
            </Button>
            <Button
              variant="ghost"
              aria-label="Semana anterior"
              onClick={() => setStart(shift(start, -7))}
            >
              <ChevronLeft />
            </Button>
            <strong>
              {date(start)} — {date(shift(start, 6))}
            </strong>
            <Button
              variant="ghost"
              aria-label="Próxima semana"
              onClick={() => setStart(shift(start, 7))}
            >
              <ChevronRight />
            </Button>
            <Button
              variant="ghost"
              aria-label="Atualizar agenda"
              onClick={() => q.refetch()}
            >
              <RefreshCw />
            </Button>
          </div>
          <p>Horário de São Paulo · Atualização a cada minuto</p>
          {Array.from({ length: 7 }, (_, i) => {
            const d = shift(start, i);
            const events = q.data.eventos.filter(
              (e) =>
                e.inicio < shift(d, 1) + "T00:00:00" && e.fim > d + "T00:00:00",
            );
            return (
              <div className="agendaDay" key={d}>
                <div>
                  <button
                    className="link"
                    onClick={() => setForm({ initial: d })}
                  >
                    {new Date(d).toLocaleDateString("pt-BR", {
                      weekday: "long",
                      day: "numeric",
                      month: "short",
                      timeZone: "UTC",
                    })}{" "}
                    ＋
                  </button>
                </div>
                <div>
                  {!events.length && <p>Sem agendamentos</p>}
                  {events.map((e) => (
                    <button
                      className="appointment"
                      disabled={e.diaInteiro}
                      onClick={() => setForm({ item: e, initial: d })}
                      key={e.id}
                    >
                      <strong>
                        {e.diaInteiro
                          ? "Dia inteiro"
                          : clock(e.inicio) + " – " + clock(e.fim)}
                      </strong>{" "}
                      {e.titulo}
                    </button>
                  ))}
                </div>
              </div>
            );
          })}
        </section>
      )}
      {form && <Appointment {...form} close={() => setForm(undefined)} />}
    </>
  );
}
