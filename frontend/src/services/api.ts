const API_BASE_URL = "/api";
const TOKEN_KEY = "ponte-do-bem.token";

export interface ApiError extends Error { status: number }

export function getToken() { return localStorage.getItem(TOKEN_KEY); }
export function saveToken(token: string) { localStorage.setItem(TOKEN_KEY, token); }
export function clearToken() { localStorage.removeItem(TOKEN_KEY); }

export async function request<T>(path: string, init: RequestInit = {}): Promise<T> {
  const headers = new Headers(init.headers);
  if (init.body && !headers.has("Content-Type")) headers.set("Content-Type", "application/json");
  const token = getToken();
  if (token) headers.set("Authorization", `Bearer ${token}`);
  const response = await fetch(`${API_BASE_URL}${path}`, { ...init, headers });
  if (response.status === 204) return undefined as T;
  const payload = await response.json().catch(() => null);
  if (!response.ok) {
    if (response.status === 401) {
      clearToken();
      window.dispatchEvent(new Event("ponte-do-bem:session-expired"));
    }
    const validation = payload?.erros && typeof payload.erros === "object" ? Object.values(payload.erros).join(" ") : "";
    const statusMessage: Record<number, string> = {
      401: "Sua sessão expirou ou não é válida. Entre novamente.",
      403: "Seu perfil não tem permissão para esta ação.",
      404: "O recurso solicitado não foi encontrado.",
      409: "Já existe um cadastro com esses dados.",
      502: "O servidor está temporariamente indisponível. Tente novamente em instantes.",
      503: "O serviço está temporariamente indisponível. Tente novamente em instantes.",
    };
    const error = new Error(validation || payload?.mensagem || payload?.message || statusMessage[response.status] || `Falha na API (HTTP ${response.status}).`) as ApiError;
    error.status = response.status;
    throw error;
  }
  return payload as T;
}

export interface LoginResponse { accessToken: string; tokenType: string; expiresIn: number }
export interface User { id: number; nome: string; email: string; perfil: "ADMIN" | "DOADOR" | "BENEFICIARIO"; ativo: boolean; deveAlterarSenha: boolean }
export type NivelPrioridade = "BAIXA" | "MEDIA" | "ALTA" | "URGENTE";
export const priorityLabels: Record<NivelPrioridade, string> = { BAIXA: "Baixa", MEDIA: "Média", ALTA: "Alta", URGENTE: "Urgente" };
export interface Beneficiary { id: number; nome: string; telefone: string | null; email: string; endereco: string | null; tipoBeneficiarioId: number | null; tipoBeneficiarioNome: string | null; nivelPrioridade: NivelPrioridade; ativo: boolean }
export interface Donor { id: number; nome: string; telefone: string | null; email: string; endereco: string | null; ativo: boolean }
export interface BeneficiaryType { id: number; nome: string; descricao: string; ativo: boolean }
export type BeneficiaryPayload = Pick<Beneficiary, "nome" | "telefone" | "email" | "endereco" | "tipoBeneficiarioId" | "nivelPrioridade">;
export type DonorPayload = Pick<Donor, "nome" | "telefone" | "email" | "endereco">;

export interface ItemDoacao {
  id: number;
  nome: string;
  categoriaItem: "ALIMENTOS" | "ROUPAS_E_CALCADOS" | "HIGIENE_PESSOAL" | "MATERIAIS_DE_LIMPEZA" | "MOVEIS_E_ELETRODOMESTICOS" | "BRINQUEDOS" | "LIVROS_MATERIAIS_ESCOLARES" | "RACAO_ITENS_PARA_ANIMAIS";
  descricao: string;
  quantidade: number;
  estadoConservacao: "NOVO" | "SEMINOVO" | "USADO_BOM_ESTADO" | "USADO_ESTADO_REGULAR";
  dataCadastro: string;
  statusItemDoacao: "DISPONIVEL" | "RESERVADO" | "ENTREGUE" | "CANCELADO" | "INATIVO";
  ativo: boolean;
  doadorId: number;
  doadorNome: string;
}
export type ItemDoacaoPayload = Pick<ItemDoacao, "nome" | "descricao" | "quantidade" | "categoriaItem" | "estadoConservacao"> & { doadorId?: number };
export interface Solicitacao {
  id: number;
  beneficiarioId: number;
  beneficiarioNome: string;
  beneficiarioPrioridade: NivelPrioridade;
  itemId: number;
  itemNome: string;
  quantidadeSolicitada: number;
  justificativa: string;
  status: "PENDENTE" | "APROVADA" | "RECUSADA" | "CANCELADA" | "PARCIALMENTE_ATENDIDA" | "ATENDIDA";
  motivoRecusa: string | null;
}
export type SolicitacaoPayload = Pick<Solicitacao, "itemId" | "quantidadeSolicitada" | "justificativa"> & { beneficiarioId?: number };
export interface DoacaoEfetivada {
  solicitacaoId: number;
  itemNome: string;
  doadorNome: string;
  beneficiarioNome: string;
  quantidade: number;
  id: number;
  itemId: number;
  doadorId: number;
  beneficiarioId: number;
  data: string;
  observacoes: string;
}

export const authApi = {
  login: (email: string, senha: string) => request<LoginResponse>("/auth/login", { method: "POST", body: JSON.stringify({ email, senha }) }),
  register: (nome: string, email: string, senha: string, perfil: "BENEFICIARIO" | "DOADOR") => request<User>(perfil === "DOADOR" ? "/usuarios/doadores" : "/usuarios", { method: "POST", body: JSON.stringify({ nome, email, senha }) }),
  alterarSenha: (novaSenha: string) => request<LoginResponse>("/auth/alterar-senha", { method: "POST", body: JSON.stringify({ novaSenha }) }),
};
export const beneficiariesApi = {
  list: () => request<Beneficiary[]>("/beneficiarios"),
  get: (id: number) => request<Beneficiary>(`/beneficiarios/${id}`),
  create: (body: BeneficiaryPayload) => request<Beneficiary>("/beneficiarios", { method: "POST", body: JSON.stringify(body) }),
  update: (id: number, body: BeneficiaryPayload) => request<Beneficiary>(`/beneficiarios/${id}`, { method: "PUT", body: JSON.stringify(body) }),
  deactivate: (id: number) => request<void>(`/beneficiarios/${id}`, { method: "DELETE" }),
};
export const donorsApi = {
  list: () => request<Donor[]>("/doador"),
  get: (id: number) => request<Donor>(`/doador/${id}`),
  create: (body: DonorPayload) => request<Donor>("/doador", { method: "POST", body: JSON.stringify(body) }),
  update: (id: number, body: DonorPayload) => request<Donor>(`/doador/${id}`, { method: "PUT", body: JSON.stringify(body) }),
  deactivate: (id: number) => request<void>(`/doador/${id}`, { method: "DELETE" }),
};
export const beneficiaryTypesApi = {
  list: () => request<BeneficiaryType[]>("/tipos-beneficiarios"),
  get: (id: number) => request<BeneficiaryType>(`/tipos-beneficiarios/${id}`),
  create: (body: { nome: string; descricao: string }) => request<BeneficiaryType>("/tipos-beneficiarios", { method: "POST", body: JSON.stringify(body) }),
  update: (id: number, body: { nome: string; descricao: string }) => request<BeneficiaryType>(`/tipos-beneficiarios/${id}`, { method: "PUT", body: JSON.stringify(body) }),
  deactivate: (id: number) => request<void>(`/tipos-beneficiarios/${id}`, { method: "DELETE" }),
};
export interface ItemFilters { categoria?: string; status?: string }
const itemQuery = (filters: ItemFilters = {}) => {
  const params = new URLSearchParams();
  if (filters.categoria) params.set("categoria", filters.categoria);
  if (filters.status) params.set("status", filters.status);
  const query = params.toString();
  return query ? `?${query}` : "";
};
export const itemDonationsApi = {
  list: (filters?: ItemFilters) => request<ItemDoacao[]>(`/itens-doacao${itemQuery(filters)}`),
  manage: (filters?: ItemFilters) => request<ItemDoacao[]>(`/itens-doacao/gerenciamento${itemQuery(filters)}`),
  get: (id: number) => request<ItemDoacao>(`/itens-doacao/${id}`),
  updateStatus: (id: number, status: ItemDoacao["statusItemDoacao"]) => request<ItemDoacao>(`/itens-doacao/${id}/status`, { method: "PATCH", body: JSON.stringify({ status }) }),
  create: (body: ItemDoacaoPayload) => request<ItemDoacao>("/itens-doacao", { method: "POST", body: JSON.stringify(body) }),
  update: (id: number, body: ItemDoacaoPayload) => request<ItemDoacao>(`/itens-doacao/${id}`, { method: "PUT", body: JSON.stringify(body) }),
  deactivate: (id: number) => request<void>(`/itens-doacao/${id}`, { method: "DELETE" }),
};
export const solicitationsApi = {
  list: () => request<Solicitacao[]>("/solicitacoes"),
  create: (body: SolicitacaoPayload) => request<Solicitacao>("/solicitacoes", { method: "POST", body: JSON.stringify(body) }),
  approve: (id: number) => request<Solicitacao>(`/solicitacoes/${id}/aprovar`, { method: "POST" }),
  reject: (id: number, motivoRecusa?: string) => request<Solicitacao>(`/solicitacoes/${id}/recusar`, { method: "POST", body: JSON.stringify({ motivoRecusa }) }),
};

export interface RelatorioResumo {
  totalDoacoesEfetivadas: number;
  totalUnidadesEntregues: number;
  itensPorStatus: Record<string, number>;
  solicitacoesPorStatus: Record<string, number>;
  beneficiariosPrioritarios: { beneficiarioId: number; beneficiarioNome: string; nivelPrioridade: NivelPrioridade; solicitacoesPendentes: number }[];
}
export const deliveriesApi = {
  list: () => request<DoacaoEfetivada[]>("/doacoes-efetivadas"),
  complete: (id: number, observacoes?: string) => request<DoacaoEfetivada>(`/solicitacoes/${id}/concluir-entrega`, { method: "POST", body: JSON.stringify({ observacoes }) }),
  report: () => request<RelatorioResumo>("/relatorios/resumo"),
};

export function userFromToken(token: string): Pick<User, "email" | "perfil" | "deveAlterarSenha"> | null {
  try {
    const payload = token.split(".")[1].replace(/-/g, "+").replace(/_/g, "/");
    const claims = JSON.parse(atob(payload)) as { sub?: string; exp?: number; perfil?: User["perfil"]; deveAlterarSenha?: boolean; authorities?: string[] };
    if (claims.exp && claims.exp * 1000 <= Date.now()) return null;
    const role = claims.perfil ?? claims.authorities?.find((value) => value.startsWith("ROLE_"))?.slice(5) as User["perfil"] | undefined;
    return claims.sub && role ? { email: claims.sub, perfil: role, deveAlterarSenha: claims.deveAlterarSenha ?? false } : null;
  } catch { return null; }
}
