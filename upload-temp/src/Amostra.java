import java.util.ArrayList;
import java.util.Arrays;

public class Amostra {
    private final ArrayList<int[]> tuplos = new ArrayList<>(); // permite aceder a qualquer linha em tempo constante O(1)
    private int coordenadas = -1; // guarda o comprimento esperado de cada linha para garantir que a tabela é retangular
    
    // 6 métodos: add; length; element; domain; count; fiber
    
    // Adiciona um novo tuplo (uma nova linha na amostra) na amostra
    public void add(int[] t) {
        if (coordenadas == -1) { // se a amostra estiver vazia
            coordenadas = t.length;
        } else if (t.length != coordenadas) { // Para os tuplos seguintes, verifica se t.length é igual a coordenadas, cc IllegalArgumentException
            throw new IllegalArgumentException(
                "tuplo com " + t.length + " coordenadas, a amostra tem " + coordenadas
            );
        }
        tuplos.add(Arrays.copyOf(t, t.length)); // Em vez de guardar diretamente a referência do vetor t, cria e guarda uma cópia (Arrays.copyOf(t, t.length))
        // Se o código que chamou o add reutilizar e modificar o vetor t mais tarde, os dados já guardados dentro da Amostra ficam protegidos contra alterações acidentais.
    }
    // Corresponde ao parâmetro m = |T|
    public int length() {
        return tuplos.size();
    }
    // Devolve o tuplo guardado na posição (linha) i
    public int[] element(int i) {
        return tuplos.get(i);
    }
    // Calcula o número total de combinações possíveis para o conjunto de colunas indicadas em posicoes
    // multiplicando os tamanhos dos domínios individuais dessas colunas devolvendo |Di|
    public int domain(int[] posicoes) {
        int produto = 1;
        for (int p : posicoes) { // para cada coluna p, percorre os tuplos para encontrar o maior inteiro observado (max)
            int max = -1;
            for (int[] t : tuplos) {
                if (t[p] > max) {
                    max = t[p];
                }
            }
            produto *= (max + 1); // multiplica o produto acumulado por max+1
            // usar max + 1 garante que o domínio inclui todos os valores possíveis em 0 e vão até |Di|-1
        }
        return produto;
    }
    // Conta quantos tuplos da amostra satisfazem simultaneamente todas as condições pedidas: |Tx=v| para cada índice k
    public int count(int[] vars, int[] vals) {
        if (vars.length != vals.length) { // verifica que o comprimento dos valores e variaveis é igual
            throw new IllegalArgumentException("vetores de comprimentos diferentes");
        }
        int total = 0;
        for (int[] t : tuplos) { // Percorre todos os tuplos e só incrementa total se o tuplo cumprir todas as igualdades
        	// Se vars for um vetor vazio, o ciclo interno não faz verificações e o método devolve length()
            boolean serve = true;
            for (int k = 0; k < vars.length; k++) {
                if (t[vars[k]] != vals[k]) {
                    serve = false;
                    break;
                }
            }
            if (serve) {
                total++;
            }
        }
        return total;
    }
    // Cria e devolve uma nova Amostra (chamada fibra da classe c) que contém apenas os tuplos cuja classe é c
    public Amostra fiber(int c) {
        Amostra sub = new Amostra();
        for (int[] t : tuplos) { // percorremos os tuplos da amostra atual e sempre que
            if (t[t.length - 1] == c) { // a ultima coluna (t[t.length - 1]) for igual a c, adicionamos o tuplo à nova amostra
                sub.add(t); // como foi usado add, os vetores são copiados e a sub-amostra devolvida não partilha a lista interna com a original
            }
        }
        return sub;
    }
}