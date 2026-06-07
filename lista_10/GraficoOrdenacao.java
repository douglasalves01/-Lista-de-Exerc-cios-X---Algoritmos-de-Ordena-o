import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;

/**
 * Utilitário de geração de gráficos para o benchmark de ordenação.
 * Chamado diretamente pelo BenchmarkOrdenacao com os dados da execução atual —
 * sem valores hardcoded.
 *
 * Gera três arquivos:
 *   grafico_tempo.png       — tempo médio de execução (segundos, escala log)
 *   grafico_operacoes.png   — trocas / movimentações (escala log)
 *   grafico_comparativo.png — os dois painéis lado a lado
 */
public class GraficoOrdenacao {

    static final Color[] CORES = {
        new Color(214, 69,  65),   // vermelho  – algoritmo 0
        new Color( 39, 174, 96),   // verde     – algoritmo 1
        new Color( 52, 120, 219)   // azul      – algoritmo 2
    };

    static final int W  = 800, H  = 540;
    static final int ML = 110, MR = 200, MT = 65, MB = 75;
    static final int CW = W - ML - MR;
    static final int CH = H - MT - MB;

    // ================================================================
    // Ponto de entrada: chamado pelo BenchmarkOrdenacao com dados reais
    // resultados[si][ai] = { t1, t2, t3, media, dp, mediaOps }
    // ================================================================
    public static void gerarGraficos(String[] algoritmos, int[] sizes,
                                     double[][][] resultados) throws IOException {
        int nA = algoritmos.length;
        int nS = sizes.length;

        double[][] tempos    = new double[nA][nS];
        double[][] operacoes = new double[nA][nS];

        for (int si = 0; si < nS; si++) {
            for (int ai = 0; ai < nA; ai++) {
                double[] r = resultados[si][ai];
                tempos[ai][si]    = (r != null && r[3] > 0) ? r[3] : 1e-7;
                operacoes[ai][si] = (r != null && r[5] > 0) ? r[5] : 1.0;
            }
        }

        String[] lblTamanhos = new String[nS];
        for (int i = 0; i < nS; i++)
            lblTamanhos[i] = String.format("%,d", sizes[i]).replace(',', '.');

        BufferedImage painelTempo = painel(tempos,     lblTamanhos, algoritmos,
                                           "Tempo Médio de Execução", "Tempo (s)",  true);
        BufferedImage painelOps   = painel(operacoes,  lblTamanhos, algoritmos,
                                           "Trocas / Movimentações",  "Operações", true);

        ImageIO.write(painelTempo, "PNG", new File("grafico_tempo.png"));
        ImageIO.write(painelOps,   "PNG", new File("grafico_operacoes.png"));

        // combina os dois painéis em grafico_comparativo.png
        int totalW = painelTempo.getWidth() + painelOps.getWidth() + 20;
        int totalH = Math.max(painelTempo.getHeight(), painelOps.getHeight()) + 70;
        BufferedImage combined = new BufferedImage(totalW, totalH, BufferedImage.TYPE_INT_RGB);
        Graphics2D gf = combined.createGraphics();
        gf.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        gf.setColor(Color.WHITE);
        gf.fillRect(0, 0, totalW, totalH);

        gf.setFont(new Font("SansSerif", Font.BOLD, 17));
        gf.setColor(new Color(30, 30, 30));
        String tit = "Comparativo de Algoritmos de Ordenação";
        gf.drawString(tit, (totalW - gf.getFontMetrics().stringWidth(tit)) / 2, 38);

        gf.drawImage(painelTempo, 0,                           50, null);
        gf.drawImage(painelOps,   painelTempo.getWidth() + 20, 50, null);
        gf.dispose();

        ImageIO.write(combined, "PNG", new File("grafico_comparativo.png"));
    }

    // ================================================================
    // Renderiza um painel de barras agrupadas com eixo Y em escala log
    // ================================================================
    static BufferedImage painel(double[][] dados, String[] tamanhos, String[] algoritmos,
                                String titulo, String eixoY, boolean comLegenda) {
        BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,      RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, W, H);

        // escala log
        double minVal = Double.MAX_VALUE, maxVal = -Double.MAX_VALUE;
        for (double[] linha : dados)
            for (double v : linha) {
                if (v > 0 && v < minVal) minVal = v;
                if (v > maxVal)          maxVal = v;
            }
        if (minVal == Double.MAX_VALUE) minVal = 1e-7;
        if (maxVal <= minVal)           maxVal = minVal * 10;

        double logMin = Math.floor(Math.log10(minVal));
        double logMax = Math.ceil (Math.log10(maxVal));
        if (logMax <= logMin) logMax = logMin + 1;

        // grid e rótulos eixo Y
        g.setFont(new Font("SansSerif", Font.PLAIN, 11));
        FontMetrics fm = g.getFontMetrics();
        for (double exp = logMin; exp <= logMax + 0.01; exp++) {
            int y = logToY(Math.pow(10, exp), logMin, logMax);
            g.setColor(new Color(220, 220, 220));
            g.drawLine(ML, y, ML + CW, y);
            g.setColor(new Color(130, 130, 130));
            String lbl = formatarValor(Math.pow(10, exp));
            g.drawString(lbl, ML - fm.stringWidth(lbl) - 6, y + 4);
        }

        // barras agrupadas
        int nGrupos = tamanhos.length;
        int nAlgos  = algoritmos.length;
        int grupoPad = 30;
        int barraGap = 4;
        int grupoW   = (CW - grupoPad * (nGrupos + 1)) / nGrupos;
        int barraW   = (grupoW - barraGap * (nAlgos - 1)) / nAlgos;

        for (int si = 0; si < nGrupos; si++) {
            int gx = ML + grupoPad + si * (grupoW + grupoPad);
            for (int ai = 0; ai < nAlgos; ai++) {
                int    bx    = gx + ai * (barraW + barraGap);
                double v     = dados[ai][si];
                int    yTopo = logToY(Math.max(v, Math.pow(10, logMin)), logMin, logMax);
                int    yBase = MT + CH;
                int    alt   = Math.max(yBase - yTopo, 1);

                g.setColor(CORES[ai % CORES.length]);
                g.fillRect(bx, yTopo, barraW, alt);
                g.setColor(CORES[ai % CORES.length].darker());
                g.drawRect(bx, yTopo, barraW, alt);

                g.setColor(new Color(60, 60, 60));
                g.setFont(new Font("SansSerif", Font.PLAIN, 9));
                String vlbl = formatarValor(v);
                int    vlblW = g.getFontMetrics().stringWidth(vlbl);
                if (vlblW <= barraW + 4)
                    g.drawString(vlbl, bx + (barraW - vlblW) / 2, yTopo - 3);
            }

            g.setColor(Color.DARK_GRAY);
            g.setFont(new Font("SansSerif", Font.BOLD, 12));
            String tlbl = "n = " + tamanhos[si];
            int    tlblW = g.getFontMetrics().stringWidth(tlbl);
            g.drawString(tlbl, gx + (grupoW - tlblW) / 2, MT + CH + 20);
        }

        // eixos
        g.setColor(Color.DARK_GRAY);
        g.setStroke(new BasicStroke(1.5f));
        g.drawLine(ML, MT, ML, MT + CH);
        g.drawLine(ML, MT + CH, ML + CW, MT + CH);

        // título
        g.setFont(new Font("SansSerif", Font.BOLD, 15));
        g.setColor(new Color(40, 40, 40));
        int tW = g.getFontMetrics().stringWidth(titulo);
        g.drawString(titulo, ML + (CW - tW) / 2, MT - 35);

        g.setFont(new Font("SansSerif", Font.ITALIC, 11));
        g.setColor(Color.GRAY);
        String sub = "(escala logarítmica)";
        int    sW  = g.getFontMetrics().stringWidth(sub);
        g.drawString(sub, ML + (CW - sW) / 2, MT - 18);

        // rótulo eixo Y (rotacionado)
        AffineTransform saved = g.getTransform();
        g.setFont(new Font("SansSerif", Font.BOLD, 12));
        FontMetrics fmY = g.getFontMetrics();
        g.translate(18, MT + CH / 2);
        g.rotate(-Math.PI / 2);
        g.setColor(new Color(60, 60, 60));
        g.drawString(eixoY, -fmY.stringWidth(eixoY) / 2, fmY.getAscent() / 2 - 2);
        g.setTransform(saved);

        // legenda
        if (comLegenda) {
            int lx = ML + CW + 20;
            int ly = MT + 20;
            g.setFont(new Font("SansSerif", Font.BOLD, 12));
            g.setColor(new Color(40, 40, 40));
            g.drawString("Legenda", lx, ly);
            ly += 10;
            g.setFont(new Font("SansSerif", Font.PLAIN, 12));
            for (int ai = 0; ai < nAlgos; ai++) {
                ly += 24;
                g.setColor(CORES[ai % CORES.length]);
                g.fillRoundRect(lx, ly - 12, 18, 14, 4, 4);
                g.setColor(CORES[ai % CORES.length].darker());
                g.drawRoundRect(lx, ly - 12, 18, 14, 4, 4);
                g.setColor(new Color(50, 50, 50));
                g.drawString(algoritmos[ai], lx + 25, ly);
            }
        }

        g.dispose();
        return img;
    }

    static int logToY(double v, double logMin, double logMax) {
        double ratio = (Math.log10(Math.max(v, Math.pow(10, logMin))) - logMin) / (logMax - logMin);
        return (int) (MT + CH - ratio * CH);
    }

    static String formatarValor(double v) {
        if (v >= 1_000_000_000) return String.format("%.1fB", v / 1_000_000_000);
        if (v >= 1_000_000)     return String.format("%.1fM", v / 1_000_000);
        if (v >= 1_000)         return String.format("%.0fK", v / 1_000);
        if (v >= 1)             return String.format("%.2f",  v);
        if (v >= 0.01)          return String.format("%.4f",  v);
        return String.format("%.6f", v);
    }
}
