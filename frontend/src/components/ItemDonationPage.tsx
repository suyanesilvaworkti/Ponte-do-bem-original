import { useEffect, useState, type FormEvent } from "react";
import { Plus, Trash2 } from "lucide-react";
import { donorsApi, itemDonationsApi, type Donor, type ItemDoacao, type ItemDoacaoPayload } from "../services/api";
import type { Page } from "../types";

const categories = [
  ["ALIMENTOS", "Alimentos"], ["ROUPAS_E_CALCADOS", "Roupas e calçados"],
  ["HIGIENE_PESSOAL", "Higiene pessoal"], ["MATERIAIS_DE_LIMPEZA", "Materiais de limpeza"],
  ["MOVEIS_E_ELETRODOMESTICOS", "Móveis e eletrodomésticos"], ["BRINQUEDOS", "Brinquedos"],
  ["LIVROS_MATERIAIS_ESCOLARES", "Livros e materiais escolares"], ["RACAO_ITENS_PARA_ANIMAIS", "Ração e itens para animais"],
] as const;
const conditions = [["NOVO", "Novo"], ["SEMINOVO", "Seminovo"], ["USADO_BOM_ESTADO", "Usado - bom estado"], ["USADO_ESTADO_REGULAR", "Usado - estado regular"]] as const;
const categoryLabels = Object.fromEntries(categories) as Record<ItemDoacao["categoriaItem"], string>;
const conditionLabels = Object.fromEntries(conditions) as Record<ItemDoacao["estadoConservacao"], string>;
const statusLabels: Record<ItemDoacao["statusItemDoacao"], string> = { DISPONIVEL: "Disponível", RESERVADO: "Reservado", ENTREGUE: "Entregue", CANCELADO: "Cancelado", INATIVO: "Inativo" };

export function ItemDonationPage({ perfil, onNavigate }: { perfil: string; onNavigate: (page: Page) => void }) {
  const isAdmin = perfil === "ADMIN";
  const isBeneficiary = perfil === "BENEFICIARIO";
  const [items, setItems] = useState<ItemDoacao[]>([]);
  const [donors, setDonors] = useState<Donor[]>([]);
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(true);
  const [showForm, setShowForm] = useState(false);
  const [editing, setEditing] = useState<ItemDoacao | null>(null);
  const [saving, setSaving] = useState(false);
  const [fieldErrors, setFieldErrors] = useState<string[]>([]);
  const [details, setDetails] = useState<ItemDoacao | null>(null);
  const [detailsBusy, setDetailsBusy] = useState(false);
  const [filterCategoria, setFilterCategoria] = useState("");
  const [filterStatus, setFilterStatus] = useState("");

  async function load() {
    setBusy(true);
    setError("");
    try {
      const listedItems = isBeneficiary ? await itemDonationsApi.list({ categoria: filterCategoria }) : await itemDonationsApi.manage({ categoria: filterCategoria, status: filterStatus });
      setItems(listedItems);
      setDonors(isAdmin ? await donorsApi.list() : []);
    } catch (e) {
      setError(e instanceof Error ? e.message : "Não foi possível carregar os itens de doação.");
    } finally {
      setBusy(false);
    }
  }

  useEffect(() => { void load(); }, [filterCategoria, filterStatus]);

  async function save(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setError("");
    setFieldErrors([]);
    const data = new FormData(event.currentTarget);
    const doadorId = Number(data.get("doadorId"));
    const payload: ItemDoacaoPayload = {
      nome: String(data.get("nome")).trim(),
      categoriaItem: String(data.get("categoriaItem")) as ItemDoacao["categoriaItem"],
      descricao: String(data.get("descricao")).trim(),
      quantidade: Number(data.get("quantidade")),
      estadoConservacao: String(data.get("estadoConservacao")) as ItemDoacao["estadoConservacao"],
      ...(isAdmin ? { doadorId } : {}),
    };
    const invalid = [
      !payload.nome && "Informe o nome do item.", payload.nome.length > 150 && "O nome deve ter no máximo 150 caracteres.",
      !payload.categoriaItem && "Selecione uma categoria.", !categories.some(([value]) => value === payload.categoriaItem) && "Selecione uma categoria válida.",
      payload.descricao.length > 2000 && "A descrição deve ter no máximo 2000 caracteres.",
      !Number.isInteger(payload.quantidade) && "Informe uma quantidade válida.", payload.quantidade < 1 && "A quantidade deve ser maior que zero.",
      !payload.estadoConservacao && "Selecione o estado de conservação.", !conditions.some(([value]) => value === payload.estadoConservacao) && "Selecione um estado de conservação válido.",
      isAdmin && (!Number.isInteger(doadorId) || doadorId <= 0) && "Selecione um doador.",
    ].filter((message): message is string => Boolean(message));
    if (invalid.length) { setFieldErrors(invalid); return; }
    setSaving(true);
    try {
      if (editing) await itemDonationsApi.update(editing.id, payload);
      else await itemDonationsApi.create(payload);
      setShowForm(false);
      setEditing(null);
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : "Não foi possível salvar o item de doação.");
    } finally {
      setSaving(false);
    }
  }

  async function deactivate(item: ItemDoacao) {
    if (!window.confirm(`Desativar o item ${item.nome}?`)) return;
    setError("");
    try { await itemDonationsApi.deactivate(item.id); setItems((current) => current.filter((row) => row.id !== item.id)); }
    catch (e) { setError(e instanceof Error ? e.message : "Não foi possível desativar o item."); }
  }

  async function changeStatus(item: ItemDoacao, status: string) {
    setError("");
    try {
      const updated = await itemDonationsApi.updateStatus(item.id, status as ItemDoacao["statusItemDoacao"]);
      setItems((current) => current.map((row) => row.id === updated.id ? updated : row));
    } catch (e) {
      setError(e instanceof Error ? e.message : "Não foi possível atualizar o status.");
    }
  }
  function openNew() { setEditing(null); setFieldErrors([]); setError(""); setShowForm((current) => !current); }
  function openEdit(item: ItemDoacao) { setEditing(item); setFieldErrors([]); setError(""); setShowForm(true); }
  async function showDetails(id: number) { setDetailsBusy(true); setError(""); try { setDetails(await itemDonationsApi.get(id)); } catch (e) { setError(e instanceof Error ? e.message : "Não foi possível carregar os detalhes do item."); } finally { setDetailsBusy(false); } }

  return <section>
    <header className="mb-6 flex flex-wrap items-end justify-between gap-3"><div><h2 className="text-[23px] font-semibold">Itens de doação</h2><p className="mt-1 text-sm text-[#858a80]">{isBeneficiary ? "Consulte os itens disponíveis para solicitar." : isAdmin ? "Gerencie os itens cadastrados pela rede solidária." : "Gerencie os itens associados à sua conta de doador."}</p></div>{!isBeneficiary && <button onClick={openNew} className="inline-flex items-center gap-2 rounded-xl bg-[#397248] px-4 py-2.5 text-sm font-semibold text-white"><Plus size={16} /> Novo item</button>}</header>
    {error && <p role="alert" className="mb-4 rounded-xl bg-red-50 p-3 text-sm text-red-700">{error}</p>}
    {showForm && <form key={editing?.id ?? "new"} noValidate onSubmit={save} className="mb-5 grid gap-3 rounded-2xl border bg-white p-5 sm:grid-cols-2">
      {fieldErrors.length > 0 && <div role="alert" className="sm:col-span-2 rounded-xl bg-red-50 p-3 text-sm text-red-700">{fieldErrors.map((message) => <p key={message}>{message}</p>)}</div>}
      <input name="nome" required maxLength={150} placeholder="Nome do item" defaultValue={editing?.nome} className={inputClass}/>
      <select name="categoriaItem" required defaultValue={editing?.categoriaItem ?? ""} className={inputClass}><option value="" disabled>Categoria</option>{categories.map(([value, label]) => <option key={value} value={value}>{label}</option>)}</select>
      <input name="quantidade" required type="number" min={1} step={1} placeholder="Quantidade" defaultValue={editing?.quantidade} className={inputClass}/>
      <select name="estadoConservacao" required defaultValue={editing?.estadoConservacao ?? ""} className={inputClass}><option value="" disabled>Estado de conservação</option>{conditions.map(([value, label]) => <option key={value} value={value}>{label}</option>)}</select>
      {isAdmin ? <select name="doadorId" required defaultValue={editing?.doadorId ?? ""} className={`${inputClass} sm:col-span-2`}><option value="" disabled>Selecione o doador</option>{donors.map((donor) => <option key={donor.id} value={donor.id}>{donor.nome}</option>)}</select> : <p className="rounded-xl bg-[#f7f8f5] px-3 py-3 text-sm text-[#596056] sm:col-span-2">O item será associado automaticamente à sua conta.</p>}
      <textarea name="descricao" maxLength={2000} rows={4} placeholder="Descrição (opcional)" defaultValue={editing?.descricao ?? ""} className={`${inputClass} h-auto min-h-24 resize-y py-3 sm:col-span-2`}/>
      <div className="flex gap-2 sm:col-span-2"><button disabled={saving} className="rounded-xl bg-[#397248] px-4 py-2 text-sm font-semibold text-white">{saving ? "Salvando…" : editing ? "Atualizar item" : "Salvar item"}</button><button type="button" onClick={() => { setShowForm(false); setEditing(null); setFieldErrors([]); }} className="rounded-xl border px-4 py-2 text-sm">Cancelar</button></div>
    </form>}
    <div className="mb-4 flex flex-wrap gap-2"><select aria-label="Filtrar por categoria" value={filterCategoria} onChange={(event) => setFilterCategoria(event.target.value)} className={inputClass}><option value="">Todas as categorias</option>{categories.map(([value, label]) => <option key={value} value={value}>{label}</option>)}</select>{!isBeneficiary && <select aria-label="Filtrar por status" value={filterStatus} onChange={(event) => setFilterStatus(event.target.value)} className={inputClass}><option value="">Todos os status</option>{Object.entries(statusLabels).filter(([value]) => value !== "INATIVO").map(([value, label]) => <option key={value} value={value}>{label}</option>)}</select>}</div>
    <div className="overflow-hidden rounded-2xl border bg-white"><div className="border-b px-5 py-4 text-sm font-semibold">{items.length} {isBeneficiary ? "itens disponíveis" : "itens ativos"}</div>
      {busy ? <p className="p-8 text-sm text-[#858a80]">Carregando…</p> : items.length ? items.map((item) => <article key={item.id} className="flex flex-wrap items-center gap-3 border-b p-4 last:border-0">
        <div className="grid size-10 shrink-0 place-items-center rounded-xl bg-[#edf3e9] text-xs font-semibold text-[#57805b]">{item.quantidade}x</div>
        <div className="min-w-0 flex-1"><div className="flex flex-wrap items-center gap-2"><strong className="text-sm">{item.nome}</strong><span className="rounded-full bg-[#edf4eb] px-2 py-1 text-[10px] font-semibold text-[#397248]">{statusLabels[item.statusItemDoacao]}</span></div><p className="mt-1 text-xs text-[#858a80]">{categoryLabels[item.categoriaItem]} · {conditionLabels[item.estadoConservacao]} · Doador: {item.doadorNome} · Cadastrado em {new Intl.DateTimeFormat("pt-BR").format(new Date(item.dataCadastro))}</p>{item.descricao && <p className="mt-1 max-w-3xl text-xs text-[#858a80]">{item.descricao}</p>}</div>
        <button onClick={() => void showDetails(item.id)} className="rounded-lg border px-3 py-2 text-xs">Detalhes</button>
        {isBeneficiary ? <button onClick={() => onNavigate("Solicitações")} className="rounded-lg border px-3 py-2 text-xs font-semibold text-[#397248]">Criar solicitação</button> : <><select aria-label={`Alterar status de ${item.nome}`} value={item.statusItemDoacao} onChange={(event) => void changeStatus(item, event.target.value)} className="h-8 rounded-lg border border-[#e5e8e1] bg-white px-2 text-xs"><option value="DISPONIVEL">Disponível</option><option value="RESERVADO">Reservado</option><option value="ENTREGUE">Entregue</option><option value="CANCELADO">Cancelado</option></select><button onClick={() => openEdit(item)} className="rounded-lg border px-3 py-2 text-xs">Editar</button><button onClick={() => void deactivate(item)} aria-label={`Desativar ${item.nome}`} className="rounded-lg border p-2 text-red-700"><Trash2 size={15}/></button></>}
      </article>) : <p className="p-8 text-center text-sm text-[#858a80]">{isBeneficiary ? "Nenhum item disponível no momento." : "Nenhum item ativo cadastrado."}</p>}
    </div>
    {detailsBusy && <p role="status" className="mt-3 text-sm text-[#858a80]">Carregando detalhes…</p>}
    {details && <div className="fixed inset-0 z-50 grid place-items-center bg-black/40 p-4"><section role="dialog" aria-modal="true" aria-label={`Detalhes de ${details.nome}`} className="w-full max-w-lg space-y-4 rounded-2xl bg-white p-6"><h3 className="text-lg font-semibold">{details.nome}</h3><dl className="grid gap-3 sm:grid-cols-2"><div><dt className="text-xs text-[#858a80]">Categoria</dt><dd className="mt-1 text-sm">{categoryLabels[details.categoriaItem]}</dd></div><div><dt className="text-xs text-[#858a80]">Quantidade disponível</dt><dd className="mt-1 text-sm">{details.quantidade}</dd></div><div><dt className="text-xs text-[#858a80]">Conservação</dt><dd className="mt-1 text-sm">{conditionLabels[details.estadoConservacao]}</dd></div><div><dt className="text-xs text-[#858a80]">Status</dt><dd className="mt-1 text-sm">{statusLabels[details.statusItemDoacao]}</dd></div><div><dt className="text-xs text-[#858a80]">Doador</dt><dd className="mt-1 text-sm">{details.doadorNome}</dd></div><div><dt className="text-xs text-[#858a80]">Data de cadastro</dt><dd className="mt-1 text-sm">{new Intl.DateTimeFormat("pt-BR").format(new Date(details.dataCadastro))}</dd></div><div className="sm:col-span-2"><dt className="text-xs text-[#858a80]">Descrição</dt><dd className="mt-1 whitespace-pre-wrap text-sm">{details.descricao || "Sem descrição"}</dd></div></dl><div className="flex justify-end"><button onClick={() => setDetails(null)} className="rounded-xl border px-4 py-2 text-sm">Fechar</button></div></section></div>}
  </section>;
}

const inputClass = "h-11 rounded-xl border border-[#e5e8e1] bg-white px-3 text-sm outline-none focus:border-[#91b394]";
