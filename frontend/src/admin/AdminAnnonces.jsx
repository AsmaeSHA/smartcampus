import { useCallback, useEffect, useState } from 'react';
import './annonces.css';

function dateHeure(valeur) {
  if (!valeur) return '—';
  const date = new Date(valeur);
  if (Number.isNaN(date.getTime())) return valeur;
  return date.toLocaleString('fr-FR', { dateStyle: 'medium', timeStyle: 'short' });
}

function libellePublic(annonce) {
  if (annonce.publicType === 'TOUS') return 'Tout le campus';
  return annonce.publicValeur === 'ETUDIANT' ? 'Étudiants' : 'Enseignants';
}

export default function AdminAnnonces() {
  const [annonces, setAnnonces] = useState([]);
  const [chargement, setChargement] = useState(true);
  const [publication, setPublication] = useState(false);
  const [modificationId, setModificationId] = useState(null);
  const [retraitId, setRetraitId] = useState(null);
  const [erreur, setErreur] = useState('');
  const [message, setMessage] = useState('');
  const [formulaire, setFormulaire] = useState({
    titre: '',
    contenu: '',
    expireLe: '',
    public: 'TOUS',
  });

  const charger = useCallback(async () => {
    setChargement(true);
    setErreur('');
    try {
      const reponse = await fetch('/api/admin/annonces', { credentials: 'include' });
      if (!reponse.ok) {
        const data = await reponse.json().catch(() => ({}));
        if (reponse.status === 401) {
          throw new Error('Votre session a expiré. Reconnectez-vous.');
        }
        if (reponse.status === 403) {
          throw new Error('Seul un administrateur peut consulter les annonces.');
        }
        throw new Error(data.message || 'Impossible de charger les annonces.');
      }
      setAnnonces(await reponse.json());
    } catch (e) {
      setErreur(e.message || 'Le serveur ne répond pas.');
    } finally {
      setChargement(false);
    }
  }, []);

  useEffect(() => {
    charger();
  }, [charger]);

  async function publier(event) {
    event.preventDefault();
    setErreur('');
    setMessage('');
    setPublication(true);

    const demande = {
      titre: formulaire.titre,
      contenu: formulaire.contenu,
      expireLe: formulaire.expireLe,
      publicType: formulaire.public === 'TOUS' ? 'TOUS' : 'ROLE',
      publicValeur: formulaire.public === 'TOUS' ? null : formulaire.public,
    };

    try {
      const reponse = await fetch(
        modificationId ? `/api/admin/annonces/${modificationId}` : '/api/annonces',
        {
        method: modificationId ? 'PUT' : 'POST',
        credentials: 'include',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(demande),
        }
      );
      const data = await reponse.json().catch(() => ({}));
      if (!reponse.ok) {
        if (reponse.status === 401) throw new Error('Votre session a expiré. Reconnectez-vous.');
        if (reponse.status === 403) throw new Error('Seul un administrateur peut publier une annonce.');
        if (reponse.status === 404) throw new Error('Cette annonce n’existe plus.');
        throw new Error(data.message || 'Impossible de publier cette annonce.');
      }

      if (modificationId) {
        setAnnonces((liste) => liste.map((annonce) => annonce.id === data.id ? data : annonce));
      } else {
        setAnnonces((liste) => [data, ...liste]);
      }
      setFormulaire({ titre: '', contenu: '', expireLe: '', public: 'TOUS' });
      setMessage(modificationId ? 'L’annonce a été modifiée.' : 'L’annonce a été publiée.');
      setModificationId(null);
    } catch (e) {
      setErreur(e.message || 'Le serveur ne répond pas. Vérifiez que le backend est démarré.');
    } finally {
      setPublication(false);
    }
  }

  function modifier(annonce) {
    setModificationId(annonce.id);
    setFormulaire({
      titre: annonce.titre,
      contenu: annonce.contenu,
      expireLe: annonce.expireLe.slice(0, 16),
      public: annonce.publicType === 'TOUS' ? 'TOUS' : annonce.publicValeur,
    });
    setErreur('');
    setMessage('');
    window.scrollTo({ top: 0, behavior: 'smooth' });
  }

  function annulerModification() {
    setModificationId(null);
    setFormulaire({ titre: '', contenu: '', expireLe: '', public: 'TOUS' });
  }

  async function retirer(annonce) {
    if (!window.confirm(`Retirer l’annonce « ${annonce.titre} » ?`)) return;
    setRetraitId(annonce.id);
    setErreur('');
    setMessage('');
    try {
      const reponse = await fetch(`/api/admin/annonces/${annonce.id}/retirer`, {
        method: 'POST',
        credentials: 'include',
      });
      const data = await reponse.json().catch(() => ({}));
      if (!reponse.ok) {
        if (reponse.status === 401) throw new Error('Votre session a expiré. Reconnectez-vous.');
        if (reponse.status === 403) throw new Error('Seul un administrateur peut retirer une annonce.');
        if (reponse.status === 404) throw new Error('Cette annonce n’existe plus.');
        throw new Error(data.message || 'Impossible de retirer cette annonce.');
      }
      setAnnonces((liste) => liste.map((element) => element.id === data.id ? data : element));
      setMessage('L’annonce a été retirée. Elle reste conservée dans la liste d’administration.');
    } catch (e) {
      setErreur(e.message || 'Le serveur ne répond pas. Vérifiez que le backend est démarré.');
    } finally {
      setRetraitId(null);
    }
  }

  return (
    <section className="annonces-admin" aria-labelledby="titre-annonces">
      <header className="annonces-entete">
        <div>
          <p className="surtitre">Communication du campus</p>
          <h2 id="titre-annonces">{modificationId ? 'Modifier une annonce' : 'Publier une annonce'}</h2>
          <p>Les annonces publiées sont conservées dans la liste d’administration.</p>
        </div>
      </header>

      {message && <p className="annonces-message" role="status">{message}</p>}
      {erreur && <p className="annonces-erreur" role="alert">{erreur}</p>}

      <form className="annonces-formulaire" onSubmit={publier}>
        <label>
          Titre
          <input
            type="text"
            required
            maxLength={200}
            value={formulaire.titre}
            onChange={(event) => setFormulaire({ ...formulaire, titre: event.target.value })}
          />
        </label>

        <label>
          Texte de l’annonce
          <textarea
            required
            rows={5}
            value={formulaire.contenu}
            onChange={(event) => setFormulaire({ ...formulaire, contenu: event.target.value })}
          />
        </label>

        <div className="annonces-formulaire-range">
          <label>
            Date de fin d’affichage
            <input
              type="datetime-local"
              required
              value={formulaire.expireLe}
              onChange={(event) => setFormulaire({ ...formulaire, expireLe: event.target.value })}
            />
          </label>

          <label>
            Public
            <select
              value={formulaire.public}
              onChange={(event) => setFormulaire({ ...formulaire, public: event.target.value })}
            >
              <option value="TOUS">Tout le campus</option>
              <option value="ETUDIANT">Étudiants</option>
              <option value="ENSEIGNANT">Enseignants</option>
            </select>
          </label>
        </div>

        <div className="annonces-formulaire-actions">
          <button type="submit" className="bouton-menthe" disabled={publication}>
            {publication
              ? modificationId ? 'Modification…' : 'Publication…'
              : modificationId ? 'Enregistrer les modifications' : 'Publier l’annonce'}
          </button>
          {modificationId && (
            <button type="button" className="bouton-secondaire" onClick={annulerModification}>
              Annuler
            </button>
          )}
        </div>
      </form>

      <div className="annonces-liste">
        <h3>Annonces publiées</h3>
        {chargement && <p className="annonces-vide">Chargement des annonces…</p>}
        {!chargement && annonces.length === 0 && (
          <p className="annonces-vide">Aucune annonce publiée pour le moment.</p>
        )}
        {!chargement && annonces.map((annonce) => {
          const etat = annonce.etat
            || (annonce.retireeLe ? 'RETIREE' : new Date(annonce.expireLe) <= new Date() ? 'EXPIREE' : 'ACTIVE');
          return (
            <article className="annonce-carte" key={annonce.id}>
              <div className="annonce-carte-entete">
                <h4>{annonce.titre}</h4>
                <span className={`annonce-etat ${etat === 'ACTIVE' ? 'active' : 'inactive'}`}>
                  {etat === 'RETIREE' ? 'Retirée' : etat === 'EXPIREE' ? 'Expirée' : 'Active'}
                </span>
              </div>
              <p className="annonce-contenu">{annonce.contenu}</p>
              <div className="annonce-metadonnees">
                <span>Public : {libellePublic(annonce)}</span>
                <span>Publiée le {dateHeure(annonce.publieeLe)}</span>
                <span>Fin d’affichage : {dateHeure(annonce.expireLe)}</span>
                <span>Auteur : {annonce.auteurEmail}</span>
              </div>
              <div className="annonce-actions">
                <button type="button" className="bouton-secondaire" onClick={() => modifier(annonce)}>
                  Modifier
                </button>
                {etat !== 'RETIREE' && (
                  <button
                    type="button"
                    className="annonce-bouton-retirer"
                    disabled={retraitId === annonce.id}
                    onClick={() => retirer(annonce)}
                  >
                    {retraitId === annonce.id ? 'Retrait…' : 'Retirer'}
                  </button>
                )}
              </div>
            </article>
          );
        })}
      </div>
    </section>
  );
}
