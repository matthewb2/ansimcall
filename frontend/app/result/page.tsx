"use client";

import Link from "next/link";
import { useSearchParams } from "next/navigation";
import { Suspense, useEffect, useMemo, useState } from "react";

type Verdict = {
  status: "HIGH_RISK_SPAM" | "SUSPICIOUS" | "LIKELY_BUSINESS" | "UNKNOWN" | string;
  spamScore: number;
  businessLikelihood: number;
  recommendedAction: string;
};
type CallPattern = { sampleCount: number; businessHoursRatio: number; offHoursRatio: number; lateNightRatio: number; weekendRatio: number; lookupCalledAtKst: string | null; };
type Briefing = { headline: string; verdict: string; recommendedAction: string; confidence: number; businessSignals: string[]; spamSignals: string[]; nextSteps: string[]; source: string; generatedAt: string; };
type LookupData = { phoneNumber: string; e164: string; lineType: string; verdict: Verdict; spamReportCount: number; businessReportCount: number; totalReportCount: number; callPattern: CallPattern; briefing: Briefing; reasons: string[]; checkedAt: string; };
type ApiResponse<T> = { success: boolean; data: T; error?: { code: string; message: string } };
type ReportForm = { direction: "SPAM" | "BUSINESS"; tag: string; memo: string; calledAt: string; reporterId: string };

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

const VERDICT_META: Record<string, { label: string; tone: string; badge: string; ring: string; desc: string }> = {
  HIGH_RISK_SPAM: { label: "고위험 스팸·광고 전화", tone: "text-rose-600", badge: "bg-rose-500/15 text-rose-700 border-rose-400/30", ring: "border-rose-400/30 bg-rose-500/10", desc: "콜백 불필요. 스팸·광고 가능성이 매우 높습니다." },
  SUSPICIOUS: { label: "주의가 필요한 전화", tone: "text-amber-700", badge: "bg-amber-500/15 text-amber-800 border-amber-400/30", ring: "border-amber-400/30 bg-amber-500/10", desc: "바로 회신하기보다 번호와 목적을 먼저 확인하세요." },
  LIKELY_BUSINESS: { label: "업무 전화 가능성 높음", tone: "text-emerald-700", badge: "bg-emerald-500/15 text-emerald-800 border-emerald-400/30", ring: "border-emerald-400/30 bg-emerald-500/10", desc: "업무 연락 가능성이 있지만 공식 채널 확인을 권장합니다." },
  UNKNOWN: { label: "정보 부족", tone: "text-slate-700", badge: "bg-slate-500/15 text-slate-800 border-slate-400/30", ring: "border-slate-400/30 bg-slate-500/10", desc: "제보/패턴 데이터가 부족합니다. 신중하게 응대하세요." },
};

const ACTION_LABEL: Record<string, string> = { BLOCK_AND_NO_CALLBACK: "콜백하지 말고 차단하기", VERIFY_BEFORE_CALLBACK: "확인 후 회신하기", SAFE_TO_RETURN: "안전하게 회신 가능(확인 권장)" };
function pct(v: number) { return `${Math.round(v * 100)}%`; }
function formatKst(iso: string | null) { if (!iso) return "-"; const d = new Date(iso); if (Number.isNaN(d.getTime())) return iso; return d.toLocaleString("ko-KR", { timeZone: "Asia/Seoul", hour12: false }); }

function ResultContent() {
  const sp = useSearchParams();
  const phone = sp.get("phone") || "";
  const calledAt = sp.get("calledAt") || "";

  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [data, setData] = useState<LookupData | null>(null);

  const [showReport, setShowReport] = useState(false);
  const [reportPhone, setReportPhone] = useState(phone);
  const [reporting, setReporting] = useState(false);
  const [reportMsg, setReportMsg] = useState<{ type: "ok" | "err"; text: string } | null>(null);
  const [reportForm, setReportForm] = useState<ReportForm>({ direction: "SPAM", tag: "LOTTO_SPAM", memo: "", calledAt: calledAt, reporterId: "" });

  useEffect(() => {
    if (!phone) { setError("전화번호가 없습니다."); setLoading(false); return; }
    let cancelled = false;
    (async () => {
      setLoading(true); setError(null);
      try {
        const params = new URLSearchParams({ context: "missed_call" });
        if (calledAt) params.set("calledAt", `${calledAt}:00+09:00`);
        const res = await fetch(`/api/v1/phones/${encodeURIComponent(phone)}/lookup?${params.toString()}`);
        const json: ApiResponse<LookupData> = await res.json();
        if (!res.ok || !json.success) throw new Error(json.error?.message || "조회에 실패했습니다.");
        if (!cancelled) { setData(json.data); setReportPhone(json.data.phoneNumber); setReportForm((p) => ({ ...p, calledAt: calledAt || p.calledAt })); }
      } catch (e) {
        if (!cancelled) setError(e instanceof Error ? e.message : "조회에 실패했습니다.");
      } finally { if (!cancelled) setLoading(false); }
    })();
    return () => { cancelled = true; };
  }, [phone, calledAt]);

  const meta = useMemo(() => VERDICT_META[data?.verdict.status ?? "UNKNOWN"] ?? VERDICT_META.UNKNOWN, [data]);
  const evidenceCards = useMemo(() => {
    if (!data) return [];
    const p = data.callPattern;
    return [
      { title: "발신/제보 패턴", hint: "크라우드소싱 신호", body: data.totalReportCount > 0 ? `누적 제보 ${data.totalReportCount}건 (스팸 ${data.spamReportCount}건 / 업무 ${data.businessReportCount}건). 사용자 제보 기반으로 위험도를 보정했습니다.` : "아직 누적 제보가 충분하지 않습니다. 첫 제보가 판단 정확도를 높입니다." },
      { title: "통화 시간대 집중도 (KST)", hint: "행동 패턴", body: p.sampleCount > 0 ? `샘플 ${p.sampleCount}건 기준 업무시간 ${pct(p.businessHoursRatio)}, 업무시간 외 ${pct(p.offHoursRatio)}, 심야 ${pct(p.lateNightRatio)}, 주말 ${pct(p.weekendRatio)} 비중입니다.` : "걸려온 시각 제보가 없어 시간대 패턴을 아직 계산하지 못했습니다." },
      { title: "번호/회선 메타 정보", hint: "기본 메타데이터", body: `표준 번호 ${data.phoneNumber} (${data.e164}), 회선 유형 ${data.lineType}. 판정 점수는 스팸 ${data.verdict.spamScore} / 업무 가능성 ${data.verdict.businessLikelihood} 입니다.` },
    ];
  }, [data]);

  async function submitReport() {
    setReporting(true); setReportMsg(null);
    try {
      const body: Record<string, unknown> = { direction: reportForm.direction, tag: reportForm.tag, memo: reportForm.memo || undefined, reporterId: reportForm.reporterId || undefined };
      if (reportForm.calledAt) body.calledAt = `${reportForm.calledAt}:00+09:00`;
      const res = await fetch(`/api/v1/phones/${encodeURIComponent(reportPhone)}/reports`, { method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify(body) });
      const json = await res.json();
      if (!res.ok || !json.success) throw new Error(json.error?.message || "제보 등록에 실패했습니다.");
      setReportMsg({ type: "ok", text: "제보가 등록되었습니다. 판별 결과에 반영됩니다." }); setShowReport(false);
    } catch (e) { setReportMsg({ type: "err", text: e instanceof Error ? e.message : "제보 등록에 실패했습니다." }); }
    finally { setReporting(false); }
  }

  return (
    <main className="min-h-[calc(100vh-65px)] bg-[#f6f9fc]">
      <div className="mx-auto max-w-6xl px-4 py-10 sm:px-6 lg:px-8">
        <header className="mb-8 flex flex-col gap-4 sm:flex-row sm:items-end sm:justify-between">
          <div>
            <p className="mb-2 inline-flex rounded-full border border-[#0b8cff]/20 bg-[#0b8cff]/10 px-3 py-1 text-xs font-medium text-[#0b8cff]">안심콜랩 · missed-call briefing</p>
            <h1 className="text-3xl font-bold tracking-tight text-slate-900 sm:text-4xl">판별 결과</h1>
            <p className="mt-2 text-sm text-slate-600">조회 번호: <span className="font-semibold text-slate-900">{phone || "-"}</span></p>
          </div>
          <Link href="/" className="inline-flex rounded-2xl border border-slate-200 bg-white px-4 py-3 text-sm font-medium text-slate-700 hover:bg-slate-50">다른 번호 검색</Link>
        </header>

        {loading && <div className="rounded-2xl border border-slate-200 bg-white px-4 py-6 text-sm text-slate-700">조회 중입니다...</div>}
        {error && <div className="rounded-2xl border border-rose-400/30 bg-rose-500/10 px-4 py-3 text-sm text-rose-800">{error} <span className="ml-2 text-rose-700/80">(백엔드 서버 연결을 확인하세요)</span></div>}

        {data && (
          <div className="space-y-6">
            <section className={`rounded-3xl border p-6 ${meta.ring}`}>
              <div className="flex flex-col gap-5 lg:flex-row lg:items-start lg:justify-between">
                <div className="max-w-3xl">
                  <div className="mb-3 flex flex-wrap items-center gap-2">
                    <span className={`inline-flex rounded-full border px-3 py-1 text-sm font-semibold ${meta.badge}`}>{meta.label}</span>
                    <span className="rounded-full border border-slate-200 bg-white px-3 py-1 text-sm text-slate-700">권장 행동: {ACTION_LABEL[data.verdict.recommendedAction] ?? data.verdict.recommendedAction}</span>
                  </div>
                  <h2 className="text-2xl font-bold text-slate-900 sm:text-3xl">{data.phoneNumber}<span className={`ml-3 text-lg font-semibold ${meta.tone}`}>{meta.desc}</span></h2>
                  <p className="mt-4 text-base leading-7 text-slate-800">{data.briefing.headline}</p>
                  <p className="mt-2 text-sm text-slate-600">조회 시각(KST): {formatKst(data.checkedAt)}{data.callPattern.lookupCalledAtKst ? ` · 부재중 시각(KST): ${formatKst(data.callPattern.lookupCalledAtKst)}` : ""}</p>
                </div>
                <div className="grid min-w-[260px] grid-cols-2 gap-3">
                  <ScoreCard label="스팸 위험도" value={data.verdict.spamScore} color="rose" />
                  <ScoreCard label="업무 가능성" value={data.verdict.businessLikelihood} color="emerald" />
                  <div className="col-span-2 rounded-2xl border border-slate-200 bg-slate-50 p-4">
                    <div className="text-xs text-slate-500">브리핑 신뢰도 / 출처</div>
                    <div className="mt-1 flex items-end justify-between"><span className="text-2xl font-bold text-slate-900">{data.briefing.confidence}%</span><span className="text-xs text-slate-600">{data.briefing.source}</span></div>
                  </div>
                </div>
              </div>
            </section>

            <section>
              <div className="mb-3 flex items-center justify-between"><h3 className="text-lg font-semibold text-slate-900">핵심 근거</h3><p className="text-sm text-slate-500">왜 이런 판정이 나왔는지 3가지로 요약</p></div>
              <div className="grid gap-4 md:grid-cols-3">
                {evidenceCards.map((card, i) => (
                  <div key={card.title} className="rounded-2xl border border-slate-200 bg-white p-5">
                    <div className="mb-3 flex items-center gap-2"><span className="inline-flex h-7 w-7 items-center justify-center rounded-full bg-[#0b8cff]/10 text-sm font-bold text-[#0b8cff]">{i + 1}</span><span className="text-xs font-medium text-[#0b8cff]">{card.hint}</span></div>
                    <h4 className="text-base font-semibold text-slate-900">{card.title}</h4>
                    <p className="mt-2 text-sm leading-6 text-slate-600">{card.body}</p>
                  </div>
                ))}
              </div>
            </section>

            <section className="grid gap-4 lg:grid-cols-2">
              <div className="rounded-2xl border border-slate-200 bg-white p-5">
                <h3 className="text-lg font-semibold text-slate-900">권장 후속 조치</h3>
                <ul className="mt-4 space-y-3">
                  {(data.briefing.nextSteps?.length ? data.briefing.nextSteps : ["공식 채널로 번호를 확인하세요."]).map((step, idx) => (
                    <li key={idx} className="flex gap-3 text-sm leading-6 text-slate-700"><span className="mt-0.5 inline-flex h-5 w-5 flex-none items-center justify-center rounded-full bg-emerald-400/15 text-emerald-700">✓</span><span>{step}</span></li>
                  ))}
                </ul>
                <div className="mt-5 rounded-xl border border-amber-400/20 bg-amber-50 p-3 text-sm text-amber-800">콜백 전 확인: 모르는 번호에 회신하면 활성 번호로 분류되거나 추가 스팸으로 이어질 수 있습니다.</div>
              </div>
              <div className="rounded-2xl border border-slate-200 bg-white p-5">
                <h3 className="text-lg font-semibold text-slate-900">판단 신호 상세</h3>
                <div className="mt-4 grid gap-4 sm:grid-cols-2">
                  <SignalList title="스팸/주의 신호" items={data.briefing.spamSignals?.length ? data.briefing.spamSignals : data.reasons.filter(r => /스팸|심야|외|주말|주의/.test(r))} empty="뚜렷한 스팸 신호 없음" tone="rose" />
                  <SignalList title="업무 가능성 신호" items={data.briefing.businessSignals?.length ? data.briefing.businessSignals : data.reasons.filter(r => /업무|유선|대표|080|안전/.test(r))} empty="뚜렷한 업무 신호 없음" tone="emerald" />
                </div>
              </div>
            </section>

            <section className="rounded-2xl border border-slate-200 bg-white p-5">
              <h3 className="text-lg font-semibold text-slate-900">수집된 패턴 데이터 (KST 기준)</h3>
              <div className="mt-4 grid gap-3 sm:grid-cols-2 lg:grid-cols-5">
                <MiniStat label="샘플 수" value={`${data.callPattern.sampleCount}건`} />
                <MiniStat label="업무시간 비중" value={pct(data.callPattern.businessHoursRatio)} />
                <MiniStat label="업무시간 외" value={pct(data.callPattern.offHoursRatio)} />
                <MiniStat label="심야 비중" value={pct(data.callPattern.lateNightRatio)} />
                <MiniStat label="주말 비중" value={pct(data.callPattern.weekendRatio)} />
              </div>
              <details className="mt-4 rounded-xl border border-slate-200 bg-slate-50 p-4">
                <summary className="cursor-pointer text-sm font-medium text-slate-700">규칙 엔진 근거 전체 보기</summary>
                <ul className="mt-3 list-disc space-y-1 pl-5 text-sm text-slate-600">{data.reasons.map((r, i) => <li key={i}>{r}</li>)}</ul>
              </details>
            </section>

            <section className="rounded-2xl border border-slate-200 bg-white p-5">
              <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
                <div><h3 className="text-lg font-semibold text-slate-900">이 번호에 대한 정보가 있나요?</h3><p className="mt-1 text-sm text-slate-500">제보가 쌓이면 판별 정확도가 올라갑니다.</p></div>
                <button onClick={() => { setShowReport((v) => !v); setReportPhone(data.phoneNumber); setReportForm((prev) => ({ ...prev, calledAt: prev.calledAt || calledAt })); setReportMsg(null); }} className="rounded-2xl border border-[#0b8cff]/20 bg-[#0b8cff]/10 px-5 py-3 text-sm font-semibold text-[#0b8cff] transition hover:bg-[#0b8cff]/15">{showReport ? "제보 닫기" : "제보하기"}</button>
              </div>
              {reportMsg && <div className={`mt-4 rounded-xl px-4 py-3 text-sm ${reportMsg.type === "ok" ? "border border-emerald-400/30 bg-emerald-50 text-emerald-800" : "border border-rose-400/30 bg-rose-50 text-rose-800"}`}>{reportMsg.text}</div>}
              {showReport && (
                <div className="mt-5 grid gap-4 border-t border-slate-200 pt-5">
                  <div className="grid gap-4 sm:grid-cols-2">
                    <label className="block"><span className="mb-2 block text-sm font-medium text-slate-700">제보할 번호</span><input value={reportPhone} onChange={(e) => setReportPhone(e.target.value)} className="w-full rounded-2xl border border-slate-200 bg-white px-4 py-3 text-sm text-slate-900 outline-none ring-[#0b8cff]/20 focus:ring" /></label>
                    <label className="block"><span className="mb-2 block text-sm font-medium text-slate-700">걸려온 시각 (선택, KST)</span><input type="datetime-local" value={reportForm.calledAt} onChange={(e) => setReportForm({ ...reportForm, calledAt: e.target.value })} className="w-full rounded-2xl border border-slate-200 bg-white px-4 py-3 text-sm text-slate-900 outline-none ring-[#0b8cff]/20 focus:ring" /></label>
                  </div>
                  <div className="grid gap-4 sm:grid-cols-2">
                    <label className="block"><span className="mb-2 block text-sm font-medium text-slate-700">제보 유형</span><select value={reportForm.direction} onChange={(e) => setReportForm({ ...reportForm, direction: e.target.value as "SPAM" | "BUSINESS" })} className="w-full rounded-2xl border border-slate-200 bg-white px-4 py-3 text-sm text-slate-900 outline-none ring-[#0b8cff]/20 focus:ring"><option value="SPAM">스팸/광고</option><option value="BUSINESS">업무/정상 연락</option></select></label>
                    <label className="block"><span className="mb-2 block text-sm font-medium text-slate-700">태그</span><select value={reportForm.tag} onChange={(e) => setReportForm({ ...reportForm, tag: e.target.value })} className="w-full rounded-2xl border border-slate-200 bg-white px-4 py-3 text-sm text-slate-900 outline-none ring-[#0b8cff]/20 focus:ring">{TAG_OPTIONS.map((t) => (<option key={t.value} value={t.value}>{t.label}</option>))}</select></label>
                  </div>
                  <label className="block"><span className="mb-2 block text-sm font-medium text-slate-700">메모 (선택)</span><textarea value={reportForm.memo} onChange={(e) => setReportForm({ ...reportForm, memo: e.target.value })} placeholder="예: 로또 당첨 안내라고 하며 콜백을 유도함" rows={3} className="w-full rounded-2xl border border-slate-200 bg-white px-4 py-3 text-sm text-slate-900 outline-none ring-[#0b8cff]/20 placeholder:text-slate-400 focus:ring" /></label>
                  <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between"><p className="text-xs text-slate-500">개인정보(전화번호/계좌 등)는 자동 마스킹 처리됩니다. 동일 번호 반복 제보는 잠시 제한될 수 있습니다.</p><button onClick={submitReport} disabled={reporting || !reportPhone.trim()} className="rounded-2xl bg-emerald-600 px-6 py-3 text-sm font-semibold text-white transition hover:bg-emerald-700 disabled:cursor-not-allowed disabled:opacity-60">{reporting ? "등록 중..." : "제보 등록"}</button></div>
                </div>
              )}
            </section>
          </div>
        )}

        <footer className="mt-10 border-t border-slate-200 pt-6 text-xs text-slate-500">안심콜랩 MVP · 판단 결과는 제보/패턴 기반 참고 정보이며, 실제 기관 여부는 공식 채널로 확인하세요.</footer>
      </div>
    </main>
  );
}

function ScoreCard({ label, value, color }: { label: string; value: number; color: "rose" | "emerald" }) {
  const bar = color === "rose" ? "bg-rose-400" : "bg-emerald-400";
  const text = color === "rose" ? "text-rose-600" : "text-emerald-600";
  return (
    <div className="rounded-2xl border border-slate-200 bg-slate-50 p-4">
      <div className="text-xs text-slate-500">{label}</div>
      <div className={`mt-1 text-2xl font-bold ${text}`}>{value}<span className="text-sm text-slate-500"> / 100</span></div>
      <div className="mt-3 h-1.5 rounded-full bg-white/10"><div className={`h-1.5 rounded-full ${bar}`} style={{ width: `${Math.max(0, Math.min(100, value))}%` }} /></div>
    </div>
  );
}
function SignalList({ title, items, empty, tone }: { title: string; items: string[]; empty: string; tone: "rose" | "emerald" }) {
  const dot = tone === "rose" ? "bg-rose-400" : "bg-emerald-400";
  return (
    <div><h4 className="text-sm font-medium text-slate-700">{title}</h4><ul className="mt-3 space-y-2">{(items.length ? items : [empty]).map((item, i) => (<li key={i} className="flex gap-2 text-sm leading-6 text-slate-600"><span className={`mt-2 h-1.5 w-1.5 flex-none rounded-full ${items.length ? dot : "bg-slate-500"}`} /><span>{item}</span></li>))}</ul></div>
  );
}
function MiniStat({ label, value }: { label: string; value: string }) {
  return (<div className="rounded-xl border border-slate-200 bg-slate-50 px-4 py-3"><div className="text-xs text-slate-500">{label}</div><div className="mt-1 text-lg font-semibold text-slate-900">{value}</div></div>);
}

export default function ResultPage() {
  return (
    <Suspense fallback={<main className="min-h-screen bg-white p-10 text-slate-700">결과를 불러오는 중...</main>}>
      <ResultContent />
    </Suspense>
  );
}
