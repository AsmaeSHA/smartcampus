import { useEffect, useState } from 'react';
import './statistiques.css';

function datePourChamp(date) {
  const decalage = date.getTimezoneOffset() * 60_000;
  return new Date(date.getTime() - decalage).toISOString().slice(0, 10);
}

function TableauStatistique({ titre, colonnes, lignes }) {
  return (
    <section className="statistiques-tableau">
      <h3>{titre}</h3>
      {lignes.length === 0 ? (
        <p className="statistiques-vide">Aucune réservation pour cette période.</p>
      ) : (
        <div className="statistiques-tableau-defilement">
          <table>
            <thead>
              <tr>{colonnes.map((colonne) => <th key={colonne}>{colonne}</th>)}</tr>
            </thead>
            <tbody>
              {lignes.map((ligne, index) => (
                <tr key={`${titre}-${index}`}>
                  {ligne.map((valeur, cellule) => <td key={`${index}-${cellule}`}>{valeur}</td>)}
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </section>
  );
}

export default function StatistiquesReservations() {
  const aujourdHui = datePourChamp(new Date());
  const debutAnnee = `${aujourdHui.slice(0, 4)}-01-01`;
  const [debut, setDebut] = useState(debutAnnee);
  const [fin, setFin] = useState(aujourdHui);
  const [statistiques, setStatistiques] = useState(null);
  const [chargement, setChargement] = useState(false);
  const [exportEnCours, setExportEnCours] = useState(false);
  const [erreur, setErreur] = useState('');

  async function charger(debutChoisi, finChoisie) {
    setChargement(true);
    setErreur('');
    try {
      const params = new URLSearchParams({ debut: debutChoisi, fin: finChoisie });
      const reponse = await fetch(`/api/admin/statistiques?${params}`, { credentials: 'include' });
      const donnees = await reponse.json().catch(() => ({}));
      if (!reponse.ok) {
        throw new Error(donnees.message || 'Impossible de charger les statistiques.');
      }
      setStatistiques(donnees);
    } catch (e) {
      setErreur(e.message || 'Impossible de charger les statistiques.');
    } finally {
      setChargement(false);
    }
  }

  useEffect(() => {
    charger(debutAnnee, aujourdHui);
  }, []);

  function rechercher(evenement) {
    evenement.preventDefault();
    if (!debut || !fin || debut > fin) {
      setErreur('Choisissez une période valide : la date de début doit précéder la date de fin.');
      return;
    }
    charger(debut, fin);
  }

  async function exporter() {
    if (!debut || !fin || debut > fin) {
      setErreur('Choisissez une période valide : la date de début doit précéder la date de fin.');
      return;
    }

    setExportEnCours(true);
    setErreur('');
    try {
      const params = new URLSearchParams({ debut, fin });
      const reponse = await fetch(`/api/admin/statistiques/export?${params}`, {
        credentials: 'include',
      });
      if (!reponse.ok) {
        const donnees = await reponse.json().catch(() => ({}));
        throw new Error(donnees.message || 'Impossible d’exporter les statistiques.');
      }

      const fichier = URL.createObjectURL(await reponse.blob());
      const lien = document.createElement('a');
      lien.href = fichier;
      lien.download = `statistiques-reservations_${debut}_${fin}.csv`;
      document.body.appendChild(lien);
      lien.click();
      lien.remove();
      window.setTimeout(() => URL.revokeObjectURL(fichier), 0);
    } catch (e) {
      setErreur(e.message || 'Impossible d’exporter les statistiques.');
    } finally {
      setExportEnCours(false);
    }
  }

  const mois = new Intl.DateTimeFormat('fr-FR', { month: 'long', year: 'numeric', timeZone: 'UTC' });
  const pourcentage = new Intl.NumberFormat('fr-FR', {
    style: 'percent',
    maximumFractionDigits: 1,
  });

  return (
    <section className="statistiques-reservations" aria-labelledby="titre-statistiques">
      <header className="statistiques-entete">
        <div>
          <h2 id="titre-statistiques">Statistiques des réservations</h2>
          <p>Les réservations sont regroupées selon leur date de début ; les deux dates choisies sont incluses.</p>
        </div>
      </header>

      <form className="statistiques-periode" onSubmit={rechercher}>
        <label>
          Du
          <input type="date" value={debut} onChange={(e) => setDebut(e.target.value)} required />
        </label>
        <label>
          Au
          <input type="date" value={fin} onChange={(e) => setFin(e.target.value)} required />
        </label>
        <button type="submit" className="bouton-menthe" disabled={chargement || exportEnCours}>
          {chargement ? 'Chargement…' : 'Afficher'}
        </button>
        <button
          type="button"
          className="bouton-secondaire"
          onClick={exporter}
          disabled={chargement || exportEnCours}
        >
          {exportEnCours ? 'Export…' : 'Exporter en CSV'}
        </button>
      </form>

      {erreur && <p role="alert" className="alerte alerte-erreur">{erreur}</p>}
      {chargement && <p role="status">Chargement des statistiques…</p>}

      {statistiques && !chargement && (
        <>
          <div className="statistiques-taux">
            <span>Taux de refus</span>
            <strong>{pourcentage.format(statistiques.tauxRefus)}</strong>
            <small>Refusées ÷ (confirmées + refusées + terminées)</small>
          </div>

          <div className="statistiques-grille">
            <TableauStatistique
              titre="Réservations par mois"
              colonnes={['Mois', 'Réservations']}
              lignes={statistiques.parMois.map((ligne) => [
                mois.format(new Date(Date.UTC(ligne.annee, ligne.mois - 1, 1))),
                ligne.nombreReservations,
              ])}
            />
            <TableauStatistique
              titre="Réservations par espace"
              colonnes={['Espace', 'Réservations']}
              lignes={statistiques.parEspace.map((ligne) => [ligne.nomEspace, ligne.nombreReservations])}
            />
            <TableauStatistique
              titre="Réservations par statut"
              colonnes={['Statut', 'Réservations']}
              lignes={statistiques.parStatut.map((ligne) => [ligne.statut, ligne.nombreReservations])}
            />
            <TableauStatistique
              titre="Les 5 espaces les plus demandés"
              colonnes={['Espace', 'Réservations']}
              lignes={statistiques.top5Espaces.map((ligne) => [ligne.nomEspace, ligne.nombreReservations])}
            />
          </div>
        </>
      )}
    </section>
  );
}
