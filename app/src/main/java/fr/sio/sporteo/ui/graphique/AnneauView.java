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

import fr.sio.sporteo.metier.Format;
import fr.sio.sporteo.model.Point;

/**
 * Anneau « CA par univers sportif » (EF-D-03) : chaque part = un univers, total au centre.
 * La légende (nom + %) est écrite par l'écran à côté, avec les mêmes couleurs (Palette.serie).
 */
public class AnneauView extends View {

    private final List<Point> parts = new ArrayList<>();
    private final Paint peinture = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint texte = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF cadre = new RectF();
    private final float dp;
    private final Typeface normal;   // Poppins Regular
    private final Typeface gras;     // Poppins SemiBold

    public AnneauView(Context context, AttributeSet attrs) {
        super(context, attrs);
        dp = getResources().getDisplayMetrics().density;
        peinture.setStyle(Paint.Style.STROKE);
        texte.setTextAlign(Paint.Align.CENTER);
        normal = Palette.police(context, false);
        gras = Palette.police(context, true);
    }

    /** Nouvelles parts à dessiner (CA par univers), puis on redessine. */
    public void afficher(List<Point> nouvelles) {
        parts.clear();
        parts.addAll(nouvelles);
        setContentDescription("Répartition du chiffre d'affaires par univers");
        invalidate();
    }

    /** Le graphique est un carré de 170 dp. */
    @Override
    protected void onMeasure(int largeur, int hauteur) {
        int cote = (int) (170 * dp);
        setMeasuredDimension(cote, cote);
    }

    /** Dessine l'anneau : un arc par univers, proportionnel à sa part du CA, et le total au centre. */
    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        double total = 0;
        for (Point p : parts) {
            total += p.valeur;
        }
        float epaisseur = 28 * dp;
        peinture.setStrokeWidth(epaisseur);
        cadre.set(epaisseur / 2, epaisseur / 2, getWidth() - epaisseur / 2, getHeight() - epaisseur / 2);
        if (total <= 0) {
            peinture.setColor(Palette.GRIS_LIGNE);
            canvas.drawArc(cadre, 0, 360, false, peinture);
        } else {
            float depart = -90;   // on commence en haut, comme une horloge
            for (int i = 0; i < parts.size(); i++) {
                float angle = (float) (360 * parts.get(i).valeur / total);
                peinture.setColor(Palette.serie(i));
                canvas.drawArc(cadre, depart, Math.max(angle - 1.5f, 0.5f), false, peinture);   // fin trait blanc entre les parts
                depart += angle;
            }
        }
        texte.setColor(Palette.GRIS_TEXTE);
        texte.setTextSize(11 * getResources().getDisplayMetrics().scaledDensity);
        texte.setTypeface(normal);
        canvas.drawText("CA total", getWidth() / 2f, getHeight() / 2f - 6 * dp, texte);
        texte.setColor(Palette.NAVY);
        texte.setTypeface(gras);
        texte.setTextSize(15 * getResources().getDisplayMetrics().scaledDensity);
        canvas.drawText(Format.montantRond(total), getWidth() / 2f, getHeight() / 2f + 14 * dp, texte);
    }
}
