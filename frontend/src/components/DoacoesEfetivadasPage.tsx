import { useEffect, useState } from "react";
import { HandHeart } from "lucide-react";
import { deliveriesApi, priorityLabels, type DoacaoEfetivada, type RelatorioResumo } from "../services/api";

const itemStatusLabels: Record<string, string> = { DISPONIVEL: "Disponível", RESERVADO: "Reservado", ENTREGUE: "Entregue", CANCELADO: "Cancelado", INATIVO: "Inativo" };
const requestStatusLabels: Record<string, string> = { PENDENTE: "Pendente", APROVADA: "Aprovada", RECUSADA: "Recusada", CANCELADA: "Cancelada", PARCIALMENTE_ATENDIDA: "Parcialmente atendida", ATENDIDA: "Atendida" };
const dateFormat = new Intl.DateTimeFormat("pt-BR", { dateStyle: "short", timeStyle: "short" });

export function DoacoesEfetivadasPage({ perfil }: { perfil: string }) {
  const isAdmin = perfil === "ADMIN";
  const [items, setItems] = useState<DoacaoEfetivada[]>([]);
  const [report, setReport] = useState<RelatorioResumo | null>(null);
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(true);

  async function load() {
    setBusy(true);
    setError("");
    try {
      setItems(await deliveriesApi.list());
      setReport(isAdmin ? await deliveriesApi.report() : null);
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : "Não foi possível carregar as doações efetivadas.");
    } finally {
      setBusy(false);
    }
  }

  useEffect(() => { void load(); }, []);

  return <section>
    <header className="mb-6 flex flex-wrap items-end justify-between gap-3">
      <div>
        <h2 className="text-[23px] font-semibold">Doações efetivadas</h2>
        <p className="mt-1 text-sm text-[#858a80]">{isAdmin ? "Entregas concluídas e relatório resumido da rede." : "Entregas concluídas ligadas à sua conta."}</p>
      </div>
      <button onClick={() => void load()} className="text-xs font-semibold text-[#397248]">Atualizar</button>
    </header>
    {error && <p role="alert" className="mb-4 rounded-xl bg-red-50 p-3 text-sm text-red-700">{error}</p>}
    {report && <div className="mb-6 space-y-4">
      <div className="grid gap-3 sm:grid-cols-2 xl:grid-cols-4">
        <Metric label="Doações efetivadas" value={report.totalDoacoesEfetivadas}/>
        <Metric label="Unidades entregues" value={report.totalUnidadesEntregues}/>
        <Metric label="Solicitações pendentes" value={report.solicitacoesPorStatus.PENDENTE ?? 0}/>
        <Metric label="Itens disponíveis" value={report.itensPorStatus.DISPONIVEL ?? 0}/>
      </div>
      <div className="grid gap-4 lg:grid-cols-3">
        <Breakdown title="Itens por status" data={report.itensPorStatus} labels={itemStatusLabels}/>
        <Breakdown title="Solicitações por status" data={report.solicitacoesPorStatus} labels={requestStatusLabels}/>
        <div className="rounded-2xl border bg-white p-5">
          <h3 className="mb-3 text-sm font-semibold">Pendências por prioridade</h3>
          {report.beneficiariosPrioritarios.length ? report.beneficiariosPrioritarios.map((person) => <p key={person.beneficiarioId} className="flex items-center justify-between gap-2 border-b py-2 text-sm last:border-0"><span className="min-w-0 flex-1 truncate">{person.beneficiarioNome}</span><span className="rounded-full bg-amber-50 px-2 py-1 text-xs text-amber-800">{priorityLabels[person.nivelPrioridade]}</span><span className="text-xs text-[#858a80]">{person.solicitacoesPendentes} pend.</span></p>) : <p className="text-sm text-[#858a80]">Nenhuma solicitação pendente.</p>}
        </div>
      </div>
    </div>}
    <div className="overflow-hidden rounded-2xl border bg-white">
      <div className="border-b px-5 py-4 text-sm font-semibold">{items.length} doações efetivadas</div>
      {busy ? <p className="p-8 text-sm text-[#858a80]">Carregando…</p> : items.length ? items.map((doacao) => <article key={doacao.id} className="flex flex-wrap items-center gap-3 border-b p-4 last:border-0">
        <span className="grid size-10 shrink-0 place-items-center rounded-xl bg-[#edf3e9] text-[#57805b]"><HandHeart size={18}/></span>
        <div className="min-w-0 flex-1">
          <strong className="text-sm">{doacao.itemNome} · {doacao.quantidade} un.</strong>
          <p className="mt-1 text-xs text-[#858a80]">Doador: {doacao.doadorNome} · Beneficiário: {doacao.beneficiarioNome} · {dateFormat.format(new Date(doacao.data))}</p>
          {doacao.observacoes && <p className="mt-1 whitespace-pre-wrap text-xs text-[#596056]">{doacao.observacoes}</p>}
        </div>
      </article>) : <p className="p-8 text-center text-sm text-[#858a80]">Nenhuma doação efetivada até o momento.</p>}
    </div>
  </section>;
}

function Metric({ label, value }: { label: string; value: number }) {
  return <article className="rounded-2xl border border-[#e9ebe5] bg-white p-5"><p className="text-sm text-[#858a80]">{label}</p><p className="mt-2 text-3xl font-bold text-[#263b2a]">{value}</p></article>;
}

function Breakdown({ title, data, labels }: { title: string; data: Record<string, number>; labels: Record<string, string> }) {
  return <div className="rounded-2xl border bg-white p-5">
    <h3 className="mb-3 text-sm font-semibold">{title}</h3>
    {Object.entries(data).map(([key, total]) => <p key={key} className="flex items-center justify-between border-b py-2 text-sm last:border-0"><span>{labels[key] ?? key}</span><strong>{total}</strong></p>)}
  </div>;
}
