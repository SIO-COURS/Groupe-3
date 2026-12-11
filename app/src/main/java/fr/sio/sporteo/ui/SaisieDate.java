package fr.sio.sporteo.ui;

import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;

/**
 * Champ « date de naissance » : les « / » s'ajoutent tout seuls pendant la frappe
 * (on tape 01022000, on voit 01/02/2000). Utilisé à l'inscription et dans le profil.
 */
public final class SaisieDate implements TextWatcher {

    /** Vrai pendant qu'on réécrit le texte : évite de se rappeler soi-même en boucle. */
    private boolean enCours;

    private SaisieDate() {
    }

    /** Branche la mise en forme automatique sur le champ. */
    public static void installer(EditText champ) {
        champ.addTextChangedListener(new SaisieDate());
    }

    @Override
    public void beforeTextChanged(CharSequence s, int debut, int avant, int apres) {
    }

    @Override
    public void onTextChanged(CharSequence s, int debut, int avant, int apres) {
    }

    /** Remet le texte en forme jj/mm/aaaa à partir des seuls chiffres tapés (8 au plus). */
    @Override
    public void afterTextChanged(Editable s) {
        if (enCours) {
            return;
        }
        String chiffres = s.toString().replaceAll("[^0-9]", "");
        if (chiffres.length() > 8) {
            chiffres = chiffres.substring(0, 8);
        }
        StringBuilder forme = new StringBuilder();
        for (int i = 0; i < chiffres.length(); i++) {
            if (i == 2 || i == 4) {
                forme.append('/');
            }
            forme.append(chiffres.charAt(i));
        }
        if (!forme.toString().contentEquals(s)) {
            enCours = true;
            s.replace(0, s.length(), forme);
            enCours = false;
        }
    }
}
