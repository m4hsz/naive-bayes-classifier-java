public class Avaliacao {
	
	// define-se o parâmetro de suavização S, recebido no construtor
	private final double S;
    public Avaliacao() {          	// por omissão, S = 0.5
        this(0.5);
    }
    public Avaliacao(double S) {	// caso contrário, S é o dado
        this.S = S;
    }
	
	// função que calcula a exatidão (accuracy) global do modelo utilizando a 
	// validação Leave-One-Out (LOO).
	// exatidão --> proporção de previsões corretas em relação ao total de exemplos.
	public double exactidaoLOO(Amostra T) {
		// obtém-se a matriz de confusão calculada via LOO
		int [][] conf = confusaoLOO(T);
		int certos = 0;
		// somam-se todos os elementos da diagonal principal da matriz de confusão,
		// uma vez que a diagonal representa os casos em que a classe prevista 
		// coincide com a real
		for (int p = 0; p < conf.length; p++)
			certos += conf[p][p];
		// e devolve-se a razão entre as previsões corretas e o número total de amostras
		return (double) certos / T.length();
	}
	
	
	// função auxiliar que procura o índice correspondente a um determinado valor 
	// de classe, dentro do vetor de classes ordenadas.
	private int posicao(int[] classes, int valor) {
		// Percorre-se sequencialmente o array dado das classes
		for (int p = 0; p < classes.length; p++)
			// se o valor na posição p coincidir com o procurado, devolve o índice p
			if (classes[p] == valor) {
				return p;
			}
		// se o ciclo terminar sem encontrar a classe, lança uma exceção a indicar o erro
        throw new IllegalArgumentException("classe desconhecida: " + valor);
	}
	
	// função que constrói a matriz de confusão utilizando o método Leave-One-Out (LOO).
	// no LOO, para cada exemplo de treino, o modelo finge que esse exemplo foi retirado 
	// do conjunto de treino para evitar sobreajuste (overfitting) ao avaliá-lo.
	public int[][] confusaoLOO(Amostra T){
		 if (T.length() < 2) {
		        throw new IllegalArgumentException("o leave-one-out precisa de pelo menos 2 tuplos");
		 }
		
		// cria-se um modelo Naive Bayes base com toda a amostra T e a suavização S
		ModeloNB M = new ModeloNB(T, S);
		int[] classes = M.classes();
		int[] dom = M.dominios();
		int n = M.n();
		int m = M.m();
		int k = classes.length;
		
		// calcula-se o número exato de tuplos (elementos) de cada classe (|T_c|)
		int[] nc = new int[k];
		for (int g = 0; g < k; g++)
			nc[g] = (int) Math.round(M.priori(classes[g])*m);
		
		// inicializa-se a matriz de confusão de tamanho k x k
		// as linhas representam a classe real
		// as colunas representam classe prevista pelo modelo
		int [][] conf = new int[k][k];
		
		// itera-se sobre cada elemento j da amostra para o processo de Leave-One-Out
		for (int j = 0; j < T.length(); j++) {
			int[] t = T.element(j);
			int real = posicao(classes, t[n]);	// índice da classe real do elemento j
			
			// guarda-se o índice da classe escolhida --> -1 pois nada foi escolhido
			int previsto = -1;
			// guarda-se a maior pontuação (log-probabilidade) -->
			// menor valor possível pois nada foi verificado
			double melhorS = Double.NEGATIVE_INFINITY;
			
			// testa-se o elemento atual contra cada uma das k classes no modelo
			for (int p = 0; p < k; p++) {
				
				//LOO
				int d;
				if (p == real) {
					// se se estiver a testar a classe real do elemento, definimos d = 1 
					// para subtraí-lo das contagens dessa classe
					d = 1;
				} else {
					// se se estiver a testar qualquer outra classe, o exemplo nunca fez
					// parte dela, logo d = 0
					d = 0;
				}
				
				// vai-se então "re-treinar" o modelo com um elemento retirado sem ter que
				// de facto o "re-treinar"
				
				// guarda-se o número ajustado de tuplos da classe p sem contar 
				// com o elemento atual
				int ncc = nc[p] - d;
				// se a classe ficar sem exemplos de treino após a remoção, ignora-se
				if (ncc == 0) {
					continue; 
				}
				
				// calcula-se a nova probabilidade a priori da classe p, em escala 
				// logarítmica (o total de elementos usados no treino passou a  m - 1)
				double s = Math.log((double) ncc/ (m-1));
				
				// percorre-se todas as n variáveis preditoras para somar os logaritmos 
				// das probabilidades condicionais
				for (int i = 0; i < n; i++) {
					// obtém-se a contagem da classe p para o valor t[i] e subtrai-se d
					// para aplicar o efeito LOO
					int cont = M.contagem(classes[p], i, t[i]) - d;
					// soma-se a nova probabilidade condicional suavizada (com o parâmetro S) 
					// em escala logarítmica
					s += Math.log((cont + S) / (ncc + S * dom[i]));
				}
				// atualiza-se a classe prevista, caso a pontuação (s) desta classe p seja 
				// a maior encontrada até agora
				// "previsto == -1" garante que se escreve sempre, pelo menos,
				// a primeira classe p testada
				if (previsto == -1 || s > melhorS) {
					previsto = p;
					melhorS = s;
					}	
			}
			// incrementa-se a respetiva posição na matriz de confusão 
			conf[real][previsto]++;
		}
		return conf;
	}
	
	// função que calcula a sensibilidade para uma dada classe c, medindo a proporção de
	// elementos reais dessa classe que foram corretamente identificados pelo modelo.
	public double sensibilidade(Amostra T, int c) {
		ModeloNB M = new ModeloNB(T, S);
		
		// obtém-se o índice correspondente ao valor da classe c
        int p = posicao(M.classes(), c);
        int[][] conf = confusaoLOO(T);
        
        // guarda-se os casos corretos para a classe p, aqueles em que a classe real
        // era c e o modelo previu a classe c
        // portanto valor na diagonal da linha p da matriz de confusão
        int reconhecidos = conf[p][p]; 
        
        int total = 0;
        // somam-se as contagens dos elementos da classe p,
        // portanto somam-se os valores na linha da classe p da matriz de confusão
        for (int q = 0; q < conf.length; q++)
        	total += conf[p][q];
        // evita-se a divisão por zero caso não existam exemplos da classe
        if (total == 0) {
        	return 0;
        } else {
        	// calcula-se a proporção
        	return (double) reconhecidos / total;
        }   
	}
	
	
}
