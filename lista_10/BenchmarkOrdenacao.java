import java.util.Arrays;
import java.util.Random;

/**
 * Comparação Experimental de Algoritmos de Ordenação
 *
 * Algoritmos      : Bubble Sort | Merge Sort | Quick Sort
 * Complexidade pior: O(n²)      | O(n log n) | O(n²)
 * Complexidade méd.: O(n²)      | O(n log n) | O(n log n)
 *
 * Cada algoritmo roda 3 vezes sobre o MESMO vetor original por tamanho.
 * Registra: tempo de cada execução, média, desvio padrão e trocas/movimentações.
 */
public class BenchmarkOrdenacao {

    static final int    RUNS    = 3;
    static final long   TIMEOUT = 300_000_000_000L; // 5 minutos em nanosegundos
    static final int[]  SIZES   = {1_000, 10_000, 100_000};
    static final long   SEED    = 42L;

    // ─────────────────────────── CONTADORES ───────────────────────────

    static long swapCount;  // compartilhado entre algoritmos (resetado antes de cada run)

    // ─────────────────────────── BUBBLE SORT ──────────────────────────
    // Complexidade pior caso: O(n²)  |  Conta trocas entre pares adjacentes

    static boolean bubbleSort(int[] a) {
        int n = a.length;
        long inicio = System.nanoTime();

        for (int i = 0; i < n - 1; i++) {
            if (System.nanoTime() - inicio > TIMEOUT) return false; // timeout

            boolean trocou = false;
            for (int j = 0; j < n - i - 1; j++) {
                if (a[j] > a[j + 1]) {
                    int tmp = a[j]; a[j] = a[j + 1]; a[j + 1] = tmp;
                    swapCount++;
                    trocou = true;
                }
            }
            if (!trocou) break; // já ordenado
        }
        return true;
    }

    // ─────────────────────────── MERGE SORT ───────────────────────────
    // Complexidade pior caso: O(n log n)  |  Conta movimentações (escritas)

    static void mergeSort(int[] a, int esq, int dir) {
        if (esq >= dir) return;
        int meio = (esq + dir) / 2;
        mergeSort(a, esq, meio);
        mergeSort(a, meio + 1, dir);
        merge(a, esq, meio, dir);
    }

    static void merge(int[] a, int esq, int meio, int dir) {
        int[] esqArr = Arrays.copyOfRange(a, esq, meio + 1);
        int[] dirArr = Arrays.copyOfRange(a, meio + 1, dir + 1);

        int i = 0, j = 0, k = esq;
        while (i < esqArr.length && j < dirArr.length) {
            if (esqArr[i] <= dirArr[j]) a[k++] = esqArr[i++];
            else                         a[k++] = dirArr[j++];
            swapCount++;
        }
        while (i < esqArr.length) { a[k++] = esqArr[i++]; swapCount++; }
        while (j < dirArr.length)  { a[k++] = dirArr[j++]; swapCount++; }
    }

    // ─────────────────────────── QUICK SORT ───────────────────────────
    // Complexidade: O(n log n) médio, O(n²) pior caso  |  Conta trocas

    static void quickSort(int[] a, int lo, int hi) {
        if (lo >= hi) return;
        int pi = particionar(a, lo, hi);
        quickSort(a, lo, pi - 1);
        quickSort(a, pi + 1, hi);
    }

    static int particionar(int[] a, int lo, int hi) {
        // Mediana-de-três para reduzir a chance do pior caso
        int mid = (lo + hi) / 2;
        if (a[mid] < a[lo]) { trocar(a, lo, mid); }
        if (a[hi]  < a[lo]) { trocar(a, lo, hi);  }
        if (a[mid] < a[hi]) { trocar(a, mid, hi); }
        // pivot fica em a[hi]
        int pivot = a[hi];
        int i = lo - 1;
        for (int j = lo; j < hi; j++) {
            if (a[j] <= pivot) { i++; if (i != j) trocar(a, i, j); }
        }
        trocar(a, i + 1, hi);
        return i + 1;
    }

    static void trocar(int[] a, int i, int j) {
        int tmp = a[i]; a[i] = a[j]; a[j] = tmp;
        swapCount++;
    }

    // ─────────────────────────── BENCHMARK ────────────────────────────

    static double[] rodarBenchmark(String nome, int[] original) {
        double[] tempos = new double[RUNS];
        long[]   ops    = new long[RUNS];
        boolean  timeout = false;

        for (int r = 0; r < RUNS; r++) {
            int[] copia = Arrays.copyOf(original, original.length);
            swapCount = 0;

            long ini = System.nanoTime();
            boolean ok;

            switch (nome) {
                case "Bubble Sort":
                    ok = bubbleSort(copia);
                    break;
                case "Merge Sort":
                    mergeSort(copia, 0, copia.length - 1);
                    ok = true;
                    break;
                default: // Quick Sort
                    quickSort(copia, 0, copia.length - 1);
                    ok = true;
            }

            double seg = (System.nanoTime() - ini) / 1_000_000_000.0;

            if (!ok) {
                System.out.printf("      Execução %d: TIMEOUT (>300s)%n", r + 1);
                timeout = true;
                tempos[r] = -1;
                ops[r]    = -1;
                break;
            }

            tempos[r] = seg;
            ops[r]    = swapCount;
            System.out.printf("      Execução %d: %12.6f s  |  operações: %,15d%n",
                              r + 1, seg, swapCount);
        }

        // Calcula média e desvio padrão apenas das execuções válidas
        int validos = 0;
        double soma = 0, somaOps = 0;
        for (int r = 0; r < RUNS; r++) {
            if (tempos[r] >= 0) { soma += tempos[r]; somaOps += ops[r]; validos++; }
        }

        if (validos == 0) return new double[]{-1, -1, -1, -1, -1, -1};

        double media = soma / validos;
        double variancia = 0;
        for (int r = 0; r < RUNS; r++) {
            if (tempos[r] >= 0) variancia += Math.pow(tempos[r] - media, 2);
        }
        double dp = Math.sqrt(variancia / validos);
        double mediaOps = somaOps / validos;

        System.out.printf("      → Média: %.6f s  |  DP: %.6f s  |  Ops médias: %,.0f%n",
                          media, dp, mediaOps);

        // Retorna: t1, t2, t3, média, dp, mediaOps
        return new double[]{
            tempos[0], validos > 1 ? tempos[1] : -1, validos > 2 ? tempos[2] : -1,
            media, dp, mediaOps
        };
    }

    // ─────────────────────────────── MAIN ─────────────────────────────

    public static void main(String[] args) {
        String[] nomes        = {"Bubble Sort", "Merge Sort", "Quick Sort"};
        String[] piorCaso     = {"O(n²)",       "O(n log n)", "O(n²)"};
        String[] casomedio    = {"O(n²)",       "O(n log n)", "O(n log n)"};

        System.out.println("=".repeat(80));
        System.out.println("   COMPARAÇÃO EXPERIMENTAL DE ALGORITMOS DE ORDENAÇÃO");
        System.out.println("=".repeat(80));
        System.out.println();
        System.out.println("  Algoritmos:");
        System.out.printf("    %-14s  %-22s  %-22s%n", "Nome", "Pior Caso", "Caso Médio");
        System.out.println("    " + "─".repeat(60));
        for (int i = 0; i < nomes.length; i++)
            System.out.printf("    %-14s  %-22s  %-22s%n",
                              nomes[i], piorCaso[i], casomedio[i]);
        System.out.printf("%n  Tamanhos  : %,d | %,d | %,d elementos%n",
                          SIZES[0], SIZES[1], SIZES[2]);
        System.out.printf("  Execuções : %d por algoritmo por tamanho%n", RUNS);
        System.out.printf("  Timeout   : 300 s | Semente: %d%n%n", SEED);

        // resultado[tamanho][algoritmo] = {t1, t2, t3, média, dp, ops}
        double[][][] resultados = new double[SIZES.length][nomes.length][];

        for (int si = 0; si < SIZES.length; si++) {
            int size = SIZES[si];
            System.out.println("─".repeat(72));
            System.out.printf("  VETOR COM %,d ELEMENTOS%n", size);
            System.out.println("─".repeat(72));

            // Gera um único vetor original para todos os algoritmos neste tamanho
            Random rng = new Random(SEED);
            int[] original = new int[size];
            for (int i = 0; i < size; i++) original[i] = rng.nextInt(size * 10) + 1;
            System.out.println("  Vetor aleatório gerado (mesmo para todos os algoritmos)\n");

            for (int ai = 0; ai < nomes.length; ai++) {
                System.out.printf("  [%s]%n", nomes[ai]);
                resultados[si][ai] = rodarBenchmark(nomes[ai], original);
                System.out.println();
            }
        }

        // ── Tabela resumo ──────────────────────────────────────────────
        System.out.println("=".repeat(110));
        System.out.println("  TABELA RESUMO");
        System.out.println("=".repeat(110));
        System.out.printf("%-14s %-12s %10s  %10s  %10s  %10s  %11s  %11s  %16s%n",
                          "Algoritmo", "Caso Médio", "Tamanho",
                          "T1 (s)", "T2 (s)", "T3 (s)",
                          "Média (s)", "DP (s)", "Operações");
        System.out.println("─".repeat(110));

        for (int si = 0; si < SIZES.length; si++) {
            for (int ai = 0; ai < nomes.length; ai++) {
                double[] r = resultados[si][ai];
                int size = SIZES[si];

                if (r == null || r[3] < 0) {
                    System.out.printf("%-14s %-12s %,10d  %10s  %10s  %10s  %11s  %11s  %16s%n",
                                      nomes[ai], casomedio[ai], size,
                                      "TIMEOUT","TIMEOUT","TIMEOUT",
                                      "TIMEOUT","TIMEOUT","TIMEOUT");
                } else {
                    String t1 = r[0] >= 0 ? String.format("%.6f", r[0]) : "—";
                    String t2 = r[1] >= 0 ? String.format("%.6f", r[1]) : "—";
                    String t3 = r[2] >= 0 ? String.format("%.6f", r[2]) : "—";
                    System.out.printf("%-14s %-12s %,10d  %10s  %10s  %10s  %11.6f  %11.6f  %,16.0f%n",
                                      nomes[ai], casomedio[ai], size,
                                      t1, t2, t3, r[3], r[4], r[5]);
                }
            }
        }

        System.out.println();
        System.out.println("  Copie os valores acima para a planilha.");

        try {
            GraficoOrdenacao.gerarGraficos(nomes, SIZES, resultados);
            System.out.println("  Gráficos salvos: grafico_tempo.png, grafico_operacoes.png, grafico_comparativo.png");
        } catch (Exception e) {
            System.err.println("Erro ao gerar gráficos: " + e.getMessage());
        }
    }
}
