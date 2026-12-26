import java.io.*;
import java.util.*;

public class Ficheiro {
	
	// função que guarda o modelo num ficheiro de texto no caminho especificado.
	// escreve na codificação UTF-8 na seguinte ordem:
	//	- Identificador do formato (NB 1)
    //	- Metadados globais (m, n, delta)
    //	- Domínios das variáveis (dom)
    //	- Probabilidades a priori por classe (priori)
    //	- Contagens condicionais estritamente não nulas (cont)
	
	public static void grava(ModeloNB M, String caminho) {
		// usou-se o try-with-resources para garantir que assim que o bloco de
		// código terminar (seja com sucesso ou se ocorrer um erro), o ficheiro é
		// fechado de forma segura. O PrintWriter em cadeia com o FileOutputStream,
		// garante que se escreve o texto formatado UTF-8, no caminho dado
		try ( PrintWriter out = new PrintWriter(
				new OutputStreamWriter(new FileOutputStream(caminho), "UTF-8"))){
			
			int[] classes = M.classes();
			int[] dom = M.dominios();
			
			// escreve-se o cabeçalho e os metadados globais do modelo
			out.println("NB 1");				// formato e versão do ficheiro
			out.println("m "+ M.m());			// número total de tuplos de treino (|T|)
			out.println("n "+ M.n());			// número de variáveis
			out.println("delta "+ M.delta());	// valor da pseudo-contagem S usada
			
			// escreve-se a linha com os domínios de todas as variáveis
			StringBuilder sb = new StringBuilder("dom");
			for (int d : dom) sb.append(" ").append(d);
			out.println(sb);
			
			// para cada classe observada
			for (int c : classes) {
				// calcula-se o número absoluto de tuplos na classe c (|T_c| = priori * m)
				long num_tups_na_classe = Math.round(M.priori(c)*M.m());
				// e escreve-se "priori <c> <|T_c|>" como pedido
				out.println("priori " + c + " " + num_tups_na_classe);
			}
			
			// para cada classe observada
			for (int c : classes)
				// para cada variável na entrada
				for (int i = 0; i < M.n(); i++)
					// para cada valor no domínio
					for (int v = 0; v < dom[i]; v++) {
						// vê-se a contagem |T{x_i=v, c}|
						int num_tups_na_class_com_i_v = M.contagem(c, i, v);
						// e escreve-se apenas aquelas que forem diferentes de zero
						if (num_tups_na_class_com_i_v>0) 
							out.println("cont "+ c + " "+ i + " " + v + " " + num_tups_na_class_com_i_v);
					}
				
		} catch (IOException e) {
			// caso haja erros de entrada ou saída de dados, o programa interrompe-se 
			// e devolve a seguinte mensagem de erro
			throw new RuntimeException("Erro ao gravar o ficheiro do modelo: " + caminho, e);
		}
	}
	
	
	// função que lê um ficheiro de modelo no caminho dado e reconstrói o objeto ModeloNB que lhe
	// corresponde, sem nunca aceder ao ficheiro CSV original
	
	public static ModeloNB le(String caminho) {
		
		// inicializam-se as seguintes variáveis temporárias para guardar o que vem no cabeçalho
		int m = 0, n = 0;
		double delta = 0;
		int[] dom = null;
		
		// usa-se um TreeMap com o propósito de guardar os pares (classe, |T_c|)
		// como no ficheiro as linhas "priori" podem vir de qualquer ordem, o TreeMap garante que
		// as classe ficam logo por ordem crescente
		Map<Integer, Integer> priori = new TreeMap<>();
		// usa-se uma lista temporária para acumular as contagens condicionais lidas, enquanto se lê o ficheiro
		// linha a linha, já que ao principio, não se sabe qual o número total de classes
		List<int[]> conts = new ArrayList<>();
		
		// usou-se o try-with-resources para garantir que o ficheiro é automaticamente fechado no fim.
		// usou-se o BufferedReader pois permite guardar um bloco grande de dados num buffer (uma área de
		// memória RAM temporária), permitindo uma leitura mais rápida
		try( BufferedReader in = new BufferedReader(
				new InputStreamReader (new FileInputStream(caminho), "UTF-8"))){
			String linha;
			// lê-se o ficheiro linha a linha até se chegar ao fim
			while ((linha = in.readLine()) != null) {
				// em cada linha, procura-se o símbolo '#' (que inicia um comentário)
				// e ignora-se tudo o que vier depois
				int h = linha.indexOf("#");
				if (h >= 0) linha = linha.substring(0, h);
				// remove-se espaços em branco no início e no fim; se a linha ficar vazia, passa à próxima
				linha = linha.trim();
				if (linha.isEmpty())continue;
				
				// divide-se a linha pelos espaços para separar a palavra-chave dos valores
				String [] p = linha.split(" +");
				String tipo = p[0]; // a primeira palavra identifica o tipo de registo
				
				// identifica-se o registo e guarda-se os respetivos valores convertidos de String para número
				if (tipo.equals("m")) {
					m = Integer.parseInt(p[1]);				// Número total de tuplos para treino
				} else if (tipo.equals("n")) {
					n = Integer.parseInt(p[1]);				// Número de variáveis preditoras
				} else if (tipo.equals("delta")) {
					delta = Double.parseDouble(p[1]);		// Parâmetro de suavização S
				} else if (tipo.equals("dom")) {
					// cria-se e preenche-se o vetor com o tamanho do domínio (|D_i|) de cada variável
					dom = new int[p.length - 1];
					for (int i = 1; i < p.length; i++) dom[i - 1] = Integer.parseInt(p[i]);
				} else if (tipo.equals("priori")) {
					// lê-se a classe (c) e o número absoluto de tuplos na classe (nc = |T_c|)
				    int c  = Integer.parseInt(p[1]);
				    int nc = Integer.parseInt(p[2]);
				    priori.put(c, nc);
				} else if (tipo.equals("cont")) {
					// lê-se uma contagem condicional não nula: classe (c), variável (i), 
					// valor (v) e contagem (k)
				    int c = Integer.parseInt(p[1]);
				    int i = Integer.parseInt(p[2]);
				    int v = Integer.parseInt(p[3]);
				    int k = Integer.parseInt(p[4]);
				    conts.add(new int[] {c, i, v, k});
				}
			}
		} catch (IOException e) {
			// caso haja erros de entrada ou saída de dados, o programa interrompe-se 
			// e devolve a seguinte mensagem de erro
	        throw new RuntimeException(e);
		}
		
		// tendo todas as classes lidas, sabe-se o tamanho exato k (priori.size())
		// e prepara-se as estruturas finais para passar ao construtor do ModeloNB
		int k = priori.size();
		int[] classesLidas = new int[k];
		int[] ncLidos = new int[k];
		int[][][] contagensLidas = new int[k][n][];
		
		// define-se um índice de controlo para preencher os arrays
		// paralelamente de forma sincronizada
		int ind = 0;
		// percorre-se o TreeMap. Como é um TreeMap, as chaves (as classes) já vêm 
		// garantidamente ordenadas por ordem crescente
		for (Map.Entry<Integer, Integer> entrada : priori.entrySet()) {
			// guarda-se a classe atual (chave) no array de classes
			classesLidas[ind] = entrada.getKey();
			// guarda-se o número total de tuplos dessa classe |T_c| (valor) no array correspondente
			ncLidos[ind] = entrada.getValue();
			
			// prepara-se a matriz tridimensional para esta classe:
		    // para cada variável i do modelo, criamos um array com o tamanho exato do seu domínio (dom[i]).
		    // como os arrays em Java começam preenchidos a zeros, isto garante automaticamente 
		    // a regra de que todas as contagens omitidas no ficheiro valem 0 por defeito.
			for (int i = 0; i < n; i++) {
				contagensLidas[ind][i] = new int[dom[i]];
			}
			// avança-se para a próxima posição livre nos arrays
			ind++;
		}
		
		// preenche-se a matriz tridimensional com as contagens não nulas guardadas na lista temporária
		for (int[] c : conts) {
			// usa-se pesquisa binária no vetor ordenado classesLidas para encontrar o índice exato da classe
			int posClasse = Arrays.binarySearch(classesLidas, c[0]);
			if (posClasse >= 0) {
				// coloca-se a contagem (c[3]) na posição [índice da classe][variável][valor]
				contagensLidas[posClasse][c[1]][c[2]] = c[3];
				
			}
		}
		
		// reconstrói-se e devolve-se o objeto ModeloNB final com todos os dados alinhados
		return new ModeloNB(m, n, delta, classesLidas, dom, ncLidos, contagensLidas);	
	}		
}
