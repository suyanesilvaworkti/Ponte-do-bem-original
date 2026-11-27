import { useEffect, useState, type FormEvent, type ReactNode } from "react";
import { Plus, Trash2 } from "lucide-react";
import { beneficiariesApi, beneficiaryTypesApi, donorsApi, priorityLabels, type Beneficiary, type BeneficiaryType, type Donor } from "../services/api";

type PageType = "beneficiaries" | "donors" | "types";

export function PeoplePage({ type, canManageTypes = false, canCreateTypes = canManageTypes, canManagePeople = false }: { type: PageType; canManageTypes?: boolean; canCreateTypes?: boolean; canManagePeople?: boolean }) {
  return type === "beneficiaries" ? <BeneficiaryPage canCreateTypes={canCreateTypes} canManagePeople={canManagePeople}/> : type === "donors" ? <DonorPage canManagePeople={canManagePeople}/> : <BeneficiaryTypePage canManage={canManageTypes} canCreate={canCreateTypes}/>;
}

function BeneficiaryPage({ canCreateTypes, canManagePeople }: { canCreateTypes: boolean; canManagePeople: boolean }) {
  const [items, setItems] = useState<Beneficiary[]>([]);
  const [types, setTypes] = useState<BeneficiaryType[]>([]);
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(true);
  const [showForm, setShowForm] = useState(false);
  const [editing, setEditing] = useState<Beneficiary | null>(null);
  const [saving, setSaving] = useState(false);
  const [showTypeModal, setShowTypeModal] = useState(false);
  const [typeError, setTypeError] = useState("");
  const [fieldErrors, setFieldErrors] = useState<string[]>([]);
  const [details, setDetails] = useState<Beneficiary | null>(null);
  const [detailsBusy, setDetailsBusy] = useState(false);
  async function load() {
    setBusy(true); setError("");
    try { const [people, categories] = await Promise.all([beneficiariesApi.list(), beneficiaryTypesApi.list()]); setItems(people); setTypes(categories); }
    catch (e) { setError(e instanceof Error ? e.message : "Não foi possível carregar beneficiários."); }
    finally { setBusy(false); }
  }
  useEffect(() => { void load(); }, []);
  async function createType(event: FormEvent<HTMLFormElement>) {
    event.preventDefault(); setTypeError(""); const form = event.currentTarget; const data = new FormData(form);
    const nome = String(data.get("nome")).trim();
    if (!nome) { setTypeError("Informe o nome do tipo."); return; }
    try { await beneficiaryTypesApi.create({ nome, descricao: String(data.get("descricao")).trim() }); const available = await beneficiaryTypesApi.list(); setTypes(available); setShowTypeModal(false); }
    catch (e) { setTypeError(e instanceof Error ? e.message : "Não foi possível cadastrar o tipo."); }
  }
  async function save(event: FormEvent<HTMLFormElement>) {
    event.preventDefault(); setError(""); setFieldErrors([]);
    const data = new FormData(event.currentTarget);
    const payload = { nome: String(data.get("nome")).trim(), telefone: String(data.get("telefone")).trim(), email: String(data.get("email")).trim(), endereco: String(data.get("endereco")).trim(), tipoBeneficiarioId: Number(data.get("tipoBeneficiarioId")), nivelPrioridade: String(data.get("nivelPrioridade") || "MEDIA") as Beneficiary["nivelPrioridade"] };
    const invalid = [!payload.nome && "Informe o nome.", payload.nome.length > 150 && "O nome deve ter no máximo 150 caracteres.", !payload.telefone && "Informe o telefone.", payload.telefone.length > 20 && "O telefone deve ter no máximo 20 caracteres.", !payload.email && "Informe o e-mail.", payload.email && !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(payload.email) && "Informe um e-mail válido.", payload.email.length > 150 && "O e-mail deve ter no máximo 150 caracteres.", !payload.endereco && "Informe o endereço.", payload.endereco.length > 255 && "O endereço deve ter no máximo 255 caracteres.", !Number.isInteger(payload.tipoBeneficiarioId) || payload.tipoBeneficiarioId <= 0 ? "Selecione ou cadastre um tipo de beneficiário válido." : ""].filter((message): message is string => Boolean(message));
    if (invalid.length) { setFieldErrors(invalid); return; }
    setSaving(true);
    try { if (editing) await beneficiariesApi.update(editing.id, payload); else await beneficiariesApi.create(payload); setShowForm(false); setEditing(null); await load(); }
    catch (e) { setError(e instanceof Error ? e.message : "Não foi possível salvar."); }
    finally { setSaving(false); }
  }
  async function deactivate(person: Beneficiary) {
    if (!window.confirm(`Desativar o cadastro de ${person.nome}?`)) return;
    try { await beneficiariesApi.deactivate(person.id); setItems((current) => current.filter((item) => item.id !== person.id)); }
    catch (e) { setError(e instanceof Error ? e.message : "Não foi possível desativar."); }
  }
  async function showDetails(id: number) { setDetailsBusy(true); setError(""); try { setDetails(await beneficiariesApi.get(id)); } catch (e) { setError(e instanceof Error ? e.message : "Não foi possível carregar os detalhes."); } finally { setDetailsBusy(false); } }
  return <section>
    <header className="mb-6 flex flex-wrap items-end justify-between gap-3"><div><h2 className="text-[23px] font-semibold">Pessoas beneficiárias</h2><p className="mt-1 text-sm text-[#858a80]">Cadastros sincronizados com a API.</p></div>{canManagePeople && <button onClick={() => {setEditing(null);setShowForm(!showForm);}} className="inline-flex items-center gap-2 rounded-xl bg-[#397248] px-4 py-2.5 text-sm font-semibold text-white"><Plus size={16}/> Novo beneficiário</button>}</header>
    {error && <p role="alert" className="mb-4 rounded-xl bg-red-50 p-3 text-sm text-red-700">{error}</p>}
    {showForm && <form key={editing?.id ?? "new"} noValidate onSubmit={save} className="mb-5 grid gap-3 rounded-2xl border bg-white p-5 sm:grid-cols-2">
      {fieldErrors.length > 0 && <div role="alert" className="sm:col-span-2 rounded-xl bg-red-50 p-3 text-sm text-red-700">{fieldErrors.map((message) => <p key={message}>{message}</p>)}</div>}
      <input name="nome" required maxLength={150} placeholder="Nome completo" defaultValue={editing?.nome} className={inputClass}/><input name="telefone" required maxLength={20} placeholder="Telefone" defaultValue={editing?.telefone ?? ""} className={inputClass}/><input name="email" required type="email" maxLength={150} placeholder="E-mail" defaultValue={editing?.email} className={inputClass}/><input name="endereco" required maxLength={255} placeholder="Endereço" defaultValue={editing?.endereco ?? ""} className={inputClass}/>
      <select name="nivelPrioridade" defaultValue={editing?.nivelPrioridade ?? "MEDIA"} className={inputClass}>{Object.entries(priorityLabels).map(([value, label]) => <option key={value} value={value}>Prioridade: {label}</option>)}</select><div className="flex gap-2"><select name="tipoBeneficiarioId" required defaultValue={editing?.tipoBeneficiarioId ?? ""} className={`${inputClass} min-w-0 flex-1`}><option value="" disabled>Tipo de beneficiário</option>{types.map((item) => <option key={item.id} value={item.id}>{item.nome}</option>)}</select>{canCreateTypes && <button type="button" title="Cadastrar tipo" aria-label="Cadastrar tipo de beneficiário" onClick={() => setShowTypeModal(true)} className="grid size-11 place-items-center rounded-xl border text-[#397248]"><Plus/></button>}</div>
      <div className="flex gap-2"><button disabled={saving} className="rounded-xl bg-[#397248] px-4 py-2 text-sm font-semibold text-white">{saving ? "Salvando…" : "Salvar"}</button><button type="button" onClick={() => {setShowForm(false);setEditing(null);}} className="rounded-xl border px-4 py-2 text-sm">Cancelar</button></div>
    </form>}
    <div className="overflow-hidden rounded-2xl border bg-white"><div className="border-b px-5 py-4 text-sm font-semibold">{items.length} beneficiários</div>{busy ? <p className="p-8 text-sm text-[#858a80]">Carregando…</p> : items.length ? items.map((person) => <article key={person.id} className="flex flex-wrap items-center gap-3 border-b p-4 last:border-0"><Avatar name={person.nome}/><div className="min-w-0 flex-1"><strong className="text-sm">{person.nome}</strong><p className="text-xs text-[#858a80]">{person.tipoBeneficiarioNome ?? "Cadastro incompleto"} · Prioridade {priorityLabels[person.nivelPrioridade]} · {person.email} · {person.endereco ?? "Endereço não informado"}</p></div><button onClick={() => void showDetails(person.id)} className="rounded-lg border px-3 py-2 text-xs">Detalhes</button>{canManagePeople && <><button onClick={() => {setEditing(person);setShowForm(true);}} className="rounded-lg border px-3 py-2 text-xs">Editar</button><button onClick={() => void deactivate(person)} aria-label={`Desativar ${person.nome}`} className="rounded-lg border p-2 text-red-700"><Trash2 size={15}/></button></>}</article>) : <p className="p-8 text-center text-sm text-[#858a80]">Nenhum beneficiário cadastrado.</p>}</div>
    {detailsBusy && <p role="status" className="mt-3 text-sm text-[#858a80]">Carregando detalhes…</p>}
    {details && <DetailModal title={details.nome} onClose={() => setDetails(null)}><Detail label="E-mail" value={details.email}/><Detail label="Telefone" value={details.telefone}/><Detail label="Endereço" value={details.endereco}/><Detail label="Tipo" value={details.tipoBeneficiarioNome}/><Detail label="Prioridade" value={priorityLabels[details.nivelPrioridade]}/><Detail label="Situação" value={details.ativo ? "Ativo" : "Inativo"}/></DetailModal>}
    {canCreateTypes && showTypeModal && <div className="fixed inset-0 z-50 grid place-items-center bg-black/40 p-4"><form onSubmit={createType} className="w-full max-w-md space-y-3 rounded-2xl bg-white p-6"><h3 className="text-lg font-semibold">Novo tipo de beneficiário</h3>{typeError && <p role="alert" className="text-sm text-red-700">{typeError}</p>}<input name="nome" required maxLength={100} placeholder="Nome do tipo" className={inputClass}/><input name="descricao" maxLength={255} placeholder="Descrição opcional" className={inputClass}/><div className="flex justify-end gap-2"><button type="button" onClick={() => setShowTypeModal(false)} className="rounded-xl border px-4 py-2">Cancelar</button><button className="rounded-xl bg-[#397248] px-4 py-2 text-white">Salvar tipo</button></div></form></div>}
  </section>;
}

function DonorPage({ canManagePeople }: { canManagePeople: boolean }) {
  const [items, setItems] = useState<Donor[]>([]);
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(true);
  const [showForm, setShowForm] = useState(false);
  const [editing, setEditing] = useState<Donor | null>(null);
  const [saving, setSaving] = useState(false);
  const [fieldErrors, setFieldErrors] = useState<string[]>([]);
  const [details, setDetails] = useState<Donor | null>(null);
  const [detailsBusy, setDetailsBusy] = useState(false);
  async function load() {
    setBusy(true); setError("");
    try { setItems(await donorsApi.list()); }
    catch (e) { setError(e instanceof Error ? e.message : "Não foi possível carregar doadores."); }
    finally { setBusy(false); }
  }
  useEffect(() => { void load(); }, []);
  async function save(event: FormEvent<HTMLFormElement>) {
    event.preventDefault(); setError(""); setFieldErrors([]);
    const data = new FormData(event.currentTarget);
    const payload = { nome: String(data.get("nome")).trim(), telefone: String(data.get("telefone")).trim(), email: String(data.get("email")).trim(), endereco: String(data.get("endereco")).trim() };
    const invalid = [!payload.nome && "Informe o nome.", payload.nome.length > 150 && "O nome deve ter no máximo 150 caracteres.", !payload.telefone && "Informe o telefone.", payload.telefone.length > 20 && "O telefone deve ter no máximo 20 caracteres.", !payload.email && "Informe o e-mail.", payload.email && !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(payload.email) && "Informe um e-mail válido.", payload.email.length > 150 && "O e-mail deve ter no máximo 150 caracteres.", !payload.endereco && "Informe o endereço.", payload.endereco.length > 255 && "O endereço deve ter no máximo 255 caracteres."].filter((message): message is string => Boolean(message));
    if (invalid.length) { setFieldErrors(invalid); return; }
    setSaving(true);
    try { if (editing) await donorsApi.update(editing.id, payload); else await donorsApi.create(payload); setShowForm(false); setEditing(null); await load(); }
    catch (e) { setError(e instanceof Error ? e.message : "Não foi possível salvar o doador."); }
    finally { setSaving(false); }
  }
  async function deactivate(person: Donor) {
    if (!window.confirm(`Desativar o cadastro de ${person.nome}?`)) return;
    try { await donorsApi.deactivate(person.id); setItems((current) => current.filter((item) => item.id !== person.id)); }
    catch (e) { setError(e instanceof Error ? e.message : "Não foi possível desativar o doador."); }
  }
  async function showDetails(id: number) { setDetailsBusy(true); setError(""); try { setDetails(await donorsApi.get(id)); } catch (e) { setError(e instanceof Error ? e.message : "Não foi possível carregar os detalhes."); } finally { setDetailsBusy(false); } }
  return <section>
    <header className="mb-6 flex flex-wrap items-end justify-between gap-3"><div><h2 className="text-[23px] font-semibold">Rede de doadores</h2><p className="mt-1 text-sm text-[#858a80]">Cadastros sincronizados com a API.</p></div>{canManagePeople && <button onClick={() => {setEditing(null);setShowForm(!showForm);setFieldErrors([]);}} className="inline-flex items-center gap-2 rounded-xl bg-[#397248] px-4 py-2.5 text-sm font-semibold text-white"><Plus size={16}/> Cadastrar doador</button>}</header>
    {error && <p role="alert" className="mb-4 rounded-xl bg-red-50 p-3 text-sm text-red-700">{error}</p>}
    {showForm && <form key={editing?.id ?? "new"} noValidate onSubmit={save} className="mb-5 grid gap-3 rounded-2xl border bg-white p-5 sm:grid-cols-2">
      {fieldErrors.length > 0 && <div role="alert" className="sm:col-span-2 rounded-xl bg-red-50 p-3 text-sm text-red-700">{fieldErrors.map((message) => <p key={message}>{message}</p>)}</div>}
      <input name="nome" required maxLength={150} placeholder="Nome completo ou organização" defaultValue={editing?.nome} className={inputClass}/><input name="telefone" required maxLength={20} placeholder="Telefone" defaultValue={editing?.telefone ?? ""} className={inputClass}/><input name="email" required type="email" maxLength={150} placeholder="E-mail" defaultValue={editing?.email} className={inputClass}/><input name="endereco" required maxLength={255} placeholder="Endereço" defaultValue={editing?.endereco ?? ""} className={inputClass}/>
      <div className="flex gap-2"><button disabled={saving} className="rounded-xl bg-[#397248] px-4 py-2 text-sm font-semibold text-white">{saving ? "Salvando…" : "Salvar"}</button><button type="button" onClick={() => {setShowForm(false);setEditing(null);}} className="rounded-xl border px-4 py-2 text-sm">Cancelar</button></div>
    </form>}
    <div className="overflow-hidden rounded-2xl border bg-white"><div className="border-b px-5 py-4 text-sm font-semibold">{items.length} doadores</div>{busy ? <p className="p-8 text-sm text-[#858a80]">Carregando…</p> : items.length ? items.map((person) => <article key={person.id} className="flex flex-wrap items-center gap-3 border-b p-4 last:border-0"><Avatar name={person.nome}/><div className="min-w-0 flex-1"><strong className="text-sm">{person.nome}</strong><p className="text-xs text-[#858a80]">{person.email} · {person.telefone} · {person.endereco}</p></div><button onClick={() => void showDetails(person.id)} className="rounded-lg border px-3 py-2 text-xs">Detalhes</button>{canManagePeople && <><button onClick={() => {setEditing(person);setShowForm(true);setFieldErrors([]);}} className="rounded-lg border px-3 py-2 text-xs">Editar</button><button onClick={() => void deactivate(person)} aria-label={`Desativar ${person.nome}`} className="rounded-lg border p-2 text-red-700"><Trash2 size={15}/></button></>}</article>) : <p className="p-8 text-center text-sm text-[#858a80]">Nenhum doador cadastrado.</p>}</div>
    {detailsBusy && <p role="status" className="mt-3 text-sm text-[#858a80]">Carregando detalhes…</p>}
    {details && <DetailModal title={details.nome} onClose={() => setDetails(null)}><Detail label="E-mail" value={details.email}/><Detail label="Telefone" value={details.telefone}/><Detail label="Endereço" value={details.endereco}/><Detail label="Situação" value={details.ativo ? "Ativo" : "Inativo"}/></DetailModal>}
  </section>;
}

function BeneficiaryTypePage({ canManage, canCreate }: { canManage: boolean; canCreate: boolean }) {
  const [items, setItems] = useState<BeneficiaryType[]>([]);
  const [error, setError] = useState("");
  const [notice, setNotice] = useState("");
  const [editing, setEditing] = useState<BeneficiaryType | null>(null);
  const [busy, setBusy] = useState(false);
  const [details, setDetails] = useState<BeneficiaryType | null>(null);
  async function load() { setBusy(true); try { setItems(await beneficiaryTypesApi.list()); } catch (e) { setError(e instanceof Error ? e.message : "Falha ao carregar tipos."); } finally { setBusy(false); } }
  useEffect(() => { void load(); }, []);
  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault(); const form = event.currentTarget; const fd = new FormData(form); setError(""); setNotice("");
    const payload = { nome: String(fd.get("nome")).trim(), descricao: String(fd.get("descricao")).trim() };
    if (!payload.nome) { setError("Informe o nome do tipo."); return; }
    if (payload.nome.length > 100) { setError("O nome deve ter no máximo 100 caracteres."); return; }
    if (payload.descricao.length > 255) { setError("A descrição deve ter no máximo 255 caracteres."); return; }
    setBusy(true);
    try { if (editing) await beneficiaryTypesApi.update(editing.id, payload); else await beneficiaryTypesApi.create(payload); form.reset(); setEditing(null); setNotice(editing ? "Tipo atualizado." : "Tipo cadastrado."); await load(); }
    catch (e) { setError(e instanceof Error ? e.message : "Falha ao salvar tipo."); }
    finally { setBusy(false); }
  }
  async function deactivate(item: BeneficiaryType) { if (!window.confirm(`Desativar o tipo ${item.nome}?`)) return; setError(""); try { await beneficiaryTypesApi.deactivate(item.id); setItems((current) => current.filter((row) => row.id !== item.id)); } catch (e) { setError(e instanceof Error ? e.message : "Não foi possível desativar o tipo."); } }
  async function showDetails(id: number) { setError(""); try { setDetails(await beneficiaryTypesApi.get(id)); } catch (e) { setError(e instanceof Error ? e.message : "Não foi possível carregar os detalhes."); } }
  return <section><h2 className="text-[23px] font-semibold">Tipos de beneficiário</h2><p className="mb-5 mt-1 text-sm text-[#858a80]">Consulte e gerencie os tipos disponíveis para os beneficiários.</p>{error && <p role="alert" className="mb-3 rounded-xl bg-red-50 p-3 text-sm text-red-700">{error}</p>}{notice && <p role="status" className="mb-3 text-sm text-green-700">{notice}</p>}{canCreate && <form key={editing?.id ?? "new"} onSubmit={submit} className="mb-5 grid gap-3 rounded-2xl border bg-white p-5 sm:grid-cols-[1fr_2fr_auto]"><input name="nome" required maxLength={100} placeholder="Nome do tipo" defaultValue={editing?.nome} className={inputClass}/><input name="descricao" maxLength={255} placeholder="Descrição (opcional)" defaultValue={editing?.descricao} className={inputClass}/><div className="flex gap-2"><button disabled={busy} className="rounded-xl bg-[#397248] px-4 py-2 text-sm font-semibold text-white">{busy ? "Salvando…" : editing ? "Atualizar tipo" : "Cadastrar tipo"}</button>{editing && <button type="button" onClick={() => setEditing(null)} className="rounded-xl border px-4 py-2 text-sm">Cancelar</button>}</div></form>}<div className="overflow-hidden rounded-2xl border bg-white">{busy && !items.length ? <p className="p-8 text-sm text-[#858a80]">Carregando…</p> : items.length ? items.map((item) => <article key={item.id} className="flex items-center gap-3 border-b p-4 last:border-0"><div className="flex-1"><strong className="text-sm">{item.nome}</strong><p className="text-xs text-[#858a80]">{item.descricao || "Sem descrição"}</p></div><button onClick={() => void showDetails(item.id)} className="rounded-lg border px-3 py-2 text-xs">Detalhes</button>{canManage && <><button onClick={() => setEditing(item)} className="rounded-lg border px-3 py-2 text-xs">Editar</button><button onClick={() => void deactivate(item)} aria-label={`Desativar ${item.nome}`} className="rounded-lg border p-2 text-red-700"><Trash2 size={15}/></button></>}</article>) : <p className="p-8 text-center text-sm text-[#858a80]">Nenhum tipo cadastrado.</p>}</div>{details && <DetailModal title={details.nome} onClose={() => setDetails(null)}><Detail label="Descrição" value={details.descricao}/><Detail label="Situação" value={details.ativo ? "Ativo" : "Inativo"}/></DetailModal>}</section>;
}

function Avatar({ name }: { name: string }) { return <span className="grid size-10 shrink-0 place-items-center rounded-full bg-[#edf3e9] text-xs font-semibold text-[#57805b]">{name.split(" ").slice(0,2).map((p) => p[0]).join("")}</span>; }
function DetailModal({ title, children, onClose }: { title: string; children: ReactNode; onClose: () => void }) { return <div className="fixed inset-0 z-50 grid place-items-center bg-black/40 p-4"><section role="dialog" aria-modal="true" aria-label={`Detalhes de ${title}`} className="w-full max-w-md space-y-4 rounded-2xl bg-white p-6"><h3 className="text-lg font-semibold">{title}</h3><dl className="space-y-3">{children}</dl><div className="flex justify-end"><button onClick={onClose} className="rounded-xl border px-4 py-2 text-sm">Fechar</button></div></section></div>; }
function Detail({ label, value }: { label: string; value: string | null | undefined }) { return <div><dt className="text-xs text-[#858a80]">{label}</dt><dd className="mt-1 text-sm">{value || "Não informado"}</dd></div>; }
const inputClass = "h-11 rounded-xl border border-[#e5e8e1] bg-white px-3 text-sm outline-none focus:border-[#91b394]";
