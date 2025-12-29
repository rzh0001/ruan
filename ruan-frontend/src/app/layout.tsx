import type { Metadata } from "next";
import "./globals.css";
import { Providers } from "@/modules/commons/components/Providers";

export const metadata: Metadata = {
  title: "Ruan 管理系统",
  description: "基于 Next.js 的现代化管理系统",
};

export default function RootLayout({
  children,
}: Readonly<{
  children: React.ReactNode;
}>) {
  return (
    <html lang="zh-CN">
      <body className="font-sans">
        <Providers>
          {children}
        </Providers>
      </body>
    </html>
  );
}
