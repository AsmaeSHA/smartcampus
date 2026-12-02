import { Fragment, useEffect, useState } from 'react';
import './reservations-admin.css';

// Onglet admin « Réservations » (SC-22) : les demandes de tout le campus, filtrables par statut.
// Valider une demande refuse automatiquement les autres demandes en attente sur le même créneau (R9).
// Refuser une demande demande un motif, que le demandeur verra dans son historique (SC-23).
// Annuler une réservation confirmée demande aussi un motif ; le demandeur est prévenu (SC-118).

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
  const [refus, setRefus] = useState(null); // { type: 'refus' | 'annulation', id, motif }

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

  async function refuser(event) {
    event.preventDefault();
    const annulation = refus.type === 'annulation';
    const motif = refus.motif.trim();
    if (!motif) {
      setErreur(annulation
        ? 'Indiquez le motif de l’annulation : le demandeur le verra.'
        : 'Indiquez le motif du refus : le demandeur le verra.');
      return;
    }
    setEnCours(refus.id);
    setErreur('');
    setMessage('');
    try {
      const reponse = annulation
        ? await fetch(`/api/admin/reservations/${refus.id}/annuler`, {
          method: 'POST',
          credentials: 'include',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({ raison: motif }),
        })
        : await fetch(`/api/admin/reservations/${refus.id}/statut`, {
          method: 'PATCH',
          credentials: 'include',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({ statut: 'REFUSEE', motif }),
        });
      if (!reponse.ok) throw new Error(await messageErreur(reponse));
      setRefus(null);
      setMessage(annulation
        ? 'Réservation annulée. Le demandeur sera prévenu et le créneau est de nouveau libre.'
        : 'Demande refusée. Le demandeur sera prévenu et verra le motif.');
      setActualisation((n) => n + 1);
    } catch (e) {
      setErreur(e.message || (annulation ? 'Impossible d’annuler cette réservation.' : 'Impossible de refuser cette demande.'));
    } finally {
      setEnCours(null);
    }
  }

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
                <Fragment key={r.id}>
                <tr>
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
                      <span className="actions-reservation">
                        <button
                          type="button"
                          className="bouton-menthe"
                          disabled={enCours !== null}
                          onClick={() => valider(r)}
                        >
                          {enCours === r.id && !refus ? 'Validation…' : 'Valider'}
                        </button>
                        <button
                          type="button"
                          className="bouton-secondaire"
                          disabled={enCours !== null}
                          aria-expanded={refus?.id === r.id}
                          onClick={() => setRefus(refus?.id === r.id ? null : { type: 'refus', id: r.id, motif: '' })}
                        >
                          Refuser
                        </button>
                      </span>
                    )}
                    {r.statut === 'CONFIRMEE' && new Date(r.fin) > new Date() && (
                      <button
                        type="button"
                        className="bouton-secondaire"
                        disabled={enCours !== null}
                        aria-expanded={refus?.id === r.id}
                        onClick={() => setRefus(refus?.id === r.id ? null : { type: 'annulation', id: r.id, motif: '' })}
                      >
                        Annuler la réservation
                      </button>
                    )}
                  </td>
                </tr>
                {refus?.id === r.id && (
                  <tr className="ligne-refus">
                    <td colSpan={6}>
                      <form className="formulaire-refus" onSubmit={refuser}>
                        <label htmlFor={`motif-refus-${r.id}`}>
                          {refus.type === 'annulation' ? 'Motif de l’annulation' : 'Motif du refus'} pour{' '}
                          {r.demandeurPrenom} {r.demandeurNom}
                        </label>
                        <textarea
                          id={`motif-refus-${r.id}`}
                          rows={2}
                          maxLength={500}
                          autoFocus
                          placeholder={refus.type === 'annulation'
                            ? 'Ex. salle nécessaire pour un examen, événement de l’école…'
                            : 'Ex. salle réservée pour un examen, justification insuffisante…'}
                          value={refus.motif}
                          onChange={(e) => setRefus({ ...refus, motif: e.target.value })}
                        />
                        <span className="actions-reservation">
                          <button type="submit" className="bouton-menthe" disabled={enCours !== null}>
                            {enCours === r.id
                              ? 'Enregistrement…'
                              : refus.type === 'annulation' ? 'Confirmer l’annulation' : 'Confirmer le refus'}
                          </button>
                          <button type="button" className="bouton-secondaire" onClick={() => setRefus(null)}>
                            Fermer
                          </button>
                        </span>
                      </form>
                    </td>
                  </tr>
                )}
                </Fragment>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </section>
  );
}
