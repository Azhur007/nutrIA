import type { Metadata, Viewport } from "next";
import { connection } from "next/server";
import type { ReactNode } from "react";
import "./globals.css";

export const metadata: Metadata = {
  title: "nutria. — orientação nutricional",
  description: "Sistema Virtual Inteligente de Orientação Nutricional",
  robots: { index: false, follow: false },
};

export const viewport: Viewport = {
  themeColor: "#467a39",
};

export default async function RaizLayout({ children }: { children: ReactNode }) {
  await connection();
  return (
    <html lang="pt-BR">
      <body>
        <a href="#conteudo" className="sr-only">Pular para o conteúdo</a>
        {children}
      </body>
    </html>
  );
}
