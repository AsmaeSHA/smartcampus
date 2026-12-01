import { useCallback, useEffect, useState } from 'react';
import './equipements.css';

// SC-201 : équipements d'un espace (ex. « PC » × 30). Tout le monde les voit ;
// l'administrateur les ajoute, change la quantité ou les retire, sauf si l'espace est archivé.

async function messageErreur(reponse) {
  const data = await reponse.json().catch(() => ({}));
  if (data.message) return data.message;
  if (reponse.status === 403) return 'Seul un administrateur peut gérer les équipements.';
  if (reponse.status === 404) return 'Cet espace ou cet équipement est introuvable.';
  if (reponse.status === 409) return 'Cet équipement existe déjà dans l’espace.';
  return 'Une erreur est survenue. Veuillez réessayer.';
}

const VIDE = { nom: '', quantite: '1' };

export default function EquipementsEspace({ espaceId, estAdmin = false, modifiable = true, onNonConnecte }) {
  const [equipements, setEquipements] = useState([]);
  const [chargement, setChargement] = useState(true);
  const [erreur, setErreur] = useState('');
  const [message, setMessage] = useState('');
  const [nouveau, setNouveau] = useState(VIDE);
  const [edition, setEdition] = useState(null); // { id, nom, quantite }
  const [enCours, setEnCours] = useState(false);

  const gerer = estAdmin && modifiable;
  const url = `/api/espaces/${espaceId}/equipements`;

  const charger = useCallback(async () => {
    setChargement(true);
    try {
      const reponse = await fetch(url, { credentials: 'include' });
      if (reponse.status === 401) {
        onNonConnecte?.();
        return;
      }
      if (!reponse.ok) throw new Error(await messageErreur(reponse));
      setEquipements(await reponse.json());
    } catch (e) {
      setErreur(e.message || 'Impossible de charger les équipements.');
    } finally {
      setChargement(false);
    }
  }, [url, onNonConnecte]);

  useEffect(() => {
    charger();
  }, [charger]);

  async function envoyer(methode, adresse, corps, succes) {
    setEnCours(true);
    setErreur('');
    setMessage('');
    try {
      const reponse = await fetch(adresse, {
        method: methode,
        credentials: 'include',
        headers: corps ? { 'Content-Type': 'application/json' } : undefined,
        body: corps ? JSON.stringify(corps) : undefined,
      });
      if (reponse.status === 401) {
        onNonConnecte?.();
        return false;
      }
      if (!reponse.ok) throw new Error(await messageErreur(reponse));
      setMessage(succes);
      await charger();
      return true;
    } catch (e) {
      setErreur(e.message || 'Enregistrement impossible.');
      return false;
    } finally {
      setEnCours(false);
    }
  }

  function valide(champs) {
    const quantite = Number(champs.quantite);
    if (!champs.nom.trim()) {
      setErreur('Indiquez le nom de l’équipement.');
      return null;
    }
    if (!Number.isInteger(quantite) || quantite < 1 || quantite > 999) {
      setErreur('La quantité doit être un nombre entier entre 1 et 999.');
      return null;
    }
    return { nom: champs.nom.trim(), quantite };
  }

  async function ajouter(event) {
    event.preventDefault();
    const corps = valide(nouveau);
    if (!corps) return;
    if (await envoyer('POST', url, corps, `« ${corps.nom} » a été ajouté.`)) setNouveau(VIDE);
  }

  async function enregistrer(event) {
    event.preventDefault();
    const corps = valide(edition);
    if (!corps) return;
    if (await envoyer('PUT', `${url}/${edition.id}`, corps, `« ${corps.nom} » a été modifié.`)) setEdition(null);
  }

  function retirer(equipement) {
    envoyer('DELETE', `${url}/${equipement.id}`, null, `« ${equipement.nom} » a été retiré.`);
  }

  const total = equipements.reduce((somme, e) => somme + e.quantite, 0);

  return (
    <section className="fiche-blocages fiche-equipements" aria-labelledby="titre-equipements">
      <div className="fiche-blocages-entete">
        <div>
          <p className="fiche-eyebrow">Matériel</p>
          <h2 id="titre-equipements">Équipements</h2>
        </div>
        <span className="fiche-blocages-compteur">
          {equipements.length} type{equipements.length > 1 ? 's' : ''} · {total} élément{total > 1 ? 's' : ''}
        </span>
      </div>

      {message && <p className="fiche-blocages-message" role="status">{message}</p>}
      {erreur && <p className="fiche-blocages-erreur" role="alert">{erreur}</p>}
      {estAdmin && !modifiable && (
        <p className="fiche-blocages-vide">Cet espace est archivé : ses équipements ne peuvent plus être modifiés.</p>
      )}

      {chargement && <p className="vide">Chargement des équipements…</p>}
      {!chargement && equipements.length === 0 && (
        <p className="fiche-blocages-vide">
          {gerer ? 'Aucun équipement pour l’instant. Ajoutez le premier ci-dessous.' : 'Aucun équipement renseigné pour cet espace.'}
        </p>
      )}

      {!chargement && equipements.length > 0 && (
        <ul className="equipements-liste">
          {equipements.map((equipement) => (
            <li key={equipement.id} className="equipement">
              {edition?.id === equipement.id ? (
                <form className="equipement-edition" onSubmit={enregistrer}>
                  <label className="sr-only" htmlFor={`equipement-nom-${equipement.id}`}>Nom</label>
                  <input id={`equipement-nom-${equipement.id}`} value={edition.nom} maxLength={100}
                    onChange={(e) => setEdition({ ...edition, nom: e.target.value })} />
                  <label className="sr-only" htmlFor={`equipement-quantite-${equipement.id}`}>Quantité</label>
                  <input id={`equipement-quantite-${equipement.id}`} type="number" min="1" max="999"
                    className="equipement-quantite-champ" value={edition.quantite}
                    onChange={(e) => setEdition({ ...edition, quantite: e.target.value })} />
                  <button type="submit" className="bouton-menthe" disabled={enCours}>Enregistrer</button>
                  <button type="button" className="bouton-secondaire" onClick={() => setEdition(null)}>Annuler</button>
                </form>
              ) : (
                <>
                  <span className="equipement-quantite">{equipement.quantite}</span>
                  <span className="equipement-nom">{equipement.nom}</span>
                  {gerer && (
                    <span className="equipement-actions">
                      <button type="button" className="bouton-secondaire" disabled={enCours}
                        onClick={() => setEdition({ id: equipement.id, nom: equipement.nom, quantite: String(equipement.quantite) })}>
                        Modifier
                      </button>
                      <button type="button" className="bouton-secondaire" disabled={enCours}
                        aria-label={`Retirer ${equipement.nom}`} onClick={() => retirer(equipement)}>
                        Retirer
                      </button>
                    </span>
                  )}
                </>
              )}
            </li>
          ))}
        </ul>
      )}

      {gerer && (
        <form className="equipement-ajout" onSubmit={ajouter} noValidate>
          <label>
            Équipement
            <input value={nouveau.nom} maxLength={100} placeholder="Ex. PC, vidéoprojecteur, tableau blanc"
              onChange={(e) => setNouveau({ ...nouveau, nom: e.target.value })} />
          </label>
          <label>
            Quantité
            <input type="number" min="1" max="999" value={nouveau.quantite}
              onChange={(e) => setNouveau({ ...nouveau, quantite: e.target.value })} />
          </label>
          <button type="submit" className="bouton-menthe" disabled={enCours}>
            {enCours ? 'Enregistrement…' : 'Ajouter'}
          </button>
        </form>
      )}
    </section>
  );
}
