import { useState } from "react";
import { useForm } from "react-hook-form";
import { Eye, EyeOff, ArrowRight } from "lucide-react";
import { Brand } from "../components/common";
import { Button } from "../components/ui/button";
import { api, cache, current, message } from "../lib/api";
export function Login() {
  const [show, set] = useState(false);
  const {
    register,
    handleSubmit,
    setError,
    formState: { errors, isSubmitting },
  } = useForm<{ username: string; password: string }>();
  return (
    <div className="login">
      <div className="art" aria-hidden="true">
        <div className="arch">
          <div className="sun" />
          <svg
            viewBox="0 0 300 440"
            fill="none"
            stroke="currentColor"
            strokeWidth="1.5"
          >
            <path d="M74 440Q52 274 199 111M85 305Q170 310 266 200M113 240Q65 211 76 124M85 360Q29 333 20 259" />
            {[
              [198, 112, 28],
              [157, 165, 65],
              [127, 214, 9],
              [224, 242, 54],
              [172, 278, 79],
              [78, 165, -17],
              [95, 218, -40],
              [51, 327, -30],
              [85, 354, 66],
            ].map(([x, y, a]) => (
              <path
                key={y}
                transform={"translate(" + x + " " + y + ") rotate(" + a + ")"}
                d="M0 0Q-39 -43 0 -105Q29 -47 0 0M0 0L0 -80"
              />
            ))}
          </svg>
        </div>
      </div>
      <section>
        <Brand />
        <h1>Boas-vindas</h1>
        <p>Entre para gerenciar seu studio.</p>
        <form
          onSubmit={handleSubmit(async (values) => {
            try {
              await api("/auth/login", "POST", values);
              const user = await current();
              if (!user)
                throw Error(
                  "Sessão indisponível. Confira os cookies do navegador.",
                );
              cache.setQueryData(["session"], user);
            } catch (e) {
              setError("root", { message: message(e) });
            }
          })}
        >
          <label>
            Usuário
            <input autoComplete="username" required {...register("username")} />
          </label>
          <label>
            Senha
            <span className="password">
              <input
                autoComplete="current-password"
                required
                type={show ? "text" : "password"}
                {...register("password")}
              />
              <Button
                variant="ghost"
                type="button"
                aria-label={show ? "Ocultar senha" : "Mostrar senha"}
                onClick={() => set(!show)}
              >
                {show ? <EyeOff /> : <Eye />}
              </Button>
            </span>
          </label>
          {errors.root && <p role="alert">{errors.root.message}</p>}
          <Button disabled={isSubmitting}>
            {isSubmitting ? "Entrando…" : "Entrar"}
            <ArrowRight />
          </Button>
        </form>
      </section>
    </div>
  );
}
