import { useEffect, useState } from 'react';
import './reservations-admin.css';

// Onglet admin « Réservations » (SC-22) : les demandes de tout le campus, filtrables par statut.
// Valider une demande refuse automatiquement les autres demandes en attente sur le même créneau (R9).

const LIBELLES = {
  EN_ATTENTE: 'En attente',
  CONFIRMEE: 'Confirmée',
  REFUSEE: 'Refusée',
  ANNULEE: 'Annulée',
  TERMINEE: 'Terminée',
};

function dateCourte(valeur) {
  return new Date(valeur).toLocaleDateString('fr-FR', { weekday: 'short', day: 'numeric', month: 'short' });
}

function heure(valeur) {
  return new Date(valeur).toLocaleTimeString('fr-FR', { hour: '2-digit', minute: '2-digit' });
}

function chevauche(a, b) {
  return a.espaceId === b.espaceId && new Date(a.debut) < new Date(b.fin) && new Date(a.fin) > new Date(b.debut);
}

async function messageErreur(reponse) {
  const data = await reponse.json().catch(() => ({}));
  if (data.message) return data.message;
  if (reponse.status === 403) return 'Vous ne pouvez pas traiter cette demande.';
  if (reponse.status === 404) return 'Cette demande est introuvable.';
  if (reponse.status === 409) return 'Cette demande ne peut plus être confirmée pour ce créneau.';
  return 'Une erreur est survenue. Veuillez réessayer.';
}

export default function ReservationsAdmin() {
  const [statut, setStatut] = useState('EN_ATTENTE');
  const [reservations, setReservations] = useState([]);
  const [chargement, setChargement] = useState(true);
  const [erreur, setErreur] = useState('');
  const [message, setMessage] = useState('');
  const [enCours, setEnCours] = useState(null);
  const [actualisation, setActualisation] = useState(0);

  useEffect(() => {
    let actif = true;
    const params = statut ? `?statut=${statut}` : '';
    setChargement(true);
    setErreur('');
    fetch(`/api/admin/reservations${params}`, { credentials: 'include' })
      .then(async (reponse) => {
        if (!reponse.ok) throw new Error(await messageErreur(reponse));
        return reponse.json();
      })
      .then((data) => actif && setReservations(data))
      .catch((e) => actif && setErreur(e.message || 'Le serveur ne répond pas.'))
      .finally(() => actif && setChargement(false));
    return () => {
      actif = false;
    };
  }, [statut, actualisation]);

  async function valider(reservation) {
    const concurrentes = reservations.filter(
      (autre) => autre.id !== reservation.id && autre.statut === 'EN_ATTENTE' && chevauche(autre, reservation)
    ).length;
    setEnCours(reservation.id);
    setErreur('');
    setMessage('');
    try {
      const reponse = await fetch(`/api/admin/reservations/${reservation.id}/statut`, {
        method: 'PATCH',
        credentials: 'include',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ statut: 'CONFIRMEE' }),
      });
      if (!reponse.ok) throw new Error(await messageErreur(reponse));
      setMessage(
        concurrentes > 0
          ? `Réservation confirmée. ${concurrentes} demande${concurrentes > 1 ? 's' : ''} sur le même créneau ${concurrentes > 1 ? 'ont été refusées' : 'a été refusée'} automatiquement.`
          : 'Réservation confirmée. Le demandeur sera prévenu.'
      );
      setActualisation((n) => n + 1);
    } catch (e) {
      setErreur(e.message || 'Impossible de valider cette demande.');
    } finally {
      setEnCours(null);
    }
  }

  return (
    <section className="card reservations-admin liste-reservations" aria-labelledby="titre-reservations-admin">
      <h2 id="titre-reservations-admin">Demandes de réservation</h2>

      <div className="filtres-reservations" role="group" aria-label="Filtrer les réservations">
        <div className="field">
          <label htmlFor="filtre-statut-reservation">Statut</label>
          <select id="filtre-statut-reservation" value={statut} onChange={(e) => setStatut(e.target.value)}>
            {Object.entries(LIBELLES).map(([valeur, libelle]) => (
              <option key={valeur} value={valeur}>{libelle}</option>
            ))}
            <option value="">Tous les statuts</option>
          </select>
        </div>
      </div>

      {message && <p role="status" className="alerte alerte-succes">{message}</p>}
      {erreur && <p role="alert" className="error"><span>{erreur}</span></p>}
      {chargement && <p className="muted">Chargement…</p>}
      {!chargement && !erreur && (
        <p className="compteur">{reservations.length} réservation{reservations.length > 1 ? 's' : ''}</p>
      )}
      {!chargement && !erreur && reservations.length === 0 && (
        <p className="muted">
          {statut === 'EN_ATTENTE' ? 'Aucune demande en attente. Tout est traité.' : 'Aucune réservation pour ce statut.'}
        </p>
      )}

      {!chargement && reservations.length > 0 && (
        <div className="table-scroll">
          <table>
            <thead>
              <tr>
                <th scope="col">Créneau</th>
                <th scope="col">Espace</th>
                <th scope="col">Demandeur</th>
                <th scope="col">Justification</th>
                <th scope="col">Statut</th>
                <th scope="col"><span className="sr-only">Actions</span></th>
              </tr>
            </thead>
            <tbody>
              {reservations.map((r) => (
                <tr key={r.id}>
                  <td>
                    <strong>{dateCourte(r.debut)}</strong>
                    <span className="detail-ligne">{heure(r.debut)} – {heure(r.fin)}</span>
                  </td>
                  <td>
                    {r.espaceNom}
                    <span className="detail-ligne">{r.espaceCode}</span>
                  </td>
                  <td>
                    {r.demandeurPrenom} {r.demandeurNom}
                    <span className="detail-ligne">{r.demandeurEmail}</span>
                  </td>
                  <td className="justification">
                    {r.justification}
                    {r.motifDecision && <span className="detail-ligne">Motif : {r.motifDecision}</span>}
                    {r.decidePar && <span className="detail-ligne">Traitée par {r.decidePar}</span>}
                  </td>
                  <td>
                    <span className={`reservation-statut statut-${r.statut.toLowerCase()}`}>
                      {LIBELLES[r.statut] || r.statut}
                    </span>
                  </td>
                  <td>
                    {r.statut === 'EN_ATTENTE' && (
                      <button
                        type="button"
                        className="bouton-menthe"
                        disabled={enCours !== null}
                        onClick={() => valider(r)}
                      >
                        {enCours === r.id ? 'Validation…' : 'Valider'}
                      </button>
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </section>
  );
}
