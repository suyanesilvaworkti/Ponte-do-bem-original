import { useEffect, useState, type FormEvent } from "react";
import { beneficiariesApi, deliveriesApi, itemDonationsApi, priorityLabels, solicitationsApi, type Beneficiary, type ItemDoacao, type Solicitacao } from "../services/api";

const statusLabels: Record<Solicitacao["status"], string> = {
  PENDENTE: "Pendente",
  APROVADA: "Aprovada",
  RECUSADA: "Recusada",
  CANCELADA: "Cancelada",
  PARCIALMENTE_ATENDIDA: "Parcialmente atendida",
  ATENDIDA: "Atendida",
};

export function SolicitacaoPage({ perfil }: { perfil: string }) {
  const isAdmin = perfil === "ADMIN";
  const canCreateRequests = isAdmin || perfil === "BENEFICIARIO";
  const [solicitacoes, setSolicitacoes] = useState<Solicitacao[]>([]);
  const [itens, setItens] = useState<ItemDoacao[]>([]);
  const [beneficiarios, setBeneficiarios] = useState<Beneficiary[]>([]);
  const [error, setError] = useState("");
  const [fieldError, setFieldError] = useState("");
  const [busy, setBusy] = useState(true);
  const [saving, setSaving] = useState(false);
  const [decidingId, setDecidingId] = useState<number | null>(null);
  const [rejecting, setRejecting] = useState<Solicitacao | null>(null);
  const [rejectReason, setRejectReason] = useState("");
  const [details, setDetails] = useState<Solicitacao | null>(null);

  async function load() {
    setBusy(true);
    setError("");
    try {
      const [requests, availableItems] = await Promise.all([
        solicitationsApi.list(),
        canCreateRequests ? itemDonationsApi.list() : Promise.resolve([]),
      ]);
      setSolicitacoes(requests);
      setItens(availableItems);
      if (isAdmin) setBeneficiarios(await beneficiariesApi.list());
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : "Não foi possível carregar as solicitações.");
    } finally {
      setBusy(false);
    }
  }

  useEffect(() => { void load(); }, []);

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const form = event.currentTarget;
    setError("");
    setFieldError("");
    const data = new FormData(form);
    const itemId = Number(data.get("itemId"));
    const quantidadeSolicitada = Number(data.get("quantidadeSolicitada"));
    const justificativa = String(data.get("justificativa") ?? "").trim();
    const beneficiarioId = Number(data.get("beneficiarioId"));

    if (!Number.isInteger(itemId) || itemId <= 0) return setFieldError("Selecione um item disponível.");
    if (!Number.isInteger(quantidadeSolicitada) || quantidadeSolicitada <= 0) return setFieldError("A quantidade deve ser maior que zero.");
    if (justificativa.length === 0) return setFieldError("Informe uma justificativa.");
    if (justificativa.length > 4000) return setFieldError("A justificativa deve ter no máximo 4000 caracteres.");
    if (isAdmin && (!Number.isInteger(beneficiarioId) || beneficiarioId <= 0)) return setFieldError("Selecione o beneficiário.");

    setSaving(true);
    try {
      await solicitationsApi.create({ itemId, quantidadeSolicitada, justificativa, ...(isAdmin ? { beneficiarioId } : {}) });
      form.reset();
      await load();
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : "Não foi possível registrar a solicitação.");
    } finally {
      setSaving(false);
    }
  }

  async function approve(item: Solicitacao) {
    if (!window.confirm(`Aprovar a solicitação de ${item.itemNome}?`)) return;
    setError("");
    setDecidingId(item.id);
    try {
      await solicitationsApi.approve(item.id);
      await load();
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : "Não foi possível aprovar a solicitação.");
    } finally {
      setDecidingId(null);
    }
  }

  async function concluir(item: Solicitacao) {
    const observacoes = window.prompt(`Concluir a entrega de ${item.itemNome}? Informe observações (opcional).`);
    if (observacoes === null) return;
    setError("");
    setDecidingId(item.id);
    try {
      await deliveriesApi.complete(item.id, observacoes.trim() || undefined);
      await load();
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : "Não foi possível concluir a entrega.");
    } finally {
      setDecidingId(null);
    }
  }

  async function reject(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!rejecting) return;
    if (rejectReason.trim().length > 4000) {
      setError("O motivo da recusa deve ter no máximo 4000 caracteres.");
      return;
    }
    setError("");
    setDecidingId(rejecting.id);
    try {
      await solicitationsApi.reject(rejecting.id, rejectReason.trim() || undefined);
      setRejecting(null);
      setRejectReason("");
      await load();
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : "Não foi possível recusar a solicitação.");
    } finally {
      setDecidingId(null);
    }
  }

  return <section>
    <header className="mb-6"><h2 className="text-[23px] font-semibold">Solicitações</h2><p className="mt-1 text-sm text-[#858a80]">{isAdmin ? "Analise os pedidos e informe a decisão ao beneficiário." : perfil === "DOADOR" ? "Acompanhe os pedidos feitos para os itens que você doou." : "Solicite itens disponíveis e acompanhe o andamento."}</p></header>
    {error && <p role="alert" className="mb-4 rounded-xl bg-red-50 p-3 text-sm text-red-700">{error}</p>}
    {canCreateRequests && <form onSubmit={submit} className="mb-6 grid gap-3 rounded-2xl border bg-white p-5 sm:grid-cols-2">
      {fieldError && <p role="alert" className="sm:col-span-2 rounded-xl bg-red-50 p-3 text-sm text-red-700">{fieldError}</p>}
      {isAdmin && <select name="beneficiarioId" required defaultValue="" className={inputClass}><option value="" disabled>Beneficiário</option>{beneficiarios.map((person) => <option key={person.id} value={person.id}>{person.nome}</option>)}</select>}
      <select name="itemId" required defaultValue="" className={inputClass}><option value="" disabled>Item disponível</option>{itens.map((item) => <option key={item.id} value={item.id}>{item.nome} · {item.quantidade} disponíveis</option>)}</select>
      <input name="quantidadeSolicitada" type="number" min={1} step={1} required placeholder="Quantidade" className={inputClass}/>
      <textarea name="justificativa" required maxLength={4000} rows={3} placeholder="Justificativa" className={`${inputClass} h-auto py-3 sm:col-span-2`}/>
      <div className="sm:col-span-2"><button disabled={saving} className="rounded-xl bg-[#397248] px-4 py-2.5 text-sm font-semibold text-white disabled:opacity-60">{saving ? "Enviando…" : "Enviar solicitação"}</button></div>
    </form>}
    <div className="overflow-hidden rounded-2xl border bg-white">
      <div className="border-b px-5 py-4 text-sm font-semibold">{solicitacoes.length} solicitações</div>
      {busy ? <p className="p-8 text-sm text-[#858a80]">Carregando…</p> : solicitacoes.length ? solicitacoes.map((item) => <article key={item.id} className="border-b p-4 last:border-0">
        <div className="flex flex-wrap items-center gap-2"><strong className="flex-1 text-sm">{item.itemNome} · {item.quantidadeSolicitada} un.</strong><span className={`rounded-full px-2.5 py-1 text-xs ${item.status === "PENDENTE" ? "bg-amber-50 text-amber-800" : item.status === "RECUSADA" ? "bg-red-50 text-red-700" : "bg-[#edf4eb] text-[#397248]"}`}>{statusLabels[item.status]}</span></div>
        {isAdmin && <p className="mt-1 text-xs text-[#858a80]">Beneficiário: {item.beneficiarioNome} · Prioridade {priorityLabels[item.beneficiarioPrioridade]}</p>}
        <p className="mt-2 whitespace-pre-wrap text-sm text-[#596056]">{item.justificativa}</p>
        {item.status === "RECUSADA" && item.motivoRecusa && <p className="mt-2 rounded-lg bg-red-50 p-3 text-sm text-red-800"><strong>Motivo da recusa:</strong> {item.motivoRecusa}</p>}
        <div className="mt-3 flex gap-2"><button onClick={() => setDetails(item)} className="rounded-lg border px-3 py-2 text-xs">Detalhes</button>{isAdmin && item.status === "PENDENTE" && <><button disabled={decidingId === item.id} onClick={() => void approve(item)} className="rounded-lg bg-[#397248] px-3 py-2 text-xs font-semibold text-white disabled:opacity-50">{decidingId === item.id ? "Salvando…" : "Aprovar"}</button><button disabled={decidingId === item.id} onClick={() => { setRejecting(item); setRejectReason(""); }} className="rounded-lg border border-red-200 px-3 py-2 text-xs font-semibold text-red-700 disabled:opacity-50">Recusar</button></>}{isAdmin && item.status === "APROVADA" && <button disabled={decidingId === item.id} onClick={() => void concluir(item)} className="rounded-lg bg-[#397248] px-3 py-2 text-xs font-semibold text-white disabled:opacity-50">{decidingId === item.id ? "Salvando…" : "Concluir entrega"}</button>}</div>
      </article>) : <p className="p-8 text-center text-sm text-[#858a80]">Ainda não há solicitações.</p>}
    </div>
    {details && <div className="fixed inset-0 z-40 grid place-items-center bg-black/40 p-4"><section role="dialog" aria-modal="true" aria-label={`Detalhes da solicitação de ${details.itemNome}`} className="w-full max-w-lg space-y-4 rounded-2xl bg-white p-6"><div className="flex items-center justify-between gap-3"><h3 className="text-lg font-semibold">Detalhes da solicitação</h3><span className={`rounded-full px-2.5 py-1 text-xs ${details.status === "PENDENTE" ? "bg-amber-50 text-amber-800" : details.status === "RECUSADA" ? "bg-red-50 text-red-700" : "bg-[#edf4eb] text-[#397248]"}`}>{statusLabels[details.status]}</span></div><dl className="space-y-3"><div><dt className="text-xs text-[#858a80]">Beneficiário</dt><dd className="mt-1 text-sm">{details.beneficiarioNome}</dd></div><div><dt className="text-xs text-[#858a80]">Item solicitado</dt><dd className="mt-1 text-sm">{details.itemNome} · {details.quantidadeSolicitada} un.</dd></div><div><dt className="text-xs text-[#858a80]">Justificativa</dt><dd className="mt-1 whitespace-pre-wrap text-sm">{details.justificativa}</dd></div>{details.motivoRecusa && <div className="rounded-lg bg-red-50 p-3"><dt className="text-xs font-semibold text-red-800">Motivo da recusa</dt><dd className="mt-1 whitespace-pre-wrap text-sm text-red-800">{details.motivoRecusa}</dd></div>}</dl><div className="flex justify-end"><button onClick={() => setDetails(null)} className="rounded-xl border px-4 py-2 text-sm">Fechar</button></div></section></div>}
    {isAdmin && rejecting && <div className="fixed inset-0 z-50 grid place-items-center bg-black/40 p-4"><form onSubmit={reject} className="w-full max-w-lg space-y-3 rounded-2xl bg-white p-6"><div><h3 className="text-lg font-semibold">Recusar solicitação</h3><p className="mt-1 text-sm text-[#777d74]">{rejecting.itemNome} · {rejecting.beneficiarioNome}</p></div><label className="block text-sm font-medium" htmlFor="motivo-recusa">Motivo (opcional)</label><textarea id="motivo-recusa" value={rejectReason} onChange={(event) => setRejectReason(event.target.value)} maxLength={4000} rows={4} className={`${inputClass} h-auto py-3`} placeholder="Explique a decisão para o beneficiário"/><p className="text-right text-xs text-[#858a80]">{rejectReason.length}/4000</p><div className="flex justify-end gap-2"><button type="button" onClick={() => setRejecting(null)} className="rounded-xl border px-4 py-2 text-sm">Cancelar</button><button disabled={decidingId === rejecting.id} className="rounded-xl bg-red-700 px-4 py-2 text-sm font-semibold text-white disabled:opacity-50">{decidingId === rejecting.id ? "Salvando…" : "Confirmar recusa"}</button></div></form></div>}
  </section>;
}

const inputClass = "w-full rounded-xl border border-[#e5e8e1] bg-white px-3 py-2.5 text-sm outline-none focus:border-[#91b394]";
