import { useEffect, useState } from 'react';

const TUILES = [
  {
    cle: 'demandesEnAttente',
    libelle: 'Demandes en attente',
    onglet: 'espaces',
  },
  {
    cle: 'reservationsConfirmeesProchains7Jours',
    libelle: 'Réservations confirmées · 7 prochains jours',
    onglet: 'espaces',
  },
  {
    cle: 'signalementsOuverts',
    libelle: 'Signalements ouverts',
    onglet: 'signalements',
  },
  {
    cle: 'espacesEnMaintenance',
    libelle: 'Espaces en maintenance',
    onglet: 'espaces',
  },
];

export default function TableauDeBord({ naviguer }) {
  const [compteurs, setCompteurs] = useState(null);
  const [erreur, setErreur] = useState('');

  useEffect(() => {
    let actif = true;
    fetch('/api/admin/tableau-de-bord', { credentials: 'include' })
      .then(async (reponse) => {
        if (!reponse.ok) {
          throw new Error('Impossible de charger le tableau de bord.');
        }
        return reponse.json();
      })
      .then((donnees) => {
        if (actif) {
          setCompteurs(donnees);
          setErreur('');
        }
      })
      .catch(() => {
        if (actif) setErreur('Impossible de charger le tableau de bord.');
      });

    return () => {
      actif = false;
    };
  }, []);

  return (
    <section className="tableau-de-bord" aria-labelledby="titre-tableau-de-bord">
      <header className="tableau-de-bord-entete">
        <h2 id="titre-tableau-de-bord">Vue d’ensemble</h2>
        <p>Les indicateurs sont actualisés à chaque ouverture de cet onglet.</p>
      </header>

      {erreur && <p role="alert" className="alerte alerte-erreur">{erreur}</p>}
      {!compteurs && !erreur && <p role="status">Chargement des indicateurs…</p>}

      {compteurs && (
        <div className="tuiles tableau-de-bord-tuiles">
          {TUILES.map((tuile) => (
            <button
              key={tuile.cle}
              type="button"
              className="tuile tableau-de-bord-tuile"
              onClick={() => naviguer(`/accueil?onglet=${tuile.onglet}`)}
            >
              <span className="tuile-nombre">{compteurs[tuile.cle]}</span>
              <span className="tuile-libelle">{tuile.libelle}</span>
              <span className="tableau-de-bord-lien">Consulter →</span>
            </button>
          ))}
        </div>
      )}
    </section>
  );
}
