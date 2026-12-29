import { QueryClient, useQuery } from "@tanstack/react-query";
import { z } from "zod";
export const cache = new QueryClient({
  defaultOptions: { queries: { retry: false, staleTime: 0 } },
});
const session = z.object({ username: z.string(), role: z.string() });
export async function current() {
  const res = await fetch("/auth/me", { credentials: "include" });
  if ([401, 403].includes(res.status)) {
    csrf = undefined;
    cache.removeQueries({ queryKey: ["data"] });
    return null;
  }
  if (!res.ok) throw Error("Não foi possível verificar a sessão.");
  return session.parse(await res.json());
}
type Token = { token: string; headerName: string };
let csrf: Promise<Token> | undefined;
async function token() {
  const r = await fetch("/auth/csrf", { credentials: "include" });
  if (!r.ok) throw Error("Não foi possível iniciar uma sessão segura.");
  return (await r.json()) as Token;
}
async function refreshToken() {
  return await (csrf ??= token().catch((e) => {
    csrf = undefined;
    throw e;
  }));
}
export async function api<T = unknown>(
  path: string,
  method = "GET",
  data?: unknown,
): Promise<T> {
  const headers: Record<string, string> = { Accept: "application/json" };
  if (data !== undefined) headers["Content-Type"] = "application/json";
  if (method !== "GET") {
    const t = await refreshToken();
    headers[t.headerName] = t.token;
  }
  const res = await fetch(path, {
    method,
    headers,
    credentials: "include",
    body: JSON.stringify(data),
  });
  const body = await res.text();
  const json =
    body && res.headers.get("content-type")?.includes("json")
      ? JSON.parse(body)
      : undefined;
  if (res.status === 403) {
    csrf = undefined;
    if (!(await current())) reset();
    throw Error("Acesso recusado. Verifique sua sessão e tente novamente.");
  }
  if (!res.ok)
    throw Error(
      Object.values(json?.erros ?? {}).join(" ") ||
        json?.mensagem ||
        (res.status === 401
          ? "Usuário ou senha incorretos."
          : "Não foi possível concluir a operação."),
    );
  if (path === "/auth/login") {
    csrf = undefined;
    await refreshToken();
  }
  return json;
}
export function reset() {
  csrf = undefined;
  cache.removeQueries({ queryKey: ["data"] });
  cache.setQueryData(["session"], null);
}
export type Values = Record<string, string>;
export type Row = Record<string, string | number | boolean | null> & {
  id: number | string;
};
export type Page = {
  content: Row[];
  page: number;
  totalPages: number;
  totalElements: number;
};
export const paths = {
  clientes: "/clientes",
  procedimentos: "/procedimentos",
  faturamentos: "/financeiro/faturamentos",
  despesas: "/financeiro/despesas",
};
export type Module = keyof typeof paths;
export function useData<T>(path: string, params: Values = {}, enabled = true) {
  const search = new URLSearchParams(
    Object.entries(params).filter(([, v]) => v !== ""),
  ).toString();
  return useQuery({
    queryKey: ["data", path, search],
    queryFn: () => api<T>(path + (search ? "?" + search : "")),
    enabled,
  });
}
export const money = (n: unknown) =>
  Number(n).toLocaleString("pt-BR", { style: "currency", currency: "BRL" });
export const date = (v: unknown) =>
  String(v).slice(0, 10).split("-").reverse().join("/");
export const today = () => new Date().toLocaleDateString("sv-SE");
export const message = (e: unknown) =>
  e instanceof TypeError
    ? "Falha na conexão. Tente novamente."
    : (e as Error).message;
