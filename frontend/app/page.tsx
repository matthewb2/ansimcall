"use client";

import { useRouter } from "next/navigation";
import { useState } from "react";

export default function Home() {
  const router = useRouter();
  const [phone, setPhone] = useState("");

  function onSubmit(e: React.FormEvent) {
    e.preventDefault();
    const p = phone.trim();
    if (!p) return;
    router.push(`/result?phone=${encodeURIComponent(p)}`);
  }

  return (
    <main className="flex min-h-[calc(100vh-65px)] items-center justify-center px-4">
      <div className="w-full max-w-3xl -mt-20">
        <div className="mb-10 text-center">
          <h1 className="text-4xl font-extrabold tracking-tight text-slate-900 sm:text-5xl">
            놓친 전화, <span className="text-[#0b8cff]">받아도 될까?</span>
          </h1>
          <p className="mt-4 text-base text-slate-500">
            스팸·광고 여부와 업무 전화 가능성을 한눈에 확인할 수 있습니다.
          </p>
        </div>

        <form onSubmit={onSubmit} className="mx-auto w-full max-w-2xl">
          <div className="relative">
            <div className="pointer-events-none absolute inset-y-0 left-0 flex items-center pl-5 text-slate-400">
              <svg width="22" height="22" viewBox="0 0 24 24" fill="none" aria-hidden="true">
                <path d="M21 21l-4.3-4.3m1.8-5.2a7 7 0 11-14 0 7 7 0 0114 0z" stroke="currentColor" strokeWidth="2" strokeLinecap="round" />
              </svg>
            </div>
            <label className="sr-only" htmlFor="phone">전화번호 검색</label>
            <input
              id="phone"
              value={phone}
              onChange={(e) => setPhone(e.target.value)}
              placeholder="전화번호를 입력하세요"
              className="w-full rounded-full border border-slate-200 bg-white py-4 pl-13 pr-36 text-base text-slate-900 shadow-[0_8px_30px_rgba(11,140,255,0.08)] outline-none transition placeholder:text-slate-400 focus:border-[#0b8cff] focus:ring-4 focus:ring-[#0b8cff]/10"
            />
            <button
              type="submit"
              disabled={!phone.trim()}
              className="absolute right-2 top-1/2 -translate-y-1/2 rounded-full bg-[#0b8cff] px-6 py-3 text-sm font-bold text-white shadow-sm transition hover:bg-[#0078e6] disabled:cursor-not-allowed disabled:opacity-50"
            >
              검색하기
            </button>
          </div>
        </form>

        <div className="mt-6 flex flex-wrap items-center justify-center gap-x-3 gap-y-2 text-sm text-slate-500">
          <span className="text-slate-400">추천 검색</span>
          {["02-3390-8201", "070-1234-5678", "010-1234-5678"].map((n) => (
            <button
              key={n}
              type="button"
              onClick={() => setPhone(n)}
              className="rounded-full border border-slate-200 bg-white px-3 py-1.5 text-slate-600 transition hover:border-[#0b8cff]/40 hover:text-[#0b8cff]"
            >
              {n}
            </button>
          ))}
        </div>

        <div className="mt-8 text-center">
          <button
            type="button"
            onClick={() => router.push(phone.trim() ? `/report?phone=${encodeURIComponent(phone.trim())}` : "/report")}
            className="rounded-full border border-[#0b8cff]/25 bg-[#0b8cff]/5 px-6 py-3 text-sm font-semibold text-[#0b8cff] transition hover:bg-[#0b8cff]/10"
          >
            번호 제보하기
          </button>
        </div>

        <div className="mx-auto mt-14 grid max-w-2xl grid-cols-3 gap-4 text-center">
          {[
            { title: "스팸 판별", desc: "제보·패턴 기반 위험도 분석" },
            { title: "시간대 분석", desc: "KST 기준 통화 패턴 확인" },
            { title: "행동 가이드", desc: "콜백/차단 판단까지 3초" },
          ].map((item) => (
            <div key={item.title} className="rounded-2xl border border-slate-200/80 bg-white px-4 py-5 shadow-sm">
              <p className="text-sm font-semibold text-slate-800">{item.title}</p>
              <p className="mt-1 text-xs leading-5 text-slate-500">{item.desc}</p>
            </div>
          ))}
        </div>
      </div>
    </main>
  );
}
