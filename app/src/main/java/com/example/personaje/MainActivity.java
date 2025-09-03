package com.example.personaje;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;

/*
  Idea central:
  - El personaje está en un lienzo fijo de 260dp.
  - Las piezas (casco, coraza, grebas) se añaden como ImageView de tamaño natural (wrap_content).
  - Para calzarlas, se usan "offsets" en dp relativos al centro del lienzo.
  - Nunca actualizamos la UI fuera del hilo principal; usamos Handler.
*/
public class MainActivity extends AppCompatActivity {

    // Lienzo y capas
    private FrameLayout flPersonaje;
    private ImageView ivBase, ivCasco, ivCoraza, ivGrebas;

    // Controles
    private ProgressBar progCasco, progCoraza, progGrebas;
    private TextView tvEstadoCasco, tvEstadoCoraza, tvEstadoGrebas;
    private Button btnDescargarCasco, btnDescargarCoraza, btnDescargarGrebas;

    // Estados
    private boolean cascoAplicado, corazaAplicada, grebasAplicadas;
    private boolean cascoDescargando, corazaDescargando, grebasDescargando;

    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    /*
      Offsets por pieza:
      - tx/ty en dp desde el centro del lienzo.
      - s = escala relativa de la pieza (1.0 = tamaño natural del PNG).
      Ajusta estos valores si tu imagen base o sprites difieren.
    */
// ===== Casco (ya te funcionaba razonable, lo dejo ajustado) =====
    private static final float CASCO_S  = 5.5f;   // tamaño del casco
    private static final float CASCO_TX = -0.5f;     // derecha(+)/izquierda(-)
    private static final float CASCO_TY = -92f;   // abajo(+)/arriba(-)

    // ===== Coraza (subía demasiado: la bajamos y la agrandamos un poco) =====
    private static final float CORAZA_S  = 5.0f;  // antes 4.6f
    private static final float CORAZA_TX = 2f;    // leve ajuste a la derecha
    private static final float CORAZA_TY = 16f;   // antes -22f → ahora baja 38dp

    // ===== Grebas (para que queden proporcionales al resto) =====
    private static final float GREBAS_S  = 4.3f;
    private static final float GREBAS_TX = 2f;
    private static final float GREBAS_TY = 85f;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Referencias del lienzo y capas
        flPersonaje = findViewById(R.id.flPersonaje);
        ivBase   = findViewById(R.id.ivBase);
        ivCasco  = findViewById(R.id.ivCasco);
        ivCoraza = findViewById(R.id.ivCoraza);
        ivGrebas = findViewById(R.id.ivGrebas);

        // Controles
        progCasco = findViewById(R.id.progCasco);
        progCoraza = findViewById(R.id.progCoraza);
        progGrebas = findViewById(R.id.progGrebas);

        tvEstadoCasco = findViewById(R.id.tvEstadoCasco);
        tvEstadoCoraza = findViewById(R.id.tvEstadoCoraza);
        tvEstadoGrebas = findViewById(R.id.tvEstadoGrebas);

        btnDescargarCasco = findViewById(R.id.btnDescargarCasco);
        btnDescargarCoraza = findViewById(R.id.btnDescargarCoraza);
        btnDescargarGrebas = findViewById(R.id.btnDescargarGrebas);

        // ProgressBar determinado y quieto
        prepararProgressBar(progCasco);
        prepararProgressBar(progCoraza);
        prepararProgressBar(progGrebas);

        // Capas ocultas iniciales
        ivCasco.setVisibility(ImageView.GONE);
        ivCoraza.setVisibility(ImageView.GONE);
        ivGrebas.setVisibility(ImageView.GONE);

        // Centramos cada capa en el lienzo y aplicamos offsets y escala cuando el layout está listo
        flPersonaje.post(() -> {
            centrarYAplicar(ivCasco,  CASCO_S,  CASCO_TX,  CASCO_TY);
            centrarYAplicar(ivCoraza, CORAZA_S, CORAZA_TX, CORAZA_TY);
            centrarYAplicar(ivGrebas, GREBAS_S, GREBAS_TX, GREBAS_TY);
        });

        // Eventos
        btnDescargarCasco.setOnClickListener(v -> descargarPieza(
                progCasco, tvEstadoCasco,
                () -> { ivCasco.setVisibility(ImageView.VISIBLE); cascoAplicado = true; tvEstadoCasco.setText("Aplicado ✅"); },
                () -> cascoDescargando,
                val -> cascoDescargando = val,
                () -> cascoAplicado
        ));

        btnDescargarCoraza.setOnClickListener(v -> descargarPieza(
                progCoraza, tvEstadoCoraza,
                () -> { ivCoraza.setVisibility(ImageView.VISIBLE); corazaAplicada = true; tvEstadoCoraza.setText("Aplicado ✅"); },
                () -> corazaDescargando,
                val -> corazaDescargando = val,
                () -> corazaAplicada
        ));

        btnDescargarGrebas.setOnClickListener(v -> descargarPieza(
                progGrebas, tvEstadoGrebas,
                () -> { ivGrebas.setVisibility(ImageView.VISIBLE); grebasAplicadas = true; tvEstadoGrebas.setText("Aplicado ✅"); },
                () -> grebasDescargando,
                val -> grebasDescargando = val,
                () -> grebasAplicadas
        ));
    }

    // Configura ProgressBar en modo determinado con nuestro drawable
    private void prepararProgressBar(ProgressBar pb) {
        pb.setIndeterminate(false);
        pb.setIndeterminateDrawable(null);
        pb.setMax(100);
        pb.setProgress(0);
        pb.setProgressDrawable(ContextCompat.getDrawable(this, R.drawable.progress_circle));
    }

    // Centra una capa en el lienzo y aplica escala + offsets en dp
    private void centrarYAplicar(ImageView iv, float scale, float txDp, float tyDp) {
        FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) iv.getLayoutParams();
        lp.gravity = Gravity.CENTER;            // anclamos al centro del lienzo
        iv.setLayoutParams(lp);

        iv.setScaleX(scale);
        iv.setScaleY(scale);
        iv.setTranslationX(dp(txDp));
        iv.setTranslationY(dp(tyDp));
    }

    // Conversión dp->px
    private float dp(float dp) {
        return TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, dp, getResources().getDisplayMetrics());
    }

    /*
      Descarga genérica:
      - Evita duplicar código entre casco/coraza/grebas.
      - No toca UI desde el hilo secundario; usa Handler para postear en UI.
    */
    private void descargarPieza(
            ProgressBar pb,
            TextView tvEstado,
            Runnable onCompleteUi,
            java.util.function.Supplier<Boolean> isDownloadingGetter,
            java.util.function.Consumer<Boolean> isDownloadingSetter,
            java.util.function.Supplier<Boolean> isAppliedGetter
    ) {
        if (isAppliedGetter.get()) { tvEstado.setText("Ya aplicado"); return; }
        if (isDownloadingGetter.get()) return;

        isDownloadingSetter.accept(true);
        tvEstado.setText("Descargando… 0%");
        prepararProgressBar(pb);

        new Thread(() -> {
            try {
                for (int p = 1; p <= 100; p++) {
                    Thread.sleep(50);
                    final int progreso = p;
                    mainHandler.post(() -> {
                        pb.setProgress(progreso);
                        tvEstado.setText("Descargando… " + progreso + "%");
                    });
                }
                mainHandler.post(() -> {
                    onCompleteUi.run();
                    isDownloadingSetter.accept(false);
                });
            } catch (InterruptedException e) {
                mainHandler.post(() -> {
                    tvEstado.setText("Error en descarga");
                    isDownloadingSetter.accept(false);
                });
            }
        }).start();
    }
}
