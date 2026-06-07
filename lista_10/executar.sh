#!/bin/bash
set -e
cd "$(dirname "$0")"

echo "Compilando..."
javac BenchmarkOrdenacao.java GraficoOrdenacao.java
echo "Compilação concluída."

echo ""
echo "=========================================="
echo " Benchmark de Algoritmos de Ordenação"
echo " Bubble Sort  | Merge Sort | Quick Sort"
echo " Tamanhos: 1.000 | 10.000 | 100.000"
echo " (Bubble n=100.000 pode demorar ~10s)"
echo "=========================================="
java BenchmarkOrdenacao

echo ""
echo "Concluído. Verifique grafico_comparativo.png na pasta lista_10."
