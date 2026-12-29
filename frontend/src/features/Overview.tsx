import { useState } from "react";
import { Link } from "react-router-dom";
import {
  ArrowDownLeft,
  ArrowUpRight,
  Wallet,
  Plus,
  ArrowRight,
} from "lucide-react";
import {
  ResponsiveContainer,
  AreaChart,
  Area,
  CartesianGrid,
  XAxis,
  YAxis,
  Tooltip,
} from "recharts";
import { Button } from "../components/ui/button";
import { Status } from "../components/common";
import { paths, useData, money, date, today, type Page } from "../lib/api";
import { add } from "./fields";
type Point = {
  periodo: string;
  faturamento: number;
  despesas: number;
  saldo: number;
};
type Report = {
  faturamentoTotal: number;
  despesaTotal: number;
  saldo: number;
  pontos: Point[];
};
function Recent({
  kind,
  start,
  end,
}: {
  kind: "faturamentos" | "despesas";
  start: string;
  end: string;
}) {
  const q = useData<Page>(paths[kind], {
    dataInicio: start,
    dataFim: end,
    size: "5",
  });
  return (
    <section className="panel">
      <header>
        <h2>
          {kind === "despesas" ? "Despesas recentes" : "Últimos faturamentos"}
        </h2>
        <Link to={"/app/" + kind} aria-label={"Ver " + kind}>
          <ArrowRight />
        </Link>
      </header>
      <Status query={q} empty={!q.data?.content.length} />
      {q.data?.content.map((r) => (
        <div className="item" key={r.id}>
          <div>
            {r.cliente || r.descricao}
            <p>
              {date(r.data || r.dataPagamento || r.vencimento)} ·{" "}
              {r.procedimento || r.situacao}
            </p>
          </div>
          <strong>{money(r.valor ?? r.valorPago ?? r.valorPrevisto)}</strong>
        </div>
      ))}
    </section>
  );
}
export default function Overview({ report }: { report: boolean }) {
  const [start, setStart] = useState(today().slice(0, 8) + "01");
  const [end, setEnd] = useState(today());
  const [group, setGroup] = useState("DIARIO");
  const q = useData<Report>("/financeiro/relatorio/resultado", {
    dataInicio: start,
    dataFim: end,
    agrupamento: group,
  });
  const r = q.data;
  return (
    <>
      <header>
        <div>
          <small>Financeiro</small>
          <h1>{report ? "Resultados" : "Visão geral"}</h1>
        </div>
        <div className="dates">
          <label>
            De
            <input
              type="date"
              value={start}
              onChange={(e) => setStart(e.target.value)}
            />
          </label>
          <label>
            Até
            <input
              type="date"
              value={end}
              onChange={(e) => setEnd(e.target.value)}
            />
          </label>
        </div>
      </header>
      {!report && (
        <div className="quick">
          {(["faturamentos", "despesas", "clientes"] as const).map((key, i) => (
            <Button asChild key={key} variant={i ? "outline" : "default"}>
              <Link to={"/app/" + key + "?novo"}>
                <Plus />
                {add[key]}
              </Link>
            </Button>
          ))}
        </div>
      )}
      <Status query={q} />
      {r && (
        <>
          <div className="cards">
            {(
              [
                ["Faturamento", r.faturamentoTotal, ArrowDownLeft],
                ["Despesas pagas", r.despesaTotal, ArrowUpRight],
                ["Saldo", r.saldo, Wallet],
              ] as const
            ).map(([name, n, Icon]) => (
              <section className="panel" key={name}>
                <div>
                  <Icon />
                  {name}
                </div>
                <strong>{money(n)}</strong>
              </section>
            ))}
          </div>
          <section className="panel chart">
            <header>
              <h2>Evolução financeira</h2>
              <select
                aria-label="Agrupamento"
                value={group}
                onChange={(e) => setGroup(e.target.value)}
              >
                <option value="DIARIO">Diário</option>
                <option value="MENSAL">Mensal</option>
              </select>
            </header>
            <div className="keys">
              <span>Faturamento</span>
              <span>Despesas pagas</span>
            </div>
            {r.pontos.length ? (
              <ResponsiveContainer width="100%" height={248}>
                <AreaChart data={r.pontos} margin={{ right: 14, top: 15 }}>
                  <CartesianGrid vertical={false} stroke="#ede3d9" />
                  <XAxis
                    dataKey="periodo"
                    tickFormatter={(v) =>
                      date(v).slice(0, group === "DIARIO" ? 5 : 7)
                    }
                    minTickGap={24}
                    tickLine={false}
                    axisLine={false}
                  />
                  <YAxis
                    width={68}
                    tickFormatter={(v) =>
                      Number(v).toLocaleString("pt-BR", { notation: "compact" })
                    }
                    tickLine={false}
                    axisLine={false}
                  />
                  <Tooltip labelFormatter={date} formatter={money} />
                  <Area
                    name="Faturamento"
                    dataKey="faturamento"
                    stroke="#527963"
                    fill="#527963"
                    fillOpacity={0.1}
                    strokeWidth={2.5}
                    dot={{ r: 3 }}
                  />
                  <Area
                    name="Despesas pagas"
                    dataKey="despesas"
                    stroke="#b7654b"
                    fill="#b7654b"
                    fillOpacity={0.1}
                    strokeWidth={2.5}
                    dot={{ r: 3 }}
                  />
                </AreaChart>
              </ResponsiveContainer>
            ) : (
              <p className="notice">Sem movimentações neste período.</p>
            )}
          </section>
          {report && r.pontos.length > 0 && (
            <section className="panel scroll">
              <table>
                <thead>
                  <tr>
                    <th>Período</th>
                    <th>Faturamento</th>
                    <th>Despesas pagas</th>
                    <th>Saldo</th>
                  </tr>
                </thead>
                <tbody>
                  {r.pontos.map((p) => (
                    <tr key={p.periodo}>
                      <td>{date(p.periodo)}</td>
                      <td data-label="Faturamento">{money(p.faturamento)}</td>
                      <td data-label="Despesas pagas">{money(p.despesas)}</td>
                      <td data-label="Saldo">{money(p.saldo)}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </section>
          )}
        </>
      )}
      {!report && (
        <div className="recent">
          <Recent kind="faturamentos" start={start} end={end} />
          <Recent kind="despesas" start={start} end={end} />
        </div>
      )}
    </>
  );
}
