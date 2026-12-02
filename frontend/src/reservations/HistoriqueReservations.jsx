import { useEffect, useMemo, useState } from 'react';

const LIBELLES_STATUT = {
  EN_ATTENTE: 'En attente', CONFIRMEE: 'Confirmée', REFUSEE: 'Refusée',
  ANNULEE: 'Annulée', TERMINEE: 'Terminée',
};
const STATUTS = Object.entries(LIBELLES_STATUT);

function dateLisible(valeur) {
  if (!valeur) return 'Date indisponible';
  const date = new Date(valeur);
  return Number.isNaN(date.getTime()) ? 'Date indisponible'
    : date.toLocaleString('fr-FR', { dateStyle: 'long', timeStyle: 'short' });
}

function evenementsReservation(reservation) {
  const evenements = [{
    cle: 'creation', date: reservation.creeLe, titre: 'Demande créée', detail: 'Statut initial : en attente.',
  }];

  if (reservation.decideLe) {
    evenements.push({
      cle: 'decision', date: reservation.decideLe,
      titre: reservation.statut === 'REFUSEE' ? 'Demande refusée' : 'Demande confirmée',
      detail: [reservation.decidePar, reservation.motifDecision].filter(Boolean).join(' · '),
    });
  }
  if (reservation.statut === 'ANNULEE') {
    evenements.push({
      cle: 'annulation', date: reservation.annuleeLe || reservation.modifieLe,
      titre: 'Réservation annulée',
      detail: [reservation.annulePar, reservation.raisonAnnulation].filter(Boolean).join(' · '),
    });
  }
  if (reservation.statut === 'TERMINEE') {
    evenements.push({
      cle: 'fin', date: reservation.modifieLe || reservation.fin,
      titre: 'Réservation terminée', detail: 'Le créneau réservé est passé.',
    });
  }
  return evenements;
}

function dansPeriode(valeur, debut, fin) {
  if (!valeur) return false;
  const jour = valeur.slice(0, 10);
  return (!debut || jour >= debut) && (!fin || jour <= fin);
}

export default function HistoriqueReservations({ utilisateur, onNonConnecte, onRetour }) {
  const [historique, setHistorique] = useState([]);
  const [chargement, setChargement] = useState(true);
  const [erreur, setErreur] = useState('');
  const [statutFiltre, setStatutFiltre] = useState('TOUS');
  const [roleFiltre, setRoleFiltre] = useState('TOUS');
  const [recherche, setRecherche] = useState('');
  const [dateDebut, setDateDebut] = useState('');
  const [dateFin, setDateFin] = useState('');

  useEffect(() => {
    let actif = true;
    fetch('/api/reservations/historique', { credentials: 'include' })
      .then(async response => {
        if (response.status === 401) { onNonConnecte?.(); return null; }
        const texte = await response.text();
        let donnees = null;
        try { donnees = texte ? JSON.parse(texte) : null; } catch { /* réponse non JSON */ }
        if (!response.ok) throw new Error(donnees?.message || `Erreur HTTP ${response.status}`);
        if (!Array.isArray(donnees)) throw new Error('Le serveur a renvoyé une réponse inattendue.');
        return donnees;
      })
      .then(donnees => { if (actif && donnees) setHistorique(donnees); })
      .catch(cause => { if (actif) setErreur(cause.message || 'Impossible de charger l’historique.'); })
      .finally(() => { if (actif) setChargement(false); });
    return () => { actif = false; };
  }, []);

  const administrateur = utilisateur?.role === 'ADMINISTRATEUR';
  const historiqueFiltre = useMemo(() => {
    const terme = recherche.trim().toLocaleLowerCase('fr');
    return historique.filter(reservation => {
      if (statutFiltre !== 'TOUS' && reservation.statut !== statutFiltre) return false;
      if (administrateur && roleFiltre !== 'TOUS' && reservation.demandeurRole !== roleFiltre) return false;
      if (!dansPeriode(reservation.creeLe, dateDebut, dateFin)) return false;
      if (!terme) return true;
      const contenu = [reservation.espaceNom, reservation.espaceCode,
        reservation.demandeurPrenom, reservation.demandeurNom, reservation.demandeurEmail]
        .filter(Boolean).join(' ').toLocaleLowerCase('fr');
      return contenu.includes(terme);
    });
  }, [historique, statutFiltre, roleFiltre, administrateur, recherche, dateDebut, dateFin]);

  function reinitialiserFiltres() {
    setStatutFiltre('TOUS'); setRoleFiltre('TOUS'); setRecherche(''); setDateDebut(''); setDateFin('');
  }

  return (
    <section className="reservations-page">
      <div className="reservations-entete">
        <div><p className="eyebrow">RÉSERVATIONS · SUIVI</p><h1>Historique des réservations</h1>
          <p>{administrateur ? 'Toutes les demandes et les actions effectuées.' : 'Le suivi de vos demandes et de leurs changements d’état.'}</p></div>
        <button type="button" className="bouton-secondaire" onClick={onRetour}>Retour</button>
      </div>

      <div className="historique-filtres" aria-label="Filtres de l’historique">
        <label>État
          <select value={statutFiltre} onChange={event => setStatutFiltre(event.target.value)}>
            <option value="TOUS">Tous les états</option>
            {STATUTS.map(([valeur, libelle]) => <option key={valeur} value={valeur}>{libelle}</option>)}
          </select>
        </label>
        {administrateur && <label>Rôle du demandeur
          <select value={roleFiltre} onChange={event => setRoleFiltre(event.target.value)}>
            <option value="TOUS">Tous les rôles</option>
            <option value="ETUDIANT">Étudiant</option>
            <option value="ENSEIGNANT">Enseignant</option>
          </select>
        </label>}
        <label>Du<input type="date" value={dateDebut} onChange={event => setDateDebut(event.target.value)} /></label>
        <label>Au<input type="date" value={dateFin} min={dateDebut || undefined} onChange={event => setDateFin(event.target.value)} /></label>
        <label className="historique-recherche">Salle ou demandeur
          <input type="search" value={recherche} onChange={event => setRecherche(event.target.value)} placeholder="Nom, code, e-mail…" />
        </label>
        <button type="button" className="bouton-secondaire" onClick={reinitialiserFiltres}>Effacer les filtres</button>
      </div>

      {erreur && <p className="error" role="alert">{erreur}</p>}
      {chargement && <p className="muted">Chargement de l’historique…</p>}
      {!chargement && !erreur && historiqueFiltre.length === 0 &&
        <p className="role-card">{historique.length ? 'Aucune réservation ne correspond aux filtres.' : 'Aucune réservation dans l’historique.'}</p>}
      {!chargement && historiqueFiltre.length > 0 && (
        <>
          <p className="historique-compteur">{historiqueFiltre.length} réservation{historiqueFiltre.length > 1 ? 's' : ''}</p>
          <div className="historique-reservations">
            {historiqueFiltre.map(reservation => (
              <article className="role-card reservation-item historique-item" key={reservation.id}>
                <div className="reservation-item-entete">
                  <div><p className="eyebrow">{reservation.espaceCode}</p><h2>{reservation.espaceNom}</h2></div>
                  <span className={`reservation-statut statut-${reservation.statut.toLowerCase()}`}>{LIBELLES_STATUT[reservation.statut] || reservation.statut}</span>
                </div>
                {administrateur && <p><strong>Demandeur :</strong> {reservation.demandeurPrenom} {reservation.demandeurNom} · {reservation.demandeurEmail} ({reservation.demandeurRole})</p>}
                <p><strong>Créneau :</strong> {dateLisible(reservation.debut)} – {dateLisible(reservation.fin)}</p>
                <p><strong>Justification :</strong> {reservation.justification}</p>
                <ol className="historique-chronologie" aria-label="Actions de la réservation">
                  {evenementsReservation(reservation).map(evenement => (
                    <li key={evenement.cle}>
                      <span className="historique-point" aria-hidden="true" />
                      <div><strong>{evenement.titre}</strong><time dateTime={evenement.date}>{dateLisible(evenement.date)}</time>
                        {evenement.detail && <span>{evenement.detail}</span>}</div>
                    </li>
                  ))}
                </ol>
              </article>
            ))}
          </div>
        </>
      )}
    </section>
  );
}
