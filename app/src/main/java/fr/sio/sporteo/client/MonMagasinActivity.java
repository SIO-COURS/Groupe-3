package fr.sio.sporteo.client;

import android.os.Bundle;

import com.example.groupe3sporteo.R;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import fr.sio.sporteo.data.CatalogueDao;
import fr.sio.sporteo.data.CompteDao;
import fr.sio.sporteo.metier.Proximite;
import fr.sio.sporteo.metier.Session;
import fr.sio.sporteo.model.Magasin;
import fr.sio.sporteo.model.Utilisateur;
import fr.sio.sporteo.ui.EcranListe;
import fr.sio.sporteo.ui.LigneAffichee;

/**
 * « Mon magasin » : le client choisit son magasin préféré, celui où il retire ses commandes.
 * Le plus proche de chez lui (d'après son code postal) est signalé, avec la distance de chaque magasin.
 * Ce choix le rattache au magasin : ce sont ses vendeurs qui voient sa fiche.
 */
public class MonMagasinActivity extends EcranListe {

    /** Liste des magasins avec leur distance ; un clic en fait « mon magasin ». */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!exiger(Acces.CLIENT)) {
            return;
        }
        installerListe("Mon magasin", ligne -> choisir((Magasin) ligne.donnee));
        recharger();
    }

    /** Relit les magasins : le mien d'abord, puis du plus proche au plus loin. */
    private void recharger() {
        chargement();
        charger(CatalogueDao::listerMagasins, magasins -> {
            Utilisateur moi = moi();
            Magasin proche = Proximite.plusProche(moi.codePostal, magasins);
            // Mon magasin d'abord, puis du plus proche au plus loin (ceux qu'on ne sait pas situer à la fin).
            List<Magasin> tries = new ArrayList<>(magasins);
            Collections.sort(tries, (a, b) -> {
                boolean aMien = moi.idMagasinPrefere != null && moi.idMagasinPrefere == a.id;
                boolean bMien = moi.idMagasinPrefere != null && moi.idMagasinPrefere == b.id;
                if (aMien != bMien) {
                    return aMien ? -1 : 1;
                }
                Integer da = Proximite.distanceKm(moi.codePostal, a);
                Integer db = Proximite.distanceKm(moi.codePostal, b);
                return Integer.compare(da == null ? Integer.MAX_VALUE : da, db == null ? Integer.MAX_VALUE : db);
            });
            List<LigneAffichee> lignes = new ArrayList<>();
            for (Magasin m : tries) {
                boolean leMien = moi.idMagasinPrefere != null && moi.idMagasinPrefere == m.id;
                Integer km = Proximite.distanceKm(moi.codePostal, m);
                String pastille = leMien ? "Mon magasin" : m == proche ? "Le plus proche de chez toi" : null;
                LigneAffichee.Pastille couleur = leMien ? LigneAffichee.Pastille.VERT
                        : m == proche ? LigneAffichee.Pastille.BLEU : LigneAffichee.Pastille.AUCUNE;
                LigneAffichee ligne = new LigneAffichee(m.nom, m.adresseComplete() + "\n" + m.horaires + "\nTél. "
                        + m.telephone, Proximite.texteDistance(km), pastille, couleur, m)
                        .avecIcone(R.drawable.ic_boutique, R.color.sporteo_bleu, R.color.sporteo_bleu_pale);
                ligne.droiteNeutre = true;
                lignes.add(ligne);
            }
            afficherLignes(lignes, R.drawable.ic_boutique, "Aucun magasin.");
            if (moi.codePostal == null) {
                toast("Ajoute ton code postal dans « Mes informations » pour voir le magasin le plus proche");
            }
        });
    }

    /** Enregistre le magasin préféré en base puis met à jour la session. */
    private void choisir(Magasin m) {
        int id = moi().id;
        charger(() -> {
            CompteDao.choisirMagasinPrefere(id, m.id);
            return CompteDao.recharger(id);
        }, u -> {
            Session.mettreAJour(u);
            toast("Ton magasin : " + m.nom);
            recharger();
        });
    }
}
