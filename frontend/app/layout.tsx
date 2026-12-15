import type { Metadata } from "next";
import { Geist, Geist_Mono } from "next/font/google";
import Link from "next/link";
import "./globals.css";

const geistSans = Geist({
  variable: "--font-geist-sans",
  subsets: ["latin"],
});

const geistMono = Geist_Mono({
  variable: "--font-geist-mono",
  subsets: ["latin"],
});

export const metadata: Metadata = {
  title: "안심콜랩 - 부재중 전화 판별",
  description: "걸려온 번호가 업무 전화인지 스팸·광고인지 3초 안에 확인하세요.",
  icons: {
    icon: "/logo.svg",
    shortcut: "/logo.svg",
    apple: "/logo.svg",
  },
};

export default function RootLayout({ children }: LayoutProps<"/">) {
  return (
    <html
      lang="ko"
      className={`${geistSans.variable} ${geistMono.variable} h-full antialiased`}
    >
      <body className="min-h-full bg-[#f6f9fc] text-slate-900">
        <header className="border-b border-slate-200/80 bg-white/90 backdrop-blur">
          <div className="mx-auto flex h-16 max-w-6xl items-center justify-between px-4 sm:px-6 lg:px-8">
            <Link href="/" className="flex items-center gap-2.5">
              <img src="/logo.svg" alt="안심콜랩 로고" className="h-9 w-9" />
              <span className="text-xl font-extrabold tracking-tight text-slate-900">안심콜랩</span>
            </Link>
            <nav className="flex items-center gap-3">
              <Link
                href="/login"
                className="rounded-full bg-[#0b8cff] px-5 py-2 text-sm font-semibold text-white shadow-sm transition hover:bg-[#0078e6]"
              >
                로그인
              </Link>
            </nav>
          </div>
        </header>
        {children}
      </body>
    </html>
  );
}
