import React, { useEffect, useState } from 'react';
import { createRoot } from 'react-dom/client';
import Keycloak from 'keycloak-js';
import './style.css';

const auth = new Keycloak({
  url: import.meta.env.VITE_OIDC_URL ?? 'http://localhost:8180',
  realm: 'orders',
  clientId: 'orders-web',
});
const money = new Intl.NumberFormat('fr-MA', { style: 'currency', currency: 'MAD' });
const time = new Intl.DateTimeFormat('fr-MA', { hour: '2-digit', minute: '2-digit', second: '2-digit' });
const statusLabels = {
  DISPONIBLE: 'Disponible', RUPTURE: 'Rupture', PRODUCTION: 'Production', ABANDON: 'Abandon',
  CREEE: 'Créée', ACTIVEE: 'Activée', ABANDONNEE: 'Abandonnée',
  EN_PREPARATION: 'En préparation', EXPEDIEE: 'Expédiée', LIVREE: 'Livrée',
};
const nextStatus = {
  CREEE: ['ACTIVEE', 'ABANDONNEE'], ACTIVEE: ['EN_PREPARATION', 'ABANDONNEE'],
  EN_PREPARATION: ['EXPEDIEE'], EXPEDIEE: ['LIVREE'],
};

async function api(path, method = 'GET', payload) {
  await auth.updateToken(20);
  const response = await fetch('/api' + path, {
    method,
    headers: {
      Authorization: 'Bearer ' + auth.token,
      ...(payload && { 'Content-Type': 'application/json' }),
    },
    body: payload ? JSON.stringify(payload) : undefined,
  });
  if (!response.ok) {
    const errors = { 400: 'Vérifiez les champs saisis.', 401: 'La session a expiré.',
      404: 'Élément introuvable.', 409: 'Ce changement de statut est impossible.',
      422: 'Le client, la catégorie ou le stock doit être vérifié.',
      503: 'Service en cours de démarrage. Réessayez dans quelques secondes.' };
    throw new Error(errors[response.status] ?? 'La requête a échoué (' + response.status + ').');
  }
  return response.status === 204 ? undefined : response.json();
}

function useData(paths, version, poll) {
  const key = paths.join(',');
  const [state, setState] = useState({ key, rows: [], error: '', loading: true });
  useEffect(() => {
    let active = true;
    let fetching = false;
    setState(previous => previous.key === key ? { ...previous, error: '' } : { key, rows: [], error: '', loading: true });
    async function load() {
      if (fetching) return;
      fetching = true;
      try {
        const rows = await Promise.all(key.split(',').map(path => api(path)));
        if (active) setState({ key, rows, error: '', loading: false });
      } catch (error) {
        if (active) setState(previous => ({ ...previous, error: error.message, loading: false }));
      } finally {
        fetching = false;
      }
    }
    load();
    const timer = poll && setInterval(load, poll);
    return () => { active = false; clearInterval(timer); };
  }, [key, version, poll]);
  return state.key === key ? state : { rows: [], error: '', loading: true };
}

function Field({ label, options, ...input }) {
  return <label>{label}{options
    ? <select required {...input}><option value="">Sélectionner</option>
      {options.map(([value, text]) => <option value={value} key={value}>{text}</option>)}</select>
    : <input required {...input} />}</label>;
}

function Form({ title, path, label, children, onSaved, transform = values => values }) {
  const [state, setState] = useState({ busy: false, error: '', saved: false });
  async function submit(event) {
    event.preventDefault();
    const form = event.currentTarget;
    const data = new FormData(form);
    setState({ busy: true, error: '', saved: false });
    try {
      await api(path, 'POST', transform(Object.fromEntries(data), data));
      form.reset();
      setState({ busy: false, error: '', saved: true });
      onSaved();
    } catch (error) {
      setState({ busy: false, error: error.message, saved: false });
    }
  }
  return <section className="card"><h2>{title}</h2><form onSubmit={submit}>
    {children}
    <button className="primary" disabled={state.busy}>{state.busy ? 'Enregistrement…' : label}</button>
    {state.error && <p className="error" role="alert">{state.error}</p>}
    {state.saved && <p className="success" role="status">Enregistré. La liste se met à jour.</p>}
  </form></section>;
}

function Table({ title, headings, rows, empty }) {
  return <section className="card"><h2>{title}</h2>
    {rows.length ? <div className="table-scroll" tabIndex={0} role="region" aria-label={title}>
      <table><thead><tr>{headings.map(heading => <th scope="col" key={heading}>{heading}</th>)}</tr></thead>
        <tbody>{rows.map(([id, ...cells]) => <tr key={id}>{cells.map((cell, i) => <td key={i}>{cell}</td>)}</tr>)}</tbody>
      </table></div> : <p className="muted">{empty}</p>}
  </section>;
}

function Customers({ rows, onSaved }) {
  return <div className="columns">
    <Form title="Nouveau client" path="/customers" label="Créer le client" onSaved={onSaved}>
      <Field label="Nom complet" name="name" maxLength={150} />
      <Field label="Adresse" name="address" maxLength={255} />
      <Field label="E-mail" name="email" type="email" maxLength={254} />
      <Field label="Téléphone" name="phone" type="tel" maxLength={40} />
    </Form>
    <Table title="Clients enregistrés" headings={['Nom', 'E-mail', 'Téléphone']}
      rows={rows.map(c => [c.id, c.name, c.email, c.phone])} empty="Aucun client enregistré." />
  </div>;
}

function Catalog({ categories, products, onSaved }) {
  return <div className="stack">
    <div className="columns forms">
      <Form title="Nouvelle catégorie" path="/categories" label="Créer la catégorie" onSaved={onSaved}>
        <Field label="Nom" name="name" maxLength={150} />
        <Field label="Description" name="description" maxLength={255} />
      </Form>
      <Form title="Nouveau produit" path="/products" label="Créer le produit" onSaved={onSaved}
        transform={values => ({ ...values, price: Number(values.price), stock: Number(values.stock) })}>
        <Field label="Nom" name="name" maxLength={150} />
        <Field label="Catégorie" name="categoryId" options={categories.map(c => [c.id, c.name])} />
        <div className="field-row">
          <Field label="Prix (MAD)" name="price" type="number" min="0.01" step="0.01" />
          <Field label="Stock" name="stock" type="number" min="0" />
        </div>
        <Field label="État" name="status" options={Object.keys(statusLabels).slice(0, 4).map(s => [s, statusLabels[s]])} />
      </Form>
    </div>
    <Table title="Produits du catalogue" headings={['Produit', 'Catégorie', 'Prix', 'Stock', 'État']}
      rows={products.map(p => [p.id, p.name, categories.find(c => c.id === p.categoryId)?.name ?? '—',
        money.format(p.price), p.stock, statusLabels[p.status]])} empty="Aucun produit enregistré." />
  </div>;
}

function StatusAction({ order, onSaved }) {
  const [pending, setPending] = useState(false);
  const [error, setError] = useState('');
  const transitions = nextStatus[order.status];
  if (!transitions) return statusLabels[order.status];
  async function submit(event) {
    event.preventDefault();
    const value = new FormData(event.currentTarget).get('next');
    setPending(true);
    setError('');
    try {
      await api('/orders/' + order.id + '/status', 'PUT', { status: value });
      onSaved();
    } catch (failure) {
      setError(failure.message);
    } finally {
      setPending(false);
    }
  }
  return <form className="status-form" onSubmit={submit}>
    <strong>{statusLabels[order.status]}</strong>
    <select aria-label={'Nouveau statut ' + order.id.slice(0, 8)} name="next" required defaultValue="">
      <option value="">Étape suivante</option>
      {transitions.map(s => <option key={s} value={s}>{statusLabels[s]}</option>)}
    </select>
    <button disabled={pending}>Appliquer</button>
    {error && <span className="error" role="alert">{error}</span>}
  </form>;
}

function Orders({ orders, customers, products, onSaved }) {
  const [lines, setLines] = useState([0]);
  const available = products.filter(p => p.status === 'DISPONIBLE' && p.stock > 0);
  return <div className="columns">
    <Form title="Nouvelle commande" path="/orders" label="Créer la commande" onSaved={() => { setLines([0]); onSaved(); }}
      transform={(values, data) => ({
        customerId: values.customerId, deliveryDate: values.deliveryDate, deliveryAddress: values.deliveryAddress,
        lines: lines.map(id => ({ productId: data.get('product-' + id), quantity: Number(data.get('quantity-' + id)),
          discountPercent: Number(data.get('discount-' + id)) })),
      })}>
      <Field label="Client" name="customerId" options={customers.map(c => [c.id, c.name])} />
      <Field label="Date de livraison" name="deliveryDate" type="date" />
      <Field label="Adresse de livraison" name="deliveryAddress" maxLength={255} />
      {lines.map((id, i) => <fieldset key={id}><legend>Article {i + 1}</legend>
        <Field label="Produit" name={'product-' + id} options={available.map(p => [p.id, p.name + ' · ' + money.format(p.price)])} />
        <div className="field-row">
          <Field label="Quantité" name={'quantity-' + id} type="number" min="1" defaultValue="1" />
          <Field label="Remise (%)" name={'discount-' + id} type="number" min="0" max="100" step="0.01" defaultValue="0" />
        </div>
        {lines.length > 1 && <button type="button" onClick={() => setLines(lines.filter(line => line !== id))}>Retirer cet article</button>}
      </fieldset>)}
      <button type="button" onClick={() => setLines([...lines, Math.max(...lines) + 1])}>Ajouter un article</button>
    </Form>
    <Table title="Commandes enregistrées" headings={['Référence', 'Client', 'Total', 'Statut']}
      rows={orders.map(o => [o.id, o.id.slice(0, 8), customers.find(c => c.id === o.customerId)?.name ?? '—',
        money.format(o.total), <StatusAction order={o} onSaved={onSaved} />])} empty="Aucune commande enregistrée." />
  </div>;
}

const pages = {
  orders: { name: 'Commandes', title: 'Gestion des commandes', paths: ['/orders', '/customers', '/products'] },
  customers: { name: 'Clients', title: 'Gestion des clients', paths: ['/customers'] },
  catalog: { name: 'Catalogue', title: 'Catalogue des produits', paths: ['/categories', '/products'] },
  analytics: { name: 'Statistiques', title: 'Activité des commandes', paths: ['/analytics/orders'] },
};

function Workspace() {
  const [page, setPage] = useState('orders');
  const [version, setVersion] = useState(0);
  const { rows: [first = [], second = [], third = []], error, loading } = useData(pages[page].paths, version, 4000);
  return <div className="layout">
    <a className="skip" href="#main">Aller au contenu</a>
    <aside className="sidebar">
      <div className="brand"><span aria-hidden="true">C</span> Commandes</div>
      <nav aria-label="Espace de travail">{Object.entries(pages).map(([key, item]) =>
        <button key={key} aria-current={page === key ? 'page' : undefined} onClick={() => setPage(key)}>{item.name}</button>)}</nav>
      <button className="logout" onClick={() => auth.logout({ redirectUri: window.location.origin })}>Se déconnecter</button>
    </aside>
    <main id="main" tabIndex={-1}>
      <header><h1>{pages[page].title}</h1></header>
      {error && <p className="error" role="status">{error}</p>}
      {loading && <p className="muted" role="status">Chargement des données…</p>}
      <Page key={page} page={page} rows={[first, second, third]} refresh={() => setVersion(v => v + 1)} />
    </main>
  </div>;
}

function Page({ page, rows: [first, second, third], refresh }) {
  if (page === 'customers') return <Customers rows={first} onSaved={refresh} />;
  if (page === 'catalog') return <Catalog categories={first} products={second} onSaved={refresh} />;
  if (page === 'orders') return <Orders orders={first} customers={second} products={third} onSaved={refresh} />;
  return <Table title="Fenêtres de 5 secondes" headings={['Début', 'Fin', 'Commandes', 'Total']}
    rows={first.map(w => [w.start, time.format(new Date(w.start)), time.format(new Date(w.end)), w.count, money.format(w.total)])}
    empty="Les statistiques apparaîtront après la première commande." />;
}

function SignIn({ title, ready = false, failed = false }) {
  return <main className="signin"><section className="card">
    <div className="brand"><span aria-hidden="true">C</span> Commandes</div>
    <h1>{title}</h1>
    {ready && <button className="primary" onClick={() => auth.login()}>Se connecter</button>}
    {failed && <button onClick={() => location.reload()}>Réessayer</button>}
  </section></main>;
}

const root = createRoot(document.getElementById('root'));
root.render(<SignIn title="Connexion à l’espace de gestion…" />);
auth.init({ onLoad: 'check-sso', checkLoginIframe: false, pkceMethod: 'S256' })
  .then(signedIn => root.render(signedIn ? <Workspace /> : <SignIn title="Espace de gestion" ready />))
  .catch(() => root.render(<SignIn title="Connexion indisponible" failed />));

