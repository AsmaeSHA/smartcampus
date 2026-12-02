import { useState } from 'react';
import './recherche-avancee.css';

// SC-202 : recherche des espaces par équipement, quantité et créneau libre.
// Le type et le texte se filtrent ensuite dans la liste, sur les résultats.
export default function RechercheAvancee({ onResultats, onNonConnecte }) {
  const [equipement, setEquipement] = useState('');
  const [quantiteMin, setQuantiteMin] = useState('');
  const [date, setDate] = useState('');
  const [heureDebut, setHeureDebut] = useState('');
  const [heureFin, setHeureFin] = useState('');
  const [enCours, setEnCours] = useState(false);
  const [erreur, setErreur] = useState('');
  const [resume, setResume] = useState('');

  function verifier() {
    const creneau = date || heureDebut || heureFin;
    if (creneau && !(date && heureDebut && heureFin)) {
      return 'Pour un créneau, indiquez la date, l’heure de début et l’heure de fin.';
    }
    if (creneau && heureFin <= heureDebut) {
      return 'L’heure de fin doit être après l’heure de début.';
    }
    if (quantiteMin && !equipement.trim()) {
      return 'Indiquez un équipement pour préciser une quantité.';
    }
    if (quantiteMin && Number(quantiteMin) < 1) {
      return 'La quantité minimale doit être au moins 1.';
    }
    return '';
  }

  async function rechercher(e) {
    e.preventDefault();
    const probleme = verifier();
    if (probleme) {
      setErreur(probleme);
      return;
    }

    const params = new URLSearchParams();
    if (equipement.trim()) params.set('equipement', equipement.trim());
    if (quantiteMin) params.set('quantiteMin', quantiteMin);
    if (date) {
      params.set('debut', `${date}T${heureDebut}`);
      params.set('fin', `${date}T${heureFin}`);
    }

    setEnCours(true);
    setErreur('');
    try {
      const res = await fetch(`/api/espaces/recherche?${params}`, { credentials: 'include' });
      if (res.status === 401) {
        onNonConnecte?.();
        return;
      }
      const data = await res.json().catch(() => null);
      if (!res.ok) {
        setErreur(data?.message || 'La recherche a échoué.');
        return;
      }
      onResultats(Array.isArray(data) ? data : []);
      setResume(construireResume());
    } catch {
      setErreur('Le serveur ne répond pas. Vérifiez que le backend est démarré.');
    } finally {
      setEnCours(false);
    }
  }

  function construireResume() {
    const morceaux = [];
    if (equipement.trim()) {
      morceaux.push(quantiteMin ? `${equipement.trim()} (au moins ${quantiteMin})` : equipement.trim());
    }
    if (date) {
      const jour = new Date(`${date}T00:00`).toLocaleDateString('fr-FR', {
        weekday: 'long', day: 'numeric', month: 'long',
      });
      morceaux.push(`libres le ${jour} de ${heureDebut} à ${heureFin}`);
    }
    return morceaux.length ? `Espaces actifs : ${morceaux.join(', ')}` : 'Tous les espaces actifs';
  }

  function reinitialiser() {
    setEquipement('');
    setQuantiteMin('');
    setDate('');
    setHeureDebut('');
    setHeureFin('');
    setErreur('');
    setResume('');
    onResultats(null);
  }

  return (
    <form className="recherche-avancee" onSubmit={rechercher} aria-label="Recherche avancée">
      <p className="recherche-avancee-titre">Recherche avancée</p>

      <div className="recherche-avancee-champs">
        <label>
          Équipement
          <input
            type="text"
            placeholder="ex. Vidéoprojecteur, PC"
            value={equipement}
            onChange={(e) => setEquipement(e.target.value)}
          />
        </label>

        <label className="champ-court">
          Quantité min.
          <input
            type="number"
            min="1"
            placeholder="ex. 30"
            value={quantiteMin}
            onChange={(e) => setQuantiteMin(e.target.value)}
          />
        </label>

        <label>
          Date
          <input type="date" value={date} onChange={(e) => setDate(e.target.value)} />
        </label>

        <label className="champ-court">
          De
          <input type="time" min="08:00" max="20:00" value={heureDebut} onChange={(e) => setHeureDebut(e.target.value)} />
        </label>

        <label className="champ-court">
          À
          <input type="time" min="08:00" max="20:00" value={heureFin} onChange={(e) => setHeureFin(e.target.value)} />
        </label>
      </div>

      <div className="recherche-avancee-actions">
        <button type="submit" className="bouton-menthe" disabled={enCours}>
          {enCours ? 'Recherche…' : 'Rechercher'}
        </button>
        {resume && (
          <button type="button" className="bouton-secondaire" onClick={reinitialiser}>
            Réinitialiser
          </button>
        )}
        {resume && !erreur && <p className="recherche-avancee-resume" aria-live="polite">{resume}</p>}
      </div>

      {erreur && <p role="alert" className="error recherche-avancee-erreur">{erreur}</p>}
    </form>
  );
}