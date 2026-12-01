import Accueil from './layout/Accueil.jsx';

export default function AccueilEtudiant({ utilisateur, naviguer, onChangerMotDePasse }) {
  return (
    <Accueil
      utilisateur={utilisateur}
      surtitre="Espace étudiant"
      description="Retrouvez ici les espaces du campus, vos réservations, vos signalements et les annonces."
      titreProfil="Informations étudiantes"
      infos={[
        ['Filière', utilisateur.filiere],
        ['Niveau', utilisateur.niveau],
        ['Numéro étudiant', utilisateur.numero],
        ['Code Massar', utilisateur.codeMassar],
      ]}
      naviguer={naviguer}
      onChangerMotDePasse={onChangerMotDePasse}
    />
  );
}
