import { useEffect, useState } from 'react';

function dateLocale(date) {
  return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`;
}

function dateInitiale() {
  const date = new Date();
  date.setDate(date.getDate() + 2);
  if (date.getDay() === 0) date.setDate(date.getDate() + 1);
  return dateLocale(date);
}

function heure(valeur) {
  return new Date(valeur).toLocaleTimeString('fr-FR', { hour: '2-digit', minute: '2-digit' });
}

function dateMinimale() {
  const date = new Date(Date.now() + 8 * 60 * 60_000);
  return dateLocale(date);
}

function dateMaximale() {
  const date = new Date(Date.now() + 30 * 24 * 60 * 60_000);
  return dateLocale(date);
}

export default function CreneauxEspace({ espaceId, onChoisir, onNonConnecte }) {
  const [date, setDate] = useState(dateInitiale);
  const [creneaux, setCreneaux] = useState([]);
  const [chargement, setChargement] = useState(false);
  const [erreur, setErreur] = useState('');

  useEffect(() => {
    if (!date) return undefined;
    if (new Date(`${date}T12:00:00`).getDay() === 0) {
      setCreneaux([]);
      setErreur('Les réservations ne sont pas autorisées le dimanche.');
      return undefined;
    }
    const controleur = new AbortController();
    setChargement(true);
    setErreur('');
    fetch(`/api/espaces/${espaceId}/creneaux?date=${encodeURIComponent(date)}`, {
      credentials: 'include', signal: controleur.signal,
    })
      .then(async response => {
        if (response.status === 401) { onNonConnecte?.(); return null; }
        const texte = await response.text();
        let donnees = null;
        try { donnees = texte ? JSON.parse(texte) : null; } catch { /* réponse non JSON */ }
        if (!response.ok) throw new Error(donnees?.message || `Erreur HTTP ${response.status}`);
        return donnees;
      })
      .then(donnees => { if (Array.isArray(donnees)) setCreneaux(donnees); })
      .catch(cause => { if (cause.name !== 'AbortError') setErreur(cause.message || 'Impossible de charger les disponibilités.'); })
      .finally(() => { if (!controleur.signal.aborted) setChargement(false); });
    return () => controleur.abort();
  }, [espaceId, date]);

  return (
    <section className="creneaux-card" aria-labelledby="titre-creneaux">
      <div className="creneaux-entete">
        <div><p className="eyebrow">DISPONIBILITÉS</p><h2 id="titre-creneaux">Calendrier de la journée</h2></div>
        <label>Choisir une date<input type="date" min={dateMinimale()} max={dateMaximale()} value={date} onChange={event => setDate(event.target.value)} /></label>
      </div>
      {erreur && <p className="error" role="alert">{erreur}</p>}
      {chargement && <p className="muted">Chargement des créneaux…</p>}
      {!chargement && !erreur && creneaux.length > 0 && (
        <div className="creneaux-grille">
          {creneaux.map(creneau => (
            <button type="button" key={creneau.debut} disabled={!creneau.disponible}
              className={`creneau ${creneau.disponible ? 'creneau-libre' : 'creneau-occupe'}`}
              onClick={() => onChoisir?.({ debut: creneau.debut.slice(0, 16), fin: creneau.fin.slice(0, 16) })}>
              <strong>{heure(creneau.debut)} – {heure(creneau.fin)}</strong>
              <span>{creneau.disponible ? 'Disponible · réserver' : 'Indisponible'}</span>
            </button>
          ))}
        </div>
      )}
    </section>
  );
}
