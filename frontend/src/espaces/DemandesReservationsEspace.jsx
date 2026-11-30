import { useCallback, useEffect, useState } from 'react';

function dateHeure(valeur) {
  if (!valeur) return '—';
  const date = new Date(valeur);
  if (Number.isNaN(date.getTime())) return valeur;
  return date.toLocaleString('fr-FR', { dateStyle: 'medium', timeStyle: 'short' });
}

async function messageErreur(reponse) {
  const data = await reponse.json().catch(() => ({}));
  if (data.message) return data.message;
  if (reponse.status === 401) return 'Votre session a expiré. Reconnectez-vous.';
  if (reponse.status === 403) return 'Seul un administrateur peut gérer les demandes.';
  if (reponse.status === 404) return 'Cet espace ou cette demande est introuvable.';
  if (reponse.status === 409) return 'Cette demande ne peut plus être confirmée pour cette période.';
  return 'Une erreur est survenue. Veuillez réessayer.';
}

export default function DemandesReservationsEspace({ espaceId, onNonConnecte }) {
  const [demandes, setDemandes] = useState([]);
  const [chargement, setChargement] = useState(true);
  const [decisionEnCours, setDecisionEnCours] = useState(null);
  const [erreur, setErreur] = useState('');
  const [message, setMessage] = useState('');

  const charger = useCallback(async () => {
    setChargement(true);
    setErreur('');
    try {
      const reponse = await fetch(
        `/api/admin/espaces/${espaceId}/demandes-reservation`,
        { credentials: 'include' }
      );
      if (reponse.status === 401) {
        onNonConnecte?.();
        return;
      }
      if (!reponse.ok) throw new Error(await messageErreur(reponse));
      setDemandes(await reponse.json());
    } catch (e) {
      setErreur(e.message || 'Impossible de charger les demandes de réservation.');
    } finally {
      setChargement(false);
    }
  }, [espaceId, onNonConnecte]);

  useEffect(() => {
    charger();
  }, [charger]);

  async function decider(demande, statut) {
    setDecisionEnCours(demande.id);
    setErreur('');
    setMessage('');
    try {
      const reponse = await fetch(`/api/admin/reservations/${demande.id}/statut`, {
        method: 'PATCH',
        credentials: 'include',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ statut }),
      });
      if (reponse.status === 401) {
        onNonConnecte?.();
        return;
      }
      if (!reponse.ok) throw new Error(await messageErreur(reponse));
      setDemandes((actuelles) => actuelles.filter((element) => element.id !== demande.id));
      setMessage(statut === 'CONFIRMEE' ? 'La réservation a été confirmée.' : 'La demande a été refusée.');
    } catch (e) {
      setErreur(e.message || 'Impossible de traiter cette demande.');
    } finally {
      setDecisionEnCours(null);
    }
  }

  return (
    <section className="fiche-blocages" aria-labelledby="titre-demandes-reservation">
      <div className="fiche-blocages-entete">
        <div>
          <p className="fiche-eyebrow">Administration</p>
          <h2 id="titre-demandes-reservation">Demandes de réservation</h2>
        </div>
        <span className="fiche-blocages-compteur">{demandes.length}</span>
      </div>

      {message && <p className="fiche-blocages-message" role="status">{message}</p>}
      {erreur && <p className="fiche-blocages-erreur" role="alert">{erreur}</p>}
      <div className="fiche-blocages-liste" aria-live="polite">
        {chargement && <p className="vide">Chargement des demandes…</p>}
        {!chargement && demandes.length === 0 && (
          <p className="fiche-blocages-vide">Aucune demande en attente pour cet espace.</p>
        )}
        {!chargement && demandes.map((demande) => (
          <article className="fiche-blocage" key={demande.id}>
            <div className="fiche-blocage-texte">
              <strong>{demande.demandeurPrenom} {demande.demandeurNom}</strong>
              <p>{dateHeure(demande.debut)} – {dateHeure(demande.fin)}</p>
              <small>{demande.demandeurEmail}</small>
            </div>
            <div className="fiche-blocage-actions">
              <button
                type="button"
                className="bouton-menthe"
                disabled={decisionEnCours === demande.id}
                onClick={() => decider(demande, 'CONFIRMEE')}
              >
                {decisionEnCours === demande.id ? 'Traitement…' : 'Confirmer'}
              </button>
              <button
                type="button"
                className="bouton-secondaire"
                disabled={decisionEnCours === demande.id}
                onClick={() => decider(demande, 'REFUSEE')}
              >
                Refuser
              </button>
            </div>
          </article>
        ))}
      </div>
    </section>
  );
}
