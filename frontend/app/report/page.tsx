"use client";

import Link from "next/link";
import { useSearchParams } from "next/navigation";
import { Suspense, useState } from "react";

const TAG_OPTIONS = [
  { value: "LOTTO_SPAM", label: "로또스팸" },
  { value: "LOAN_FINANCE", label: "대출·재테크" },
  { value: "MARKETING", label: "영업·마케팅" },
  { value: "BUSINESS_CONTACT", label: "업무·거래처" },
  { value: "DELIVERY", label: "배송/택배" },
  { value: "GOVERNMENT_IMPERSONATION", label: "기관 사칭" },
  { value: "PHISHING", label: "피싱/사기" },
  { value: "OTHER", label: "기타" },
];

function ReportContent() {
  const sp = useSearchParams();
  const [phone, setPhone] = useState(sp.get("phone") || "");
  const [calledAt, setCalledAt] = useState(sp.get("calledAt") || "");
  const [direction, setDirection] = useState<"SPAM" | "BUSINESS">("SPAM");
  const [tag, setTag] = useState("LOTTO_SPAM");
  const [memo, setMemo] = useState("");
  const [loading, setLoading] = useState(false);
  const [msg, setMsg] = useState<{ type: "ok" | "err"; text: string } | null>(null);

  async function submit(e: React.FormEvent) {
    e.preventDefault();
    setLoading(true);
    setMsg(null);
    try {
      const body: Record<string, unknown> = { direction, tag, memo: memo || undefined };
      if (calledAt) body.calledAt = `${calledAt}:00+09:00`;
      const res = await fetch(`/api/v1/phones/${encodeURIComponent(phone.trim())}/reports`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(body),
      });
      const json = await res.json();
      if (!res.ok || !json.success) throw new Error(json.error?.message || "제보 등록에 실패했습니다.");
      setMsg({ type: "ok", text: "제보가 등록되었습니다. 감사합니다." });
      setMemo("");
    } catch (err) {
      setMsg({ type: "err", text: err instanceof Error ? err.message : "제보 등록에 실패했습니다." });
    } finally {
      setLoading(false);
    }
  }

  return (
    <main className="min-h-[calc(100vh-65px)] bg-[#f6f9fc] px-4 py-10">
      <div className="mx-auto max-w-2xl">
        <div className="mb-6 flex items-center justify-between">
          <div>
            <p className="text-sm font-semibold text-[#0b8cff]">안심콜랩 제보</p>
            <h1 className="mt-2 text-3xl font-bold tracking-tight text-slate-900">번호 제보하기</h1>
            <p className="mt-2 text-sm text-slate-500">제보해 주신 정보는 다른 사용자의 판단에 도움이 됩니다.</p>
          </div>
          <Link href="/" className="rounded-full border border-slate-200 bg-white px-4 py-2 text-sm font-medium text-slate-700 hover:bg-slate-50">
            홈으로
          </Link>
        </div>

        <form onSubmit={submit} className="rounded-3xl border border-slate-200 bg-white p-6 shadow-[0_8px_30px_rgba(15,23,42,0.06)]">
          <div className="grid gap-4">
            <label className="block">
              <span className="mb-2 block text-sm font-medium text-slate-700">전화번호</span>
              <input value={phone} onChange={(e) => setPhone(e.target.value)} placeholder="예: 02-3390-8201" required className="w-full rounded-xl border border-slate-200 bg-white px-4 py-3 text-sm text-slate-900 outline-none transition placeholder:text-slate-400 focus:border-[#0b8cff] focus:ring-4 focus:ring-[#0b8cff]/10" />
            </label>
            <label className="block">
              <span className="mb-2 block text-sm font-medium text-slate-700">걸려온 시각 (선택, KST)</span>
              <input type="datetime-local" value={calledAt} onChange={(e) => setCalledAt(e.target.value)} className="w-full rounded-xl border border-slate-200 bg-white px-4 py-3 text-sm text-slate-900 outline-none transition focus:border-[#0b8cff] focus:ring-4 focus:ring-[#0b8cff]/10" />
            </label>
            <div className="grid gap-4 sm:grid-cols-2">
              <label className="block">
                <span className="mb-2 block text-sm font-medium text-slate-700">제보 유형</span>
                <select value={direction} onChange={(e) => setDirection(e.target.value as "SPAM" | "BUSINESS")} className="w-full rounded-xl border border-slate-200 bg-white px-4 py-3 text-sm text-slate-900 outline-none transition focus:border-[#0b8cff] focus:ring-4 focus:ring-[#0b8cff]/10">
                  <option value="SPAM">스팸/광고</option>
                  <option value="BUSINESS">업무/정상 연락</option>
                </select>
              </label>
              <label className="block">
                <span className="mb-2 block text-sm font-medium text-slate-700">태그</span>
                <select value={tag} onChange={(e) => setTag(e.target.value)} className="w-full rounded-xl border border-slate-200 bg-white px-4 py-3 text-sm text-slate-900 outline-none transition focus:border-[#0b8cff] focus:ring-4 focus:ring-[#0b8cff]/10">
                  {TAG_OPTIONS.map((t) => <option key={t.value} value={t.value}>{t.label}</option>)}
                </select>
              </label>
            </div>
            <label className="block">
              <span className="mb-2 block text-sm font-medium text-slate-700">메모 (선택)</span>
              <textarea value={memo} onChange={(e) => setMemo(e.target.value)} rows={4} placeholder="예: 로또 당첨 안내라고 하며 콜백을 유도함" className="w-full rounded-xl border border-slate-200 bg-white px-4 py-3 text-sm text-slate-900 outline-none transition placeholder:text-slate-400 focus:border-[#0b8cff] focus:ring-4 focus:ring-[#0b8cff]/10" />
            </label>

            {msg && (
              <div className={`rounded-xl px-4 py-3 text-sm ${msg.type === "ok" ? "border border-emerald-200 bg-emerald-50 text-emerald-800" : "border border-rose-200 bg-rose-50 text-rose-800"}`}>
                {msg.text}
              </div>
            )}

            <div className="flex items-center justify-between gap-4 pt-2">
              <p className="text-xs text-slate-500">개인정보는 자동 마스킹되며, 반복 제보는 제한될 수 있습니다.</p>
              <button type="submit" disabled={loading || !phone.trim()} className="rounded-full bg-[#0b8cff] px-6 py-3 text-sm font-semibold text-white transition hover:bg-[#0078e6] disabled:opacity-60">
                {loading ? "등록 중..." : "제보 등록"}
              </button>
            </div>
          </div>
        </form>
      </div>
    </main>
  );
}

export default function ReportPage() {
  return (
    <Suspense fallback={<main className="min-h-[calc(100vh-65px)] bg-[#f6f9fc] p-10 text-slate-600">불러오는 중...</main>}>
      <ReportContent />
    </Suspense>
  );
}
