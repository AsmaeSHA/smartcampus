import { useCallback, useEffect, useState } from 'react';

function dateHeure(valeur) {
  if (!valeur) return '—';
  const date = new Date(valeur);
  if (Number.isNaN(date.getTime())) return valeur;
  return date.toLocaleString('fr-FR', { dateStyle: 'short', timeStyle: 'short' });
}

async function messageErreur(reponse) {
  const data = await reponse.json().catch(() => ({}));
  if (data.message) return data.message;
  if (reponse.status === 401) return 'Votre session a expiré. Reconnectez-vous.';
  if (reponse.status === 403) return 'Seul un administrateur peut gérer les blocages.';
  if (reponse.status === 404) return 'Cet espace ou ce blocage est introuvable.';
  if (reponse.status === 409) return 'Cette période chevauche un blocage actif.';
  return 'Une erreur est survenue. Veuillez réessayer.';
}

export default function BlocagesEspace({ espaceId, onNonConnecte }) {
  const [blocages, setBlocages] = useState([]);
  const [chargement, setChargement] = useState(true);
  const [enregistrement, setEnregistrement] = useState(false);
  const [verificationEnCours, setVerificationEnCours] = useState(false);
  const [verificationFaite, setVerificationFaite] = useState(false);
  const [reservationsConcernees, setReservationsConcernees] = useState([]);
  const [blocageEnCours, setBlocageEnCours] = useState(null);
  const [erreur, setErreur] = useState('');
  const [message, setMessage] = useState('');
  const [formulaire, setFormulaire] = useState({ debut: '', fin: '', motif: '' });

  const chargerBlocages = useCallback(async () => {
    setChargement(true);
    setErreur('');
    try {
      const reponse = await fetch(`/api/admin/espaces/${espaceId}/blocages`, {
        credentials: 'include',
      });
      if (reponse.status === 401) {
        onNonConnecte?.();
        return;
      }
      if (!reponse.ok) {
        throw new Error(await messageErreur(reponse));
      }
      setBlocages(await reponse.json());
    } catch (e) {
      setErreur(e.message || 'Impossible de charger les blocages.');
    } finally {
      setChargement(false);
    }
  }, [espaceId, onNonConnecte]);

  useEffect(() => {
    chargerBlocages();
  }, [chargerBlocages]);

  function modifierPeriode(champ, valeur) {
    setFormulaire((actuel) => ({ ...actuel, [champ]: valeur }));
    if (champ === 'debut' || champ === 'fin') {
      setVerificationFaite(false);
      setReservationsConcernees([]);
    }
  }

  async function verifierPeriode(event) {
    event.preventDefault();
    setErreur('');
    setMessage('');
    if (new Date(formulaire.debut) >= new Date(formulaire.fin)) {
      setErreur('La date de début doit précéder la date de fin.');
      return;
    }

    setVerificationEnCours(true);
    try {
      const params = new URLSearchParams({
        debut: formulaire.debut,
        fin: formulaire.fin,
      });
      const reponse = await fetch(
        `/api/admin/espaces/${espaceId}/reservations-confirmees?${params.toString()}`,
        { credentials: 'include' }
      );
      if (reponse.status === 401) {
        onNonConnecte?.();
        return;
      }
      if (!reponse.ok) throw new Error(await messageErreur(reponse));
      setReservationsConcernees(await reponse.json());
      setVerificationFaite(true);
    } catch (e) {
      setErreur(e.message || 'Impossible de vérifier les réservations de la période.');
    } finally {
      setVerificationEnCours(false);
    }
  }

  async function creerBlocage() {
    setErreur('');
    setMessage('');
    if (!verificationFaite) {
      setErreur('Vérifiez d’abord les réservations confirmées de cette période.');
      return;
    }
    setEnregistrement(true);
    try {
      const reponse = await fetch(`/api/admin/espaces/${espaceId}/blocages`, {
        method: 'POST',
        credentials: 'include',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(formulaire),
      });
      if (reponse.status === 401) {
        onNonConnecte?.();
        return;
      }
      if (!reponse.ok) throw new Error(await messageErreur(reponse));
      setFormulaire({ debut: '', fin: '', motif: '' });
      setVerificationFaite(false);
      setReservationsConcernees([]);
      setMessage('Le blocage a été créé.');
      await chargerBlocages();
    } catch (e) {
      setErreur(e.message || 'Impossible de créer le blocage.');
    } finally {
      setEnregistrement(false);
    }
  }

  async function leverBlocage(id) {
    setBlocageEnCours(id);
    setErreur('');
    setMessage('');
    try {
      const reponse = await fetch(`/api/admin/blocages/${id}/lever`, {
        method: 'POST',
        credentials: 'include',
      });
      if (reponse.status === 401) {
        onNonConnecte?.();
        return;
      }
      if (!reponse.ok) throw new Error(await messageErreur(reponse));
      setMessage('Le blocage a été levé.');
      await chargerBlocages();
    } catch (e) {
      setErreur(e.message || 'Impossible de lever le blocage.');
    } finally {
      setBlocageEnCours(null);
    }
  }

  return (
    <section className="fiche-blocages" aria-labelledby="titre-blocages">
      <div className="fiche-blocages-entete">
        <div>
          <p className="fiche-eyebrow">Administration</p>
          <h2 id="titre-blocages">Blocages</h2>
        </div>
        <span className="fiche-blocages-compteur">{blocages.length}</span>
      </div>

      {message && <p className="fiche-blocages-message" role="status">{message}</p>}
      {erreur && <p className="fiche-blocages-erreur" role="alert">{erreur}</p>}

      <form className="fiche-blocages-formulaire" onSubmit={verifierPeriode}>
        <label>
          Début
          <input
            type="datetime-local"
            required
            value={formulaire.debut}
            onChange={(event) => modifierPeriode('debut', event.target.value)}
          />
        </label>
        <label>
          Fin
          <input
            type="datetime-local"
            required
            value={formulaire.fin}
            onChange={(event) => modifierPeriode('fin', event.target.value)}
          />
        </label>
        <label className="fiche-blocages-motif">
          Motif
          <input
            type="text"
            required
            maxLength={500}
            value={formulaire.motif}
            onChange={(event) => modifierPeriode('motif', event.target.value)}
            placeholder="Ex. travaux ou intervention"
          />
        </label>
        <button type="submit" className="bouton-menthe" disabled={enregistrement || verificationEnCours}>
          {verificationEnCours ? 'Vérification…' : 'Vérifier les réservations'}
        </button>
      </form>

      {verificationFaite && (
        <div className="fiche-blocages-previsualisation" aria-live="polite">
          <h3>Réservations confirmées concernées</h3>
          {reservationsConcernees.length === 0 ? (
            <p className="fiche-blocages-vide">Aucune réservation confirmée sur cette période.</p>
          ) : (
            reservationsConcernees.map((reservation) => (
              <article className="fiche-blocage" key={reservation.id}>
                <div className="fiche-blocage-texte">
                  <strong>{reservation.demandeurPrenom} {reservation.demandeurNom}</strong>
                  <p>{dateHeure(reservation.debut)} – {dateHeure(reservation.fin)}</p>
                  <small>{reservation.demandeurEmail}</small>
                </div>
              </article>
            ))
          )}
          <p>Les réservations ci-dessus seront annulées avec le motif « salle bloquée » et leurs demandeurs seront notifiés.</p>
          <button
            type="button"
            className="bouton-menthe"
            disabled={enregistrement || !formulaire.motif.trim()}
            onClick={creerBlocage}
          >
            {enregistrement ? 'Création…' : 'Confirmer le blocage'}
          </button>
        </div>
      )}

      <div className="fiche-blocages-liste" aria-live="polite">
        {chargement && <p className="vide">Chargement des blocages…</p>}
        {!chargement && blocages.length === 0 && (
          <p className="fiche-blocages-vide">Aucun blocage enregistré pour cet espace.</p>
        )}
        {!chargement && blocages.map((blocage) => {
          const actif = !blocage.leveLe;
          return (
            <article className="fiche-blocage" key={blocage.id}>
              <div className="fiche-blocage-texte">
                <div className="fiche-blocage-titre">
                  <strong>{blocage.motif}</strong>
                  <span className={actif ? 'fiche-blocage-etat actif' : 'fiche-blocage-etat'}>
                    {actif ? 'Actif' : 'Levé'}
                  </span>
                </div>
                <p>{dateHeure(blocage.debut)} – {dateHeure(blocage.fin)}</p>
                <small>Créé le {dateHeure(blocage.creeLe)} par {blocage.creeParEmail}</small>
                {blocage.leveLe && <small> · Levé le {dateHeure(blocage.leveLe)}</small>}
              </div>
              {actif && (
                <button
                  type="button"
                  className="bouton-secondaire"
                  disabled={blocageEnCours === blocage.id}
                  onClick={() => leverBlocage(blocage.id)}
                >
                  {blocageEnCours === blocage.id ? 'Levée…' : 'Lever'}
                </button>
              )}
            </article>
          );
        })}
      </div>
    </section>
  );
}
