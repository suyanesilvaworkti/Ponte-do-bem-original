import { useEffect, useState } from "react";
import { AuthPage } from "./components/AuthPage";
import { AppShell } from "./components/AppShell";
import { HomePage } from "./components/HomePage";
import { PeoplePage } from "./components/PeoplePage";
import { ItemDonationPage } from "./components/ItemDonationPage";
import { DoacoesEfetivadasPage } from "./components/DoacoesEfetivadasPage";
import { SolicitacaoPage } from "./components/SolicitacaoPage";
import { AlterarSenhaPage } from "./components/AlterarSenhaPage";
import type { Page } from "./types";
import { clearToken, getToken, userFromToken } from "./services/api";

function App() {
  const [session, setSession] = useState(() => {
    const token = getToken();
    if (!token) return null;
    const user = userFromToken(token);
    if (!user) clearToken();
    return user;
  });
  const [page, setPage] = useState<Page>("Visão geral");
  const [isMobileMenuOpen, setIsMobileMenuOpen] = useState(false);
  useEffect(() => {
    const handleExpiredSession = () => setSession(null);
    window.addEventListener("ponte-do-bem:session-expired", handleExpiredSession);
    return () => window.removeEventListener("ponte-do-bem:session-expired", handleExpiredSession);
  }, []);
  if (!session) return <AuthPage onAuthenticated={() => { const token = getToken(); setSession(token ? userFromToken(token) : null); }} />;
  if (session.deveAlterarSenha) return <AlterarSenhaPage onAuthenticated={() => { const token = getToken(); setSession(token ? userFromToken(token) : null); }} />;

  function navigate(nextPage: Page) { setPage(nextPage); setIsMobileMenuOpen(false); }
  return <AppShell page={page} isMobileMenuOpen={isMobileMenuOpen} user={session}
    onLogout={() => { clearToken(); setSession(null); setPage("Visão geral"); }}
    onNavigate={navigate} onMobileMenuChange={setIsMobileMenuOpen}>
    {page === "Visão geral" && <HomePage onNavigate={navigate} perfil={session.perfil}/>}
    {page === "Beneficiários" && <PeoplePage type="beneficiaries" canManagePeople={session.perfil === "ADMIN"} canCreateTypes={session.perfil === "ADMIN" || session.perfil === "BENEFICIARIO"}/>}
    {page === "Tipos de beneficiário" && <PeoplePage type="types" canManageTypes={session.perfil === "ADMIN"} canCreateTypes={session.perfil === "ADMIN" || session.perfil === "BENEFICIARIO"}/>}
    {page === "Doadores" && <PeoplePage type="donors" canManagePeople={session.perfil === "ADMIN"}/>}
    {page === "Itens" && <ItemDonationPage perfil={session.perfil} onNavigate={navigate}/>}
    {page === "Solicitações" && <SolicitacaoPage perfil={session.perfil}/>}
    {page === "Doações efetivadas" && <DoacoesEfetivadasPage perfil={session.perfil}/>}
  </AppShell>;
}
export default App;
