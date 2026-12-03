package fr.sio.sporteo.ui.graphique;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.View;

import java.util.ArrayList;
import java.util.List;

import fr.sio.sporteo.metier.Format;
import fr.sio.sporteo.model.Point;

/**
 * Courbe d'évolution du chiffre d'affaires (EF-D-02), comme sur la maquette :
 * ligne bleue, aire bleu pâle dessous, dernier point en orange, graduations à gauche.
 */
public class CourbeView extends View {

    private final List<Point> points = new ArrayList<>();
    private final Paint ligne = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint aire = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint grille = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint texte = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint rond = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float dp;

    public CourbeView(Context context, AttributeSet attrs) {
        super(context, attrs);
        dp = getResources().getDisplayMetrics().density;
        ligne.setColor(Palette.BLEU);
        ligne.setStyle(Paint.Style.STROKE);
        ligne.setStrokeWidth(2.5f * dp);
        aire.setColor(Palette.BLEU_PALE);
        grille.setColor(Palette.GRIS_LIGNE);
        grille.setStrokeWidth(dp);
        texte.setColor(Palette.GRIS_TEXTE);
        texte.setTextSize(10 * getResources().getDisplayMetrics().scaledDensity);
        texte.setTypeface(Palette.police(context, false));   // Poppins, comme le reste de l'appli
    }

    /** Nouveaux points à dessiner (CA par heure, jour ou mois), puis on redessine. */
    public void afficher(List<Point> nouveaux) {
        points.clear();
        points.addAll(nouveaux);
        setContentDescription("Évolution du chiffre d'affaires sur " + points.size() + " périodes");
        invalidate();
    }

    /** La courbe fait 220 dp de haut. */
    @Override
    protected void onMeasure(int largeur, int hauteur) {
        super.onMeasure(largeur, MeasureSpec.makeMeasureSpec((int) (220 * dp), MeasureSpec.EXACTLY));
    }

    /** Dessine la grille, l'aire bleue sous la courbe, la courbe et les dates en bas. */
    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (points.isEmpty()) {
            return;
        }
        double max = 0;
        for (Point p : points) {
            max = Math.max(max, p.valeur);
        }
        max = max <= 0 ? 1 : max * 1.15;   // un peu de marge au-dessus du point le plus haut

        float gauche = 52 * dp;
        float droite = getWidth() - 8 * dp;
        float haut = 10 * dp;
        float bas = getHeight() - 22 * dp;

        // Graduations horizontales (0, 25 %, 50 %, 75 %, 100 % du maximum)
        for (int i = 0; i <= 4; i++) {
            float y = bas - (bas - haut) * i / 4f;
            canvas.drawLine(gauche, y, droite, y, grille);
            canvas.drawText(Format.montantRond(max * i / 4), 0, y + 4 * dp, texte);
        }

        int n = points.size();
        float pas = n > 1 ? (droite - gauche) / (n - 1) : 0;
        Path courbe = new Path();
        Path surface = new Path();
        for (int i = 0; i < n; i++) {
            float x = gauche + pas * i;
            float y = (float) (bas - (bas - haut) * points.get(i).valeur / max);
            if (i == 0) {
                courbe.moveTo(x, y);
                surface.moveTo(x, bas);
            }
            courbe.lineTo(x, y);
            surface.lineTo(x, y);
        }
        surface.lineTo(gauche + pas * (n - 1), bas);
        surface.close();
        canvas.drawPath(surface, aire);
        canvas.drawPath(courbe, ligne);

        // Libellés en bas : au plus ~7, pour qu'ils ne se chevauchent pas
        int saut = Math.max(1, (int) Math.ceil(n / 7.0));
        for (int i = 0; i < n; i += saut) {
            float x = gauche + pas * i;
            String libelle = points.get(i).libelle;
            float largeur = texte.measureText(libelle);
            // Le dernier libellé reste dans le cadre au lieu d'être coupé à droite
            canvas.drawText(libelle, Math.min(x - largeur / 2, getWidth() - largeur), getHeight() - 4 * dp, texte);
        }

        // Points : blancs cerclés de bleu, le dernier en orange (comme la maquette)
        for (int i = 0; i < n; i++) {
            if (n > 31 && i != n - 1) {
                continue;   // trop de points : on ne dessine que le dernier
            }
            float x = gauche + pas * i;
            float y = (float) (bas - (bas - haut) * points.get(i).valeur / max);
            boolean dernier = i == n - 1;
            rond.setStyle(Paint.Style.FILL);
            rond.setColor(dernier ? Palette.ORANGE : 0xFFFFFFFF);
            canvas.drawCircle(x, y, (dernier ? 5 : 3.5f) * dp, rond);
            if (!dernier) {
                rond.setStyle(Paint.Style.STROKE);
                rond.setStrokeWidth(2 * dp);
                rond.setColor(Palette.BLEU);
                canvas.drawCircle(x, y, 3.5f * dp, rond);
            }
        }
    }
}
