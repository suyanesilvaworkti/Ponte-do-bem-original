import { useEffect, useState } from "react";
import { ArrowRight, ClipboardList, HandHeart, HeartHandshake, Package, Tags, Users, type LucideIcon } from "lucide-react";
import type { Page } from "../types";
import { beneficiariesApi, beneficiaryTypesApi, donorsApi, itemDonationsApi, solicitationsApi } from "../services/api";

type Metric = { label: string; value: number };
type Section = { page: Page; title: string; description: string; icon: LucideIcon; ready: boolean };

export function HomePage({ onNavigate, perfil }: { onNavigate: (page: Page) => void; perfil: string }) {
  const [metrics, setMetrics] = useState<Metric[]>([]);
  const [busy, setBusy] = useState(true);
  const [error, setError] = useState("");

  async function load() {
    setBusy(true);
    setError("");
    try {
      if (perfil === "ADMIN") {
        const [beneficiaries, donors, items, requests, types] = await Promise.all([
          beneficiariesApi.list(), donorsApi.list(), itemDonationsApi.manage(), solicitationsApi.list(), beneficiaryTypesApi.list(),
        ]);
        setMetrics([
          { label: "Beneficiários ativos", value: beneficiaries.length },
          { label: "Doadores ativos", value: donors.length },
          { label: "Itens ativos", value: items.length },
          { label: "Solicitações pendentes", value: requests.filter((request) => request.status === "PENDENTE").length },
          { label: "Solicitações aprovadas", value: requests.filter((request) => request.status === "APROVADA").length },
          { label: "Solicitações recusadas", value: requests.filter((request) => request.status === "RECUSADA").length },
          { label: "Tipos disponíveis", value: types.length },
        ]);
      } else if (perfil === "BENEFICIARIO") {
        const [requests, availableItems] = await Promise.all([solicitationsApi.list(), itemDonationsApi.list()]);
        setMetrics([
          { label: "Solicitações enviadas", value: requests.length },
          { label: "Aguardando análise", value: requests.filter((request) => request.status === "PENDENTE").length },
          { label: "Aprovadas", value: requests.filter((request) => request.status === "APROVADA").length },
          { label: "Recusadas", value: requests.filter((request) => request.status === "RECUSADA").length },
          { label: "Itens disponíveis", value: availableItems.length },
        ]);
      } else {
        const items = await itemDonationsApi.manage();
        setMetrics([
          { label: "Itens cadastrados", value: items.length },
          { label: "Itens disponíveis", value: items.filter((item) => item.statusItemDoacao === "DISPONIVEL").length },
          { label: "Itens reservados", value: items.filter((item) => item.statusItemDoacao === "RESERVADO").length },
        ]);
      }
    } catch (cause) {
      setMetrics([]);
      setError(cause instanceof Error ? cause.message : "Não foi possível carregar os dados do painel.");
    } finally {
      setBusy(false);
    }
  }

  useEffect(() => { void load(); }, [perfil]);

  const sections: Section[] = [
    { page: "Beneficiários", title: "Beneficiários", description: "Consulte e mantenha os cadastros de beneficiários.", icon: Users, ready: perfil === "ADMIN" || perfil === "BENEFICIARIO" },
    { page: "Tipos de beneficiário", title: "Tipos de beneficiário", description: "Consulte e gerencie as categorias de atendimento.", icon: Tags, ready: perfil === "ADMIN" || perfil === "BENEFICIARIO" },
    { page: "Doadores", title: "Doadores", description: "Consulte os cadastros da rede de doadores.", icon: HeartHandshake, ready: perfil === "ADMIN" || perfil === "DOADOR" },
    { page: "Itens", title: "Itens de doação", description: perfil === "BENEFICIARIO" ? "Veja os itens disponíveis para solicitar." : "Cadastre e acompanhe os itens de doação.", icon: Package, ready: true },
    { page: "Solicitações", title: "Solicitações", description: perfil === "ADMIN" ? "Revise, aprove ou recuse pedidos dos beneficiários." : "Peça itens e acompanhe as decisões da equipe.", icon: ClipboardList, ready: perfil !== "DOADOR" },
    { page: "Doações efetivadas", title: "Doações efetivadas", description: perfil === "ADMIN" ? "Acompanhe as entregas concluídas e o relatório da rede." : "Consulte as entregas concluídas.", icon: HandHeart, ready: true },
  ];

  return <div className="space-y-8">
    <section className="rounded-[28px] bg-[#e9f2e7] px-6 py-10 md:px-12 md:py-14">
      <p className="text-sm font-semibold text-[#397248]">Ponte do Bem · painel de gestão</p>
      <h2 className="mt-4 max-w-2xl text-3xl font-bold leading-tight tracking-[-0.05em] text-[#263b2a] md:text-5xl">Acompanhe as ações da rede solidária.</h2>
      <p className="mt-4 max-w-2xl text-sm leading-7 text-[#627463]">{perfil === "ADMIN" ? "Veja os cadastros e analise os pedidos de doação." : perfil === "BENEFICIARIO" ? "Consulte itens disponíveis e acompanhe suas solicitações." : "Gerencie seus itens de doação e acompanhe a disponibilidade."}</p>
    </section>
    <section aria-label="Resumo da conta">
      <div className="mb-3 flex items-center justify-between"><h2 className="text-xl font-bold">Resumo</h2><button onClick={() => void load()} className="text-xs font-semibold text-[#397248]">Atualizar</button></div>
      {error && <p role="alert" className="mb-3 rounded-xl bg-red-50 p-3 text-sm text-red-700">{error}</p>}
      <div className="grid gap-3 sm:grid-cols-2 xl:grid-cols-4">{metrics.map((metric) => <article key={metric.label} className="rounded-2xl border border-[#e9ebe5] bg-white p-5"><p className="text-sm text-[#858a80]">{metric.label}</p><p className="mt-2 text-3xl font-bold text-[#263b2a]">{busy ? "—" : metric.value}</p></article>)}{busy && !metrics.length && <p className="rounded-2xl border bg-white p-5 text-sm text-[#858a80]">Carregando dados reais da sua conta…</p>}</div>
    </section>
    <section aria-labelledby="modules-title"><h2 id="modules-title" className="mb-4 text-xl font-bold">Módulos</h2><div className="grid gap-4 md:grid-cols-2 xl:grid-cols-3">{sections.map(({ page, title, description, icon: Icon, ready }) => <article key={page} className="rounded-2xl border border-[#e9ebe5] bg-white p-5"><span className="grid size-10 place-items-center rounded-xl bg-[#edf4eb] text-[#397248]"><Icon size={20}/></span><h3 className="mt-4 text-sm font-bold">{title}</h3><p className="mt-2 min-h-12 text-sm leading-6 text-[#858a80]">{description}</p>{ready ? <button onClick={() => onNavigate(page)} className="mt-4 inline-flex items-center gap-2 text-sm font-semibold text-[#397248]">Abrir módulo <ArrowRight size={15}/></button> : <span className="mt-4 inline-block rounded-full bg-[#f4f1e9] px-3 py-1 text-xs font-medium text-[#8d7955]">Indisponível na API</span>}</article>)}</div></section>
  </div>;
}
