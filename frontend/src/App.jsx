import { useEffect, useState } from 'react';
import CampusMap from './CampusMap.jsx';
import LoginForm from './LoginForm.jsx';
import AdminComptes from './admin/AdminComptes.jsx';
import ChangerMotDePasse from './ChangerMotDePasse.jsx';
import AccueilEtudiant from './AccueilEtudiant.jsx';
import AccueilEnseignant from './AccueilEnseignant.jsx';
// import ListeEspaces from './admin/ListeEspaces.jsx';
import EspacesCampus from './espaces/EspacesCampus.jsx';
import DetailsEspace from './espaces/DetailsEspace.jsx';
import MesSignalements from './signalements/MesSignalements.jsx';
import MesReservations from './reservations/MesReservations.jsx';
import HistoriqueReservations from './reservations/HistoriqueReservations.jsx';
import Shell from './layout/Shell.jsx';
import EnTete from './layout/EnTete.jsx';
import Panneau from './admin/Panneau.jsx';

const ONGLETS_ADMIN = ['tableau-de-bord', 'statistiques', 'comptes', 'espaces', 'reservations', 'annonces', 'signalements'];

function ongletDepuis(recherche) {
  const onglet = new URLSearchParams(recherche).get('onglet');
  return ONGLETS_ADMIN.includes(onglet) ? onglet : 'tableau-de-bord';
}

/** Page publique : le plan du campus à gauche, le formulaire à droite. */
function PageDeConnexion({ children }) {
  return (
    <div className="shell">
      <aside className="campus">
        <p className="brand">SmartCampus</p>
        <div className="campus-intro">
          <h1>Tout le campus, dans une seule connexion.</h1>
          <CampusMap />
        </div>
      </aside>
      <main className="panel">{children}</main>
    </div>
  );
}

export default function App() {
  // undefined : vérification en cours ; null : non connecté ; objet : utilisateur connecté.
  const [utilisateur, setUtilisateur] = useState(undefined);
  const [chemin, setChemin] = useState(window.location.pathname);
  const [recherche, setRecherche] = useState(window.location.search);
  // Panneau latéral « Changer mon mot de passe », ouvert depuis le nom en haut ou depuis l'accueil.
  const [motDePasseOuvert, setMotDePasseOuvert] = useState(false);
  const [motDePasseModifie, setMotDePasseModifie] = useState(false);

  useEffect(() => {
    const actualiser = () => {
      setChemin(window.location.pathname);
      setRecherche(window.location.search);
    };
    window.addEventListener('popstate', actualiser);
    return () => window.removeEventListener('popstate', actualiser);
  }, []);

  useEffect(() => {
    fetch('/api/auth/me')
      .then((response) => (response.ok ? response.json() : null))
      .then((data) => setUtilisateur(data))
      .catch(() => setUtilisateur(null));
  }, []);

  function naviguer(vers) {
    window.history.pushState({}, '', vers);
    setChemin(window.location.pathname);
    setRecherche(window.location.search);
    window.scrollTo(0, 0);
  }

  // Corrige l'adresse sans ajouter d'entrée dans l'historique (redirections).
  useEffect(() => {
    if (!utilisateur || utilisateur.changerMotDePasse) return;
    const estAdmin = utilisateur.role === 'ADMINISTRATEUR';
    let cible = null;
    if (chemin === '/mot-de-passe') {
      // Ancienne adresse : on ouvre le panneau par-dessus l'accueil.
      cible = estAdmin ? '/accueil?onglet=comptes' : '/accueil';
      setMotDePasseModifie(false);
      setMotDePasseOuvert(true);
    } else if (estAdmin && chemin === '/espaces') cible = '/accueil?onglet=espaces';
    else if (estAdmin && (chemin === '/signalements' || chemin === '/reservations')) cible = '/accueil?onglet=signalements';
    else if (!['/accueil', '/espaces', '/reservations', '/reservations/historique', '/signalements'].includes(chemin)
      && !/^\/espaces\/\d+$/.test(chemin)) cible = '/accueil';
    if (cible) {
      window.history.replaceState({}, '', cible);
      setChemin(window.location.pathname);
      setRecherche(window.location.search);
    }
  }, [utilisateur, chemin]);

  const deconnexion = () => setUtilisateur(null);
  const ouvrirMotDePasse = () => {
    setMotDePasseModifie(false);
    setMotDePasseOuvert(true);
  };

  // Non connecté (ou vérification en cours) : page de connexion.
  if (!utilisateur) {
    if (utilisateur === null && chemin !== '/connexion') {
      window.history.replaceState({}, '', '/connexion');
    }
    return (
      <PageDeConnexion>
        {utilisateur === undefined ? <p className="muted">Chargement…</p> : <LoginForm />}
      </PageDeConnexion>
    );
  }

  // Premier mot de passe à changer : obligatoire avant tout le reste.
  if (utilisateur.changerMotDePasse) {
    if (chemin !== '/mot-de-passe') window.history.replaceState({}, '', '/mot-de-passe');
    return (
      <PageDeConnexion>
        <ChangerMotDePasse obligatoire onChange={() => { window.history.replaceState({}, '', '/accueil'); window.location.reload(); }} />
      </PageDeConnexion>
    );
  }

  const estAdmin = utilisateur.role === 'ADMINISTRATEUR';
  const estDemandeur = utilisateur.role === 'ETUDIANT' || utilisateur.role === 'ENSEIGNANT';
  const correspondance = chemin.match(/^\/espaces\/(\d+)$/);
  const onglet = ongletDepuis(recherche);
  let contenu;

  if (correspondance) {
    contenu = (
      <DetailsEspace
        key={correspondance[1]}
        id={correspondance[1]}
        estAdmin={estAdmin}
        role={utilisateur.role}
        onRetour={() => naviguer(estAdmin ? '/accueil?onglet=espaces' : '/espaces')}
        onNonConnecte={deconnexion}
        peutSignaler={estDemandeur}
        peutReserver={estDemandeur}
        onReservationCreee={() => naviguer('/reservations')}
      />
    );
  } else if (chemin === '/espaces' && !estAdmin) {
    contenu = (
      <>
        <EnTete
          surtitre="Campus"
          titre="Espaces du campus"
          description="Salles, amphithéâtres, bibliothèque, terrain et buvette : ouvrez une fiche pour voir les disponibilités et réserver."
        />
        <EspacesCampus onNonConnecte={deconnexion} />
      </>
    );
  } else if (chemin === '/reservations' && estDemandeur) {
    contenu = <MesReservations onNonConnecte={deconnexion} onRetour={() => naviguer('/accueil')} />;
  } else if (chemin === '/reservations/historique') {
    contenu = <HistoriqueReservations utilisateur={utilisateur} onNonConnecte={deconnexion} onRetour={() => naviguer(estAdmin ? '/accueil?onglet=reservations' : '/accueil')} />;
  } else if (chemin === '/signalements' && estDemandeur) {
    contenu = <MesSignalements onNonConnecte={deconnexion} />;
  } else if (estAdmin) {
    contenu = <AdminComptes
      key={onglet}
      onglet={onglet}
      emailConnecte={utilisateur.email}
      naviguer={naviguer}
    />;
  } else {
    const Accueil = utilisateur.role === 'ENSEIGNANT' ? AccueilEnseignant : AccueilEtudiant;
    contenu = <Accueil utilisateur={utilisateur} naviguer={naviguer} onChangerMotDePasse={ouvrirMotDePasse} />;
  }

  return (
    <Shell utilisateur={utilisateur} chemin={chemin} onglet={onglet} naviguer={naviguer}
      onDeconnexion={deconnexion} onMonCompte={ouvrirMotDePasse}>
      {contenu}
      {motDePasseOuvert && (
        <Panneau
          titre="Changer mon mot de passe"
          sousTitre="Choisissez un mot de passe que vous n’utilisez nulle part ailleurs."
          onFermer={() => setMotDePasseOuvert(false)}
        >
          {motDePasseModifie ? (
            <div className="panneau-succes">
              <p role="status" className="alerte alerte-succes">Votre mot de passe a été modifié.</p>
              <button type="button" className="submit" onClick={() => setMotDePasseOuvert(false)}>Fermer</button>
            </div>
          ) : (
            <ChangerMotDePasse dansPanneau onChange={() => setMotDePasseModifie(true)} />
          )}
        </Panneau>
      )}
    </Shell>
  );
}
