import { Flower2, X } from "lucide-react";
import { useRef, useEffect, type ReactNode } from "react";
import { Button } from "./ui/button";
import { message } from "../lib/api";
export function Brand() {
  return (
    <div className="brand">
      <Flower2 size={35} strokeWidth={1.35} />
      Meu Studio
    </div>
  );
}
export function Modal({
  title,
  close,
  children,
}: {
  title: string;
  close: () => void;
  children: ReactNode;
}) {
  const ref = useRef<HTMLDialogElement>(null);
  useEffect(() => {
    ref.current?.showModal();
  }, []);
  return (
    <dialog
      ref={ref}
      aria-labelledby="title"
      onCancel={(e) => {
        e.preventDefault();
        close();
      }}
    >
      <header>
        <h2 id="title">{title}</h2>
        <Button variant="ghost" aria-label="Fechar" onClick={close}>
          <X />
        </Button>
      </header>
      {children}
    </dialog>
  );
}
export function Status({
  query,
  empty = false,
}: {
  query: { error: unknown; isPending: boolean; refetch: () => unknown };
  empty?: boolean;
}) {
  return query.error ? (
    <div className="notice" role="alert">
      {message(query.error)}{" "}
      <Button variant="outline" onClick={() => query.refetch()}>
        Tentar novamente
      </Button>
    </div>
  ) : query.isPending ? (
    <div className="notice" role="status">
      Carregando…
    </div>
  ) : empty ? (
    <div className="notice">Nenhum registro encontrado.</div>
  ) : null;
}
