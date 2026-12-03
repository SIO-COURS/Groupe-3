package fr.sio.sporteo.ui.graphique;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.View;

import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleFunction;

import fr.sio.sporteo.model.Point;

/**
 * Barres horizontales : libellé à gauche, barre, valeur au bout (meilleures ventes, CA par magasin…).
 * Mode « double » : une 2e barre plus fine sous la 1re (ex. CA en bleu, marge en turquoise, EF-D-05).
 * La 1re barre est en orange pour mettre le n°1 en avant, comme sur la maquette.
 */
public class BarresView extends View {

    private final List<Point> barres = new ArrayList<>();
    private final Paint peinture = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint texte = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final float dp;
    private final Typeface normal;   // Poppins Regular
    private final Typeface gras;     // Poppins SemiBold
    private boolean double_ = false;
    private boolean premierEnAvant = true;
    private DoubleFunction<String> format = v -> String.valueOf((long) v);

    public BarresView(Context context, AttributeSet attrs) {
        super(context, attrs);
        dp = getResources().getDisplayMetrics().density;
        texte.setTextSize(12 * getResources().getDisplayMetrics().scaledDensity);
        normal = Palette.police(context, false);
        gras = Palette.police(context, true);
        texte.setTypeface(normal);   // aussi pour mesurer la largeur des libellés
    }

    /**
     * @param deuxSeries   true = dessiner aussi valeur2 (barre fine turquoise)
     * @param premierOrange true = la 1re barre en orange (classement)
     */
    public void afficher(List<Point> nouvelles, boolean deuxSeries, boolean premierOrange, DoubleFunction<String> formatValeur) {
        barres.clear();
        barres.addAll(nouvelles);
        double_ = deuxSeries;
        premierEnAvant = premierOrange;
        format = formatValeur;
        requestLayout();
        invalidate();
    }

    /** Hauteur d'une ligne : plus haute quand il y a deux barres (CA et marge). */
    private float hauteurLigne() {
        return (double_ ? 46 : 34) * dp;
    }

    /** La hauteur dépend du nombre de barres. */
    @Override
    protected void onMeasure(int largeur, int hauteur) {
        int h = (int) Math.max(hauteurLigne(), barres.size() * hauteurLigne());
        super.onMeasure(largeur, MeasureSpec.makeMeasureSpec(h, MeasureSpec.EXACTLY));
    }

    /** Dessine une barre par ligne, proportionnelle à la plus grande valeur, avec son libellé. */
    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        double max = 0;
        for (Point p : barres) {
            max = Math.max(max, Math.max(p.valeur, double_ ? p.valeur2 : 0));
        }
        if (max <= 0) {
            max = 1;
        }
        float zoneLibelle = getWidth() * 0.36f;
        float zoneValeur = 76 * dp;
        float largeurMax = getWidth() - zoneLibelle - zoneValeur;
        for (int i = 0; i < barres.size(); i++) {
            Point p = barres.get(i);
            float haut = i * hauteurLigne() + 6 * dp;
            float epaisseur = 18 * dp;

            texte.setColor(Palette.GRIS_TEXTE);
            texte.setTypeface(normal);
            String libelle = couper(p.libelle, zoneLibelle - 8 * dp);
            canvas.drawText(libelle, zoneLibelle - 8 * dp - texte.measureText(libelle), haut + epaisseur - 5 * dp, texte);

            float largeur = (float) (largeurMax * p.valeur / max);
            peinture.setColor(premierEnAvant && i == 0 ? Palette.ORANGE : Palette.BLEU);
            rect.set(zoneLibelle, haut, zoneLibelle + Math.max(largeur, 2 * dp), haut + epaisseur);
            canvas.drawRoundRect(rect, 4 * dp, 4 * dp, peinture);

            texte.setColor(Palette.NAVY);
            texte.setTypeface(gras);
            canvas.drawText(format.apply(p.valeur), rect.right + 6 * dp, haut + epaisseur - 5 * dp, texte);

            if (double_) {
                float h2 = haut + epaisseur + 3 * dp;
                float largeur2 = (float) (largeurMax * Math.max(0, p.valeur2) / max);
                peinture.setColor(Palette.TURQUOISE);
                rect.set(zoneLibelle, h2, zoneLibelle + Math.max(largeur2, 2 * dp), h2 + 10 * dp);
                canvas.drawRoundRect(rect, 3 * dp, 3 * dp, peinture);
                texte.setTypeface(normal);
                texte.setColor(Palette.GRIS_TEXTE);
                canvas.drawText(format.apply(p.valeur2), rect.right + 6 * dp, h2 + 9 * dp, texte);
            }
        }
    }

    /** Raccourcit un libellé trop long avec « … ». */
    private String couper(String s, float largeurMax) {
        if (texte.measureText(s) <= largeurMax) {
            return s;
        }
        String t = s;
        while (t.length() > 1 && texte.measureText(t + "…") > largeurMax) {
            t = t.substring(0, t.length() - 1);
        }
        return t + "…";
    }
}
