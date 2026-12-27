import { useState } from 'react';

function valeurLocale(date) {
  const decalage = date.getTimezoneOffset() * 60000;
  return new Date(date.getTime() - decalage).toISOString().slice(0, 16);
}

function periodeInitiale() {
  const debut = new Date();
  debut.setDate(debut.getDate() + 1);
  debut.setHours(9, 0, 0, 0);
  const fin = new Date(debut);
  fin.setHours(10, 0, 0, 0);
  return { debut: valeurLocale(debut), fin: valeurLocale(fin) };
}

function dateHeure(valeur) {
  if (!valeur) return '—';
  const date = new Date(valeur);
  if (Number.isNaN(date.getTime())) return valeur;
  return date.toLocaleString('fr-FR', { dateStyle: 'medium', timeStyle: 'short' });
}

async function erreurServeur(reponse) {
  const data = await reponse.json().catch(() => ({}));
  if (data.message) return data.message;
  if (reponse.status === 401) return 'Votre session a expiré. Reconnectez-vous.';
  if (reponse.status === 409) return 'Cette période n’est pas disponible pour une réservation.';
  return 'Une erreur est survenue. Veuillez réessayer.';
}

const LIBELLES = {
  BLOQUE: 'Bloqué',
  RESERVEE: 'Réservée',
  MAINTENANCE: 'En maintenance',
  ARCHIVE: 'Archivée',
};

export default function DisponibilitesEspace({ espaceId, role, onNonConnecte }) {
  const [periode, setPeriode] = useState(periodeInitiale);
  const [disponibilites, setDisponibilites] = useState([]);
  const [chargement, setChargement] = useState(false);
  const [envoi, setEnvoi] = useState(false);
  const [erreur, setErreur] = useState('');
  const [message, setMessage] = useState('');
  const [rechercheFaite, setRechercheFaite] = useState(false);
  // R6 : toute demande contient une justification, aussi depuis la fiche de l'espace.
  const [justification, setJustification] = useState('');

  function modifierPeriode(champ, valeur) {
    setPeriode((actuelle) => ({ ...actuelle, [champ]: valeur }));
    setRechercheFaite(false);
  }

  async function charger(event) {
    event.preventDefault();
    setErreur('');
    setMessage('');
    if (!periode.debut || !periode.fin || new Date(periode.debut) >= new Date(periode.fin)) {
      setErreur('La date de début doit précéder la date de fin.');
      return;
    }

    setChargement(true);
    try {
      const params = new URLSearchParams(periode);
      const reponse = await fetch(
        `/api/espaces/${espaceId}/disponibilites?${params.toString()}`,
        { credentials: 'include' }
      );
      if (reponse.status === 401) {
        onNonConnecte?.();
        return;
      }
      if (!reponse.ok) throw new Error(await erreurServeur(reponse));
      setDisponibilites(await reponse.json());
      setRechercheFaite(true);
    } catch (e) {
      setErreur(e.message || 'Impossible de charger les disponibilités.');
    } finally {
      setChargement(false);
    }
  }

  async function demanderReservation() {
    setErreur('');
    setMessage('');
    if (!justification.trim()) {
      setErreur('Indiquez la justification de votre demande.');
      return;
    }
    setEnvoi(true);
    try {
      const reponse = await fetch('/api/reservations', {
        method: 'POST',
        credentials: 'include',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          espaceId: Number(espaceId),
          debut: periode.debut,
          fin: periode.fin,
          justification: justification.trim(),
        }),
      });
      if (reponse.status === 401) {
        onNonConnecte?.();
        return;
      }
      if (!reponse.ok) throw new Error(await erreurServeur(reponse));
      setMessage('Votre demande de réservation a été envoyée.');
      setJustification('');
    } catch (e) {
      setErreur(e.message || 'Impossible d’envoyer la demande de réservation.');
    } finally {
      setEnvoi(false);
    }
  }

  const peutDemander = role === 'ETUDIANT' || role === 'ENSEIGNANT';

  return (
    <section className="fiche-disponibilites" aria-labelledby="titre-disponibilites">
      <div>
        <p className="fiche-eyebrow">Réservation</p>
        <h2 id="titre-disponibilites">Disponibilités</h2>
      </div>
      {erreur && <p className="fiche-blocages-erreur" role="alert">{erreur}</p>}
      {message && <p className="fiche-blocages-message" role="status">{message}</p>}

      <form className="fiche-disponibilites-formulaire" onSubmit={charger}>
        <label>
          Début
          <input
            type="datetime-local"
            required
            value={periode.debut}
            onChange={(event) => modifierPeriode('debut', event.target.value)}
          />
        </label>
        <label>
          Fin
          <input
            type="datetime-local"
            required
            value={periode.fin}
            onChange={(event) => modifierPeriode('fin', event.target.value)}
          />
        </label>
        <button type="submit" className="bouton-secondaire" disabled={chargement}>
          {chargement ? 'Recherche…' : 'Afficher les disponibilités'}
        </button>
      </form>

      {rechercheFaite && (
        <div className="fiche-disponibilites-liste" aria-live="polite">
          {disponibilites.length === 0 && (
            <p className="fiche-blocages-vide">Aucun créneau bloqué ou déjà réservé sur cette période.</p>
          )}
          {disponibilites.map((item, index) => (
            <article className="fiche-disponibilite" key={`${item.type}-${item.debut}-${index}`}>
              <strong>{LIBELLES[item.type] || item.type}</strong>
              <span>{dateHeure(item.debut)} – {dateHeure(item.fin)}</span>
              {item.motif && <small>Motif : {item.motif}</small>}
            </article>
          ))}
        </div>
      )}

      {peutDemander && (
        <>
          <label className="fiche-blocages-motif">
            Justification
            <textarea
              rows={2}
              maxLength={1000}
              value={justification}
              onChange={(event) => setJustification(event.target.value)}
              placeholder="Ex. séance de révision, réunion de club…"
            />
          </label>
          <button
            type="button"
            className="bouton-menthe"
            disabled={envoi || !periode.debut || !periode.fin || new Date(periode.debut) >= new Date(periode.fin)}
            onClick={demanderReservation}
          >
            {envoi ? 'Envoi…' : 'Demander cette période'}
          </button>
        </>
      )}
    </section>
  );
}
