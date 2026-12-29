import { createRoot } from "react-dom/client";
import { useState, useEffect, lazy, Suspense } from "react";
import {
  BrowserRouter,
  Routes,
  Route,
  Navigate,
  NavLink,
  useLocation,
} from "react-router-dom";
import { QueryClientProvider, useQuery } from "@tanstack/react-query";
import {
  LayoutDashboard,
  CalendarDays,
  UsersRound,
  Scissors,
  Wallet,
  ReceiptText,
  ChartNoAxesCombined,
  LogOut,
  Menu,
  X,
} from "lucide-react";
import { cache, api, current, reset, message, type Module } from "./lib/api";
import { Brand, Status } from "./components/common";
import { Button } from "./components/ui/button";
import { Login } from "./features/Login";
import { Records } from "./features/Records";
import "@fontsource-variable/inter/index.css";
import "@fontsource-variable/playfair-display/index.css";
import "./style.css";
const Agenda = lazy(() => import("./features/Agenda"));
const Overview = lazy(() => import("./features/Overview"));
const nav = [
  ["dashboard", "Visão geral", LayoutDashboard],
  ["agenda", "Agenda", CalendarDays],
  ["clientes", "Clientes", UsersRound],
  ["procedimentos", "Procedimentos", Scissors],
  ["faturamentos", "Faturamentos", Wallet],
  ["despesas", "Despesas", ReceiptText],
  ["resultados", "Resultados", ChartNoAxesCombined],
] as const;
function App() {
  const { pathname } = useLocation();
  const [open, setOpen] = useState(false);
  const [error, setError] = useState("");
  const session = useQuery({
    queryKey: ["session"],
    queryFn: current,
    staleTime: 0,
  });
  useEffect(() => {
    setOpen(false);
    window.scrollTo(0, 0);
  }, [pathname]);
  if (session.isPending || session.error) return <Status query={session} />;
  if (!session.data)
    return pathname === "/app/login" ? (
      <Login />
    ) : (
      <Navigate to="/app/login" replace />
    );
  const { username, role } = session.data;
  return (
    <div
      className="shell"
      onKeyDown={(e) => {
        if (e.key === "Escape") setOpen(false);
      }}
    >
      <div className="mobile">
        <Brand />
        <Button variant="ghost" aria-label="Menu" onClick={() => setOpen(true)}>
          <Menu />
        </Button>
      </div>
      {open && <div className="shade" onClick={() => setOpen(false)} />}
      <aside className={open ? "open" : ""}>
        <Brand />
        <Button
          className="close"
          variant="ghost"
          aria-label="Fechar menu"
          onClick={() => setOpen(false)}
        >
          <X />
        </Button>
        <nav>
          {nav.map(([key, title, Icon], i) => (
            <div key={key}>
              {(i === 0 || i === 4) && (
                <small>{i ? "Financeiro" : "Studio"}</small>
              )}
              <NavLink to={"/app/" + key}>
                <Icon />
                {title}
              </NavLink>
            </div>
          ))}
        </nav>
        <footer>
          <b>{username[0].toUpperCase()}</b>
          <div>
            {username}
            <p>{role === "ADMIN" ? "Administrador" : "Usuário"}</p>
          </div>
          <Button
            aria-label="Sair"
            variant="ghost"
            onClick={async () => {
              try {
                await api("/auth/logout", "POST");
                setError("");
                reset();
              } catch (e) {
                setError(message(e));
              }
            }}
          >
            <LogOut />
          </Button>
        </footer>
        {error && <p role="alert">{error}</p>}
      </aside>
      <main>
        <Suspense fallback={<p>Carregando…</p>}>
          <Routes>
            {nav.map(([key, title]) => (
              <Route
                key={key}
                path={"/app/" + key}
                element={
                  key === "agenda" ? (
                    <Agenda key={username} username={username} />
                  ) : key === "dashboard" || key === "resultados" ? (
                    <Overview key={key} report={key === "resultados"} />
                  ) : (
                    <Records key={key} title={title} kind={key as Module} />
                  )
                }
              />
            ))}
            <Route
              path="*"
              element={<Navigate replace to="/app/dashboard" />}
            />
          </Routes>
        </Suspense>
      </main>
    </div>
  );
}
createRoot(document.getElementById("root")!).render(
  <QueryClientProvider client={cache}>
    <BrowserRouter>
      <App />
    </BrowserRouter>
  </QueryClientProvider>,
);
