package fr.sio.sporteo.ui.graphique;

import android.graphics.Color;

/**
 * Couleurs des graphiques, reprises de la charte et de la maquette du tableau de bord (Annexe 4).
 * Même ordre que la maquette : bleu, turquoise, navy, orange, bleu clair, gris, turquoise clair.
 */
public final class Palette {

    public static final int NAVY = Color.parseColor("#0D2742");
    public static final int BLEU = Color.parseColor("#1E6FD9");
    public static final int TURQUOISE = Color.parseColor("#11C2C2");
    public static final int ORANGE = Color.parseColor("#FF6B2C");
    public static final int GRIS_LIGNE = Color.parseColor("#E3E9F2");
    public static final int GRIS_TEXTE = Color.parseColor("#5A6B80");
    public static final int BLEU_PALE = Color.parseColor("#E8F0FC");

    private static final int[] SERIES = {
            BLEU, TURQUOISE, NAVY, ORANGE,
            Color.parseColor("#5B9CF0"), GRIS_TEXTE, Color.parseColor("#7FDCDC")
    };

    private Palette() {
    }

    /** La couleur de la n-ième part (univers, magasin…), en boucle s'il y en a plus de 7. */
    public static int serie(int index) {
        return SERIES[index % SERIES.length];
    }
}
