// Fonte: LeitorCSV.java fornecido no Laboratório 4 de AMC 2026/27: usado sem alterações
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class LeitorCSV {

    /** Le o ficheiro e devolve a amostra: uma lista de tuplos de inteiros. */
    public static ArrayList<int[]> le(String caminho) {
        List<String> linhas;
        try {
            linhas = Files.readAllLines(Path.of(caminho), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalArgumentException("nao consegui ler o ficheiro: " + caminho, e);
        }

        ArrayList<int[]> amostra = new ArrayList<>();
        int coordenadas = -1;                    // comprimento que todos tem de ter

        for (int numero = 0; numero < linhas.size(); numero++) {
            // strip tira espacos, tabs e os \r das linhas gravadas em Windows
            String linha = linhas.get(numero).strip();
            if (linha.isEmpty()) continue;       // linhas vazias nao contam

            String[] campos = linha.split(",");
            int[] tuplo = new int[campos.length];
            for (int k = 0; k < campos.length; k++) {
                try {
                    tuplo[k] = Integer.parseInt(campos[k].strip());
                } catch (NumberFormatException e) {
                    throw new IllegalArgumentException("linha " + (numero + 1) +
                            ": \"" + campos[k] + "\" nao e' um inteiro");
                }
            }

            if (coordenadas == -1) coordenadas = tuplo.length;
            else if (tuplo.length != coordenadas)
                throw new IllegalArgumentException("linha " + (numero + 1) + ": tem " +
                        tuplo.length + " coordenadas, mas as linhas anteriores tinham " +
                        coordenadas);

            amostra.add(tuplo);
        }

        if (amostra.isEmpty())
            throw new IllegalArgumentException("o ficheiro nao tem nenhum tuplo: " + caminho);
        return amostra;
    }

    /** Imprime a forma da amostra (serve para conferir a tabela do enunciado). */
    public static void imprimeForma(String caminho) {
        ArrayList<int[]> amostra = le(caminho);
        System.out.printf("%-30s %7d tuplos de %2d inteiros%n",
                caminho, amostra.size(), amostra.get(0).length);
    }

    public static void main(String[] args) {
        if (args.length == 0) {
            System.out.println("uso: java LeitorCSV <ficheiro.csv> [mais ficheiros...]");
            return;
        }
        for (String caminho : args) imprimeForma(caminho);
    }
}