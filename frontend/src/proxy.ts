import { NextResponse, type NextRequest } from "next/server";

const CABECALHOS_DE_ORIGEM = ["x-forwarded-for", "x-real-ip", "forwarded", "x-forwarded-host", "x-forwarded-proto"];

function protegerApi(request: NextRequest) {
  // O IP do cliente é usado pela API no limite de tentativas. Por padrão, descartamos o que o cliente
  // afirma ser o seu IP; o Next.js passa adiante apenas o endereço real da conexão.
  // Atrás de um proxy reverso confiável que reescreve X-Forwarded-For, use CONFIAR_PROXY_REVERSO=true.
  if (process.env.CONFIAR_PROXY_REVERSO === "true") return NextResponse.next();
  const cabecalhos = new Headers(request.headers);
  for (const nome of CABECALHOS_DE_ORIGEM) cabecalhos.delete(nome);
  return NextResponse.next({ request: { headers: cabecalhos } });
}

export function proxy(request: NextRequest) {
  if (request.nextUrl.pathname.startsWith("/api/")) return protegerApi(request);
  const nonce = Buffer.from(crypto.randomUUID()).toString("base64");
  const dev = process.env.NODE_ENV === "development";
  const politica = [
    "default-src 'self'",
    `script-src 'self' 'nonce-${nonce}' 'strict-dynamic'${dev ? " 'unsafe-eval'" : ""}`,
    `style-src 'self'${dev ? " 'unsafe-inline'" : ` 'nonce-${nonce}'`}`,
    "img-src 'self' blob: data:",
    "font-src 'self'",
    "connect-src 'self'",
    "media-src 'self'",
    "object-src 'none'",
    "base-uri 'self'",
    "form-action 'self'",
    "frame-ancestors 'none'",
    "worker-src 'self'",
    "manifest-src 'self'",
    ...(dev ? [] : ["upgrade-insecure-requests"]),
  ].join("; ");

  const cabecalhos = new Headers(request.headers);
  cabecalhos.set("x-nonce", nonce);
  cabecalhos.set("Content-Security-Policy", politica);

  const resposta = NextResponse.next({ request: { headers: cabecalhos } });
  resposta.headers.set("Content-Security-Policy", politica);
  resposta.headers.set("Cache-Control", "no-store");
  return resposta;
}

export const config = {
  matcher: [
    {
      source: "/((?!_next/static|_next/image|favicon.ico).*)",
      missing: [
        { type: "header", key: "next-router-prefetch" },
        { type: "header", key: "purpose", value: "prefetch" },
      ],
    },
  ],
};
