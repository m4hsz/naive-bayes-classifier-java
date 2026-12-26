// guarda as estatísticas extraídas dos dados de treino e aplica as fórmulas de probabilidade do classificador de Bayes ingénuo
import java.util.Arrays;
import java.util.TreeSet;

public class ModeloNB {
	// Atributos internos:
    private final int m; // Número total de tuplos de treino (|T|)
    private final int n; // Número de variáveis de entrada
    private final double S; // Pseudo-contagem (por convenção dos slides:0.5, mas pode ser 0,1)
    private final int[] classes; // Vetor com os valores distintos das classes observadas, ordenados por ordem crescente (ex.:{0,1,2}
    private final int[] dominios; // Vetor de tamanho n onde dominios[i] guarda |Di| (o número de valores possíveis da variável i)
    private final int[] nc; // Vetor de tamanho igual ao número de classes onde nc[indxC] guarda |Tc| (quantos tuplos pertencem à classe que está na posição idxC do vetor classes)
    private final int[][][] contagens; // Matriz tridimensional que guarda |Txi=v,x|
    // 1.Indexou-se indxC em vez de c porque se um ficheiro tiver classes {2, 5}, indexar pelo índice 0 e 1 
    // usa apenas 2 posições de memória em vez de criar posições vazias até ao 5.
    // 2.A matriz é irregular na última dimensão porque cada variável i pode ter um 
    //domínio $\vert{}D_i\vert{}$ diferente (ex: a variável 0 tem 5 valores e a variável 1 tem 2 valores), 
    // logo contagens[idxC][i] é criado com o tamanho exato dominios[i]

    // Construtor 1 : aprende o modelo a partir da amostra T com S
    public ModeloNB(Amostra T, double S) {
        if (T == null || T.length() == 0) { // Caso a amostra esteja vazia ou nula
            throw new IllegalArgumentException("A amostra não pode estar vazia.");
        }

        this.m = T.length();
        this.n = T.element(0).length - 1; // retira a última coluna, que é a classe (n é só suposto representar o número de variáveis)
        this.S = S;

        // Calcula os domínimos |Di|
        this.dominios = new int[n];
        for (int i = 0; i < n; i++) { // Preenchemos cada |Di|
            this.dominios[i] = T.domain(new int[]{i});
        }

        // Descobrir as classes observadas e ordená-las por ordem crescente
        TreeSet<Integer> conjuntoClasses = new TreeSet<>();
        for (int k = 0; k < m; k++) {
            conjuntoClasses.add(T.element(k)[n]); // Percorre a última coluna (T.element(k)[n]) de todos os tuplos e insere cada classe num TreeSet
            // Num TreeSet porque assim remove classes repetidas e mantém ordem (cumrprindo o requesito de mandar ordem crescente)
        }
        // Passamos os elementos do TreeSet para um vetor
        this.classes = new int[conjuntoClasses.size()]; // vetor vazio
        int pos = 0;
        for (int c : conjuntoClasses) {
            this.classes[pos++] = c;
        }

        // Criar as tabelas nc e contagens

        this.nc = new int[classes.length]; // Cria o vetor com uma posição por classe para guardar |Tc| (quantos tuplos há de cada classe)
        this.contagens = new int[classes.length][n][]; // Cria a matriz tridimensional, deixando a 3.ª dimensão por definir (pois cada variável i tem o seu próprio domínio |D_i|)
        // Estes dois ciclos percorrem todas as combinações (classe, variável) e criam a 3.ª dimensão com o tamanho dominios[i] para contar cada valor v (inicializada a 0)
        for (int idxC = 0; idxC < classes.length; idxC++) {
            for (int i = 0; i < n; i++) {
                this.contagens[idxC][i] = new int[dominios[i]];
            }
        }

        // 4. Percorrer a amostra uma única vez para preencher |T_c| e |T_{x_i=v, c}|
        for (int k = 0; k < m; k++) {
            int[] t = T.element(k); // Lê o tuplo k sem alterar a Amostra
            int idxC = indiceClasse(t[n]); // Olha para t[n] (a classe ) e traduz esse valor para a sua posição no array classes
            nc[idxC]++; // como esse tuplo pertence à classe n e incrementa 
            for (int i = 0; i < n; i++) { // Para cada uma das n variáveis do tuplo
            	// se i<n regista que viu mais um caso da classe n com X0=t[n]
                contagens[idxC][i][t[i]]++;
            }
        }
        //Custo Tempo O(n*m) porque o ciclo exterior vai até m e o interior até n
    }

    // Construtor 2 (auxiliar para Ficheiro.le): serve para reconstruir o ModeloNB a partir do ficheiro modelo.nb sem ter acesso aos dados (.CSV)
    // Apesar de ser mencionado: "As linhas de cabeçalho aparecem uma vez, nesta ordem; as linhas priori e cont podem vir em qualquer ordem.", isto não poderá ser feito porque
    // as classes() têm que ser ordenadas por ordem crescente e se ordenássemos apenas o vetor classes sem trocar também as posições em nc e contagens as contagens iriam estar todas trocadas (entre as classes)
    public ModeloNB(int m, int n, double S, int[] classesLidas, int[] dominiosLidos,
                    int[] ncLidos, int[][][] contagensLidas) {
        this.m = m;
        this.n = n;
        this.S = S;
        this.dominios = Arrays.copyOf(dominiosLidos, n); // copiar os domínios

        // Garante que classes fica ordenado por ordem crescente, mantendo nc e contagens respetivos à classe correta
        int k = classesLidas.length;
        this.classes = Arrays.copyOf(classesLidas, k);
        Arrays.sort(this.classes);

     // Criar tabelas alinhadas com o vetor 'classes' já ordenado por ordem crescente
        this.nc = new int[k];
        this.contagens = new int[k][n][];

        // Percorre TODAS as k classes pela ordem em que foram lidas do ficheiro
        for (int idxOrig = 0; idxOrig < k; idxOrig++) {
            // Descobre em que posição (índice) esta classe ficou depois de ordenarmos 'this.classes'
            int idxOrdenado = indiceClasse(classesLidas[idxOrig]);

            // Coloca o total de tuplos dessa classe (|T_c|) na nova posição ordenada
            this.nc[idxOrdenado] = ncLidos[idxOrig];

            // Para essa mesma classe, percorre todas as n variáveis (0 a n-1)
            for (int i = 0; i < n; i++) {
                // Copia o vetor de contagens da variável i (de tamanho |D_i|) para a nova posição ordenada
                this.contagens[idxOrdenado][i] = Arrays.copyOf(
                    contagensLidas[idxOrig][i], dominios[i]);
            }
        }
    }

 // Procura a posição (índice 0..k-1) onde a classe 'c' está guardada no vetor 'classes'.
    // Como 'classes' está sempre ordenado por ordem crescente, a pesquisa binária funciona em O(log k)
    // e devolve um número negativo caso a classe 'c' não exista no modelo.
    private int indiceClasse(int c) {
        return Arrays.binarySearch(classes, c);
    }

    // Calcula o logaritmo da probabilidade a posteriori não normalizada dos slides:
    // log Pr(C=c) + soma_{i=0}^{n-1} log Pr(X_i=x[i] | C=c)
    public double logPosterior(int[] x, int c) {
        int idxC = indiceClasse(c);
        // Se a classe 'c' não existe ou não tem tuplos (|T_c| == 0), a probabilidade é 0 -> log(0) = -Infinity
        if (idxC < 0 || nc[idxC] == 0) {
            return Double.NEGATIVE_INFINITY;
        }

        // Começa com log Pr(C=c) = log(|T_c| / m). O cast (double) evita a divisão inteira em Java
        double soma = Math.log((double) nc[idxC] / m);

        // Percorre todas as n variáveis do tuplo x
        for (int i = 0; i < n; i++) {
            int v = x[i];
            // Se 'v' for um valor inédito fora do domínio observado [0, |D_i|-1], assume contagem 0
            // em vez de rebentar com ArrayIndexOutOfBoundsException (Verificação 6)
            int countVal = (v >= 0 && v < dominios[i]) ? contagens[idxC][i][v] : 0;

            // Fórmula com suavização S: Pr(X_i=v | C=c) = (|T_{x_i=v, c}| + S) / (|T_c| + S * |D_i|)
            double probCond = (countVal + S) / (nc[idxC] + S * dominios[i]);

            // Soma o logaritmo da probabilidade condicionada (transforma produtos pequenos em somas)
            soma += Math.log(probCond);
        }
        return soma; // Devolve a soma sem normalizar
    }

    // Classifica um novo tuplo x escolhendo a classe c que maximiza logPosterior(x, c) (regra argmax)
    public int classifica(int[] x) {
        // Assume inicialmente a primeira classe do vetor (que é a de menor valor numérico, pois 'classes' está ordenado)
        int melhorClasse = classes[0];
        double melhorScore = logPosterior(x, classes[0]);

        // Testa as restantes classes por ordem crescente
        for (int idxC = 1; idxC < classes.length; idxC++) {
            double score = logPosterior(x, classes[idxC]);
            // Usa '>' estrito (e não '>='): em caso de empate, mantém a classe anterior (a menor).
            // Também garante que, se S=0 e todas as classes derem -Infinity, devolve classes[0].
            if (score > melhorScore) {
                melhorScore = score;
                melhorClasse = classes[idxC];
            }
        }
        return melhorClasse;
    }

    // Devolve o número total de tuplos de treino (m = |T|)
    public int m() {
        return m;
    }

    // Devolve o número de variáveis de entrada (n)
    public int n() {
        return n;
    }

    // Devolve uma cópia do vetor de classes (ordenadas por ordem crescente) para proteger o array interno
    public int[] classes() {
        return Arrays.copyOf(classes, classes.length);
    }

    // Devolve uma cópia do vetor de domínios (|D_0|, ..., |D_{n-1}|) para proteger o array interno
    public int[] dominios() {
        return Arrays.copyOf(dominios, dominios.length);
    }

    // Devolve a probabilidade a priori empírica Pr(C=c) = |T_c| / m (ou 0.0 se a classe não existir)
    public double priori(int c) {
        int idxC = indiceClasse(c);
        if (idxC < 0) {
            return 0.0;
        }
        return (double) nc[idxC] / m;
    }

    // Devolve a contagem bruta |T_{x_i=v, c}| observada no treino (sem a pseudo-contagem S).
    // Se a classe, variável ou valor estiverem fora dos limites observados, devolve 0.
    public int contagem(int c, int i, int v) {
        int idxC = indiceClasse(c);
        if (idxC < 0 || i < 0 || i >= n || v < 0 || v >= dominios[i]) {
            return 0;
        }
        return contagens[idxC][i][v];
    }
    // Devolve o parâmetro de suavização S
    public double delta() {
        return S;
    }
}