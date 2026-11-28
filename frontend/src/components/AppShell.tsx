import type { ReactNode } from "react";
import { HeartHandshake, LogOut, Menu, X } from "lucide-react";
import { navigation } from "../data";
import type { Page } from "../types";

interface AppShellProps {
  page: Page;
  isMobileMenuOpen: boolean;
  user: { email: string; perfil: string };
  onLogout: () => void;
  onNavigate: (page: Page) => void;
  onMobileMenuChange: (isOpen: boolean) => void;
  children: ReactNode;
}
const today = new Intl.DateTimeFormat("pt-BR", { dateStyle: "full" }).format(new Date());

export function AppShell({ page, isMobileMenuOpen, user, onLogout, onNavigate, onMobileMenuChange, children }: AppShellProps) {
  const visibleNavigation = navigation.filter(({ label, available }) => {
    if (!available) return true;
    if (user.perfil === "ADMIN") return true;
    if (label === "Tipos de beneficiário") return user.perfil === "BENEFICIARIO";
    return user.perfil === "DOADOR" ? label === "Visão geral" || label === "Doadores" || label === "Itens" || label === "Solicitações" || label === "Doações efetivadas" : label === "Visão geral" || label === "Beneficiários" || label === "Itens" || label === "Solicitações" || label === "Doações efetivadas";
  });
  return <div className="min-h-screen bg-[#f7f8f5] text-[#20251f]">
    <aside className={`fixed inset-y-0 left-0 z-30 flex w-[260px] flex-col border-r border-[#e9ebe5] bg-white px-5 py-6 transition-transform lg:translate-x-0 ${isMobileMenuOpen ? "translate-x-0" : "-translate-x-full"}`}>
      <button onClick={() => onNavigate("Visão geral")} className="mb-10 flex items-center gap-3 px-1 text-left" aria-label="Ponte do Bem - painel"><span className="grid size-11 place-items-center rounded-2xl bg-[#e8f2e7] text-[#397248]"><HeartHandshake size={24}/></span><span><span className="block text-[17px] font-bold tracking-[-0.04em]">ponte do bem</span><span className="block text-[11px] font-medium tracking-wide text-[#858a80]">REDE SOLIDÁRIA</span></span></button>
      <p className="mb-3 px-3 text-[10px] font-bold uppercase tracking-[0.16em] text-[#a2a69e]">Menu principal</p>
      <nav className="space-y-1">{visibleNavigation.map(({ label, icon: Icon, available }) => <button key={label} onClick={() => { onNavigate(label); onMobileMenuChange(false); }} className={`flex w-full items-center gap-3 rounded-xl px-3 py-3 text-left text-[13px] font-medium transition ${page === label ? "bg-[#edf4eb] text-[#397248]" : "text-[#777d74] hover:bg-[#f7f8f5] hover:text-[#30372f]"}`}><Icon size={18} strokeWidth={1.8}/><span className="flex-1">{label}</span>{!available && <span className="text-[9px] text-[#92968e]">em breve</span>}</button>)}</nav>
      <div className="mt-auto border-t border-[#eff0ec] pt-5"><div className="mb-4 rounded-xl bg-[#f7f8f5] p-3"><p className="text-[10px] uppercase tracking-wide text-[#92968e]">Sessão atual</p><p className="mt-1 truncate text-xs font-semibold">{user.email}</p><p className="mt-1 text-[10px] text-[#397248]">{user.perfil}</p></div><button onClick={onLogout} className="flex w-full items-center gap-3 rounded-xl px-3 py-2.5 text-left text-[12px] font-medium text-[#777d74] hover:bg-[#f7f8f5]"><LogOut size={17}/> Sair</button></div>
    </aside>
    {isMobileMenuOpen && <button aria-label="Fechar menu" className="fixed inset-0 z-20 bg-black/20 lg:hidden" onClick={() => onMobileMenuChange(false)}/>}
    <main className="min-h-screen lg:ml-[260px]"><header className="sticky top-0 z-10 flex min-h-[76px] items-center justify-between border-b border-[#e9ebe5] bg-[#f7f8f5]/95 px-5 backdrop-blur md:px-9"><div className="flex items-center gap-3"><button aria-label={isMobileMenuOpen ? "Fechar menu" : "Abrir menu"} onClick={() => onMobileMenuChange(!isMobileMenuOpen)} className="rounded-lg p-2 text-[#6d7569] hover:bg-white lg:hidden">{isMobileMenuOpen ? <X size={20}/> : <Menu size={20}/>}</button><div><p className="text-[11px] capitalize text-[#92968e]">{today}</p><h1 className="mt-0.5 text-[17px] font-semibold tracking-[-0.03em]">{page}</h1></div></div><span className="rounded-full bg-white px-3 py-1.5 text-[10px] font-medium text-[#777d74]">{user.perfil}</span></header><div className="mx-auto max-w-[1440px] px-5 py-7 md:px-9 md:py-9">{children}</div></main>
  </div>;
}
