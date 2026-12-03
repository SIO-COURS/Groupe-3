package fr.sio.sporteo.ui;

import android.app.Activity;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import com.example.groupe3sporteo.R;

/**
 * Ce qu'on montre à la place du contenu : une roue pendant le chargement, ou une icône et une phrase
 * quand il n'y a rien à afficher (inclure_etat.xml).
 */
public final class Etat {

    private Etat() {
    }

    /** Affiche la roue de chargement à la place de la liste. */
    public static void chargement(Activity ecran) {
        montrer(ecran, true, 0, null);
    }

    /** Affiche une icône et un message à la place de la liste vide. */
    public static void vide(Activity ecran, int icone, String texte) {
        montrer(ecran, false, icone, texte);
    }

    /** Liste vide avec un bouton pour repartir (« Voir le catalogue »). */
    public static void vide(Activity ecran, int icone, String texte, String bouton, View.OnClickListener action) {
        montrer(ecran, false, icone, texte);
        TextView b = ecran.findViewById(R.id.etat_bouton);
        b.setVisibility(View.VISIBLE);
        b.setText(bouton);
        b.setOnClickListener(action);
    }

    /** Cache la zone d'état : la liste est prête. */
    public static void cacher(Activity ecran) {
        ecran.findViewById(R.id.etat).setVisibility(View.GONE);
    }

    /** Affiche la zone d'état : roue de chargement, ou icône et message. */
    private static void montrer(Activity ecran, boolean chargement, int icone, String texte) {
        ecran.findViewById(R.id.etat).setVisibility(View.VISIBLE);
        ecran.findViewById(R.id.etat_chargement).setVisibility(chargement ? View.VISIBLE : View.GONE);
        ecran.findViewById(R.id.etat_bouton).setVisibility(View.GONE);
        ImageView image = ecran.findViewById(R.id.etat_image);
        image.setVisibility(chargement ? View.GONE : View.VISIBLE);
        if (icone != 0) {
            image.setImageResource(icone);
        }
        TextView message = ecran.findViewById(R.id.message);
        message.setVisibility(texte == null ? View.GONE : View.VISIBLE);
        message.setText(texte);
    }
}
