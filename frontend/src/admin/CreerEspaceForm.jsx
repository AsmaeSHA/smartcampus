import { useState } from 'react';
import '../espaces/equipements.css';

const TYPES = [
  ['SALLE_COURS', 'Salle de cours'],
  ['SALLE_REUNION', 'Salle de réunion'],
  ['AMPHITHEATRE', 'Amphithéâtre'],
  ['BIBLIOTHEQUE', 'Bibliothèque'],
  ['TERRAIN', 'Terrain'],
  ['BUVETTE', 'Buvette'],
];

const LIGNE_VIDE = { nom: '', quantite: '1' };

export default function CreerEspaceForm({ onCree }) {
  const [champs, setChamps] = useState({ code: '', nom: '', typeEspace: '' });
  // SC-201 : équipements saisis dès la création (ex. « PC » × 30). Les lignes sans nom sont ignorées.
  const [equipements, setEquipements] = useState([]);
  const [erreur, setErreur] = useState('');
  const [envoi, setEnvoi] = useState(false);

  function modifier(cle) {
    return (event) => setChamps((valeurs) => ({ ...valeurs, [cle]: event.target.value }));
  }

  function modifierEquipement(index, cle, valeur) {
    setEquipements((lignes) => lignes.map((ligne, i) => (i === index ? { ...ligne, [cle]: valeur } : ligne)));
  }

  function retirerEquipement(index) {
    setEquipements((lignes) => lignes.filter((_, i) => i !== index));
  }

  async function envoyer(event) {
    event.preventDefault();
    setErreur('');
    if (!champs.code.trim() || !champs.nom.trim() || !champs.typeEspace) {
      setErreur('Renseignez le code, le nom et le type de l’espace.');
      return;
    }
    const lignes = equipements.filter((ligne) => ligne.nom.trim());
    const quantiteInvalide = lignes.find((ligne) => {
      const quantite = Number(ligne.quantite);
      return !Number.isInteger(quantite) || quantite < 1 || quantite > 999;
    });
    if (quantiteInvalide) {
      setErreur(`La quantité de « ${quantiteInvalide.nom.trim()} » doit être un nombre entier entre 1 et 999.`);
      return;
    }

    setEnvoi(true);
    try {
      const response = await fetch('/api/espaces', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          code: champs.code.trim(),
          nom: champs.nom.trim(),
          typeEspace: champs.typeEspace,
          equipements: lignes.map((ligne) => ({ nom: ligne.nom.trim(), quantite: Number(ligne.quantite) })),
        }),
      });
      const data = await response.json().catch(() => ({}));
      if (!response.ok) {
        setErreur(data.message || 'Création impossible. Réessayez plus tard.');
        return;
      }
      setChamps({ code: '', nom: '', typeEspace: '' });
      setEquipements([]);
      onCree(data);
    } catch (error) {
      setErreur('Le serveur ne répond pas. Vérifiez que le backend est démarré.');
    } finally {
      setEnvoi(false);
    }
  }

  return (
    <form className="compte-form" onSubmit={envoyer} noValidate>
      <div className="field">
        <label htmlFor="espace-code">Code</label>
        <input id="espace-code" value={champs.code} onChange={modifier('code')} autoComplete="off" />
      </div>
      <div className="field">
        <label htmlFor="espace-nom">Nom</label>
        <input id="espace-nom" value={champs.nom} onChange={modifier('nom')} autoComplete="off" />
      </div>
      <div className="field">
        <label htmlFor="espace-type">Type d’espace</label>
        <select id="espace-type" value={champs.typeEspace} onChange={modifier('typeEspace')}>
          <option value="">Choisir…</option>
          {TYPES.map(([valeur, libelle]) => <option key={valeur} value={valeur}>{libelle}</option>)}
        </select>
      </div>
      <fieldset className="equipements-creation">
        <legend>Équipements</legend>
        <p className="aide">Facultatif. Vous pourrez aussi les modifier plus tard depuis la fiche de l’espace.</p>
        {equipements.map((ligne, index) => (
          <div className="equipement-ligne" key={index}>
            <input aria-label={`Équipement ${index + 1}`} value={ligne.nom} maxLength={100}
              placeholder="Ex. PC, vidéoprojecteur" onChange={(e) => modifierEquipement(index, 'nom', e.target.value)} />
            <input aria-label={`Quantité de l’équipement ${index + 1}`} type="number" min="1" max="999"
              value={ligne.quantite} onChange={(e) => modifierEquipement(index, 'quantite', e.target.value)} />
            <button type="button" className="bouton-secondaire" aria-label={`Retirer l’équipement ${index + 1}`}
              onClick={() => retirerEquipement(index)}>
              Retirer
            </button>
          </div>
        ))}
        <button type="button" className="bouton-secondaire lien-ajout"
          onClick={() => setEquipements((lignes) => [...lignes, { ...LIGNE_VIDE }])}>
          + Ajouter un équipement
        </button>
      </fieldset>
      {erreur && <p role="alert" className="error"><span>{erreur}</span></p>}
      <div className="form-actions">
        <button type="submit" className="submit" disabled={envoi}>
          {envoi ? 'Création en cours…' : 'Créer l’espace'}
        </button>
      </div>
    </form>
  );
}
