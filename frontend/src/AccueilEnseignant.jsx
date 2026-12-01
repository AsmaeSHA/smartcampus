import Accueil from './layout/Accueil.jsx';

export default function AccueilEnseignant({ utilisateur, naviguer, onChangerMotDePasse }) {
  return (
    <Accueil
      utilisateur={utilisateur}
      surtitre="Espace enseignant"
      description="Réservez une salle pour vos séances, suivez vos demandes et signalez un problème."
      titreProfil="Informations professionnelles"
      infos={[
        ['Spécialité', utilisateur.specialite],
        ['Grade', utilisateur.grade],
        ['Numéro enseignant', utilisateur.numero],
        ['Code enseignant', utilisateur.codeEnseignant],
      ]}
      naviguer={naviguer}
      onChangerMotDePasse={onChangerMotDePasse}
    />
  );
}
