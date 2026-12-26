import javax.swing.*;
import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.io.File;
import java.util.ArrayList;
import java.util.TreeSet;
import java.awt.Font;


public class Aprende {

    public static void main(String[] args) {
    	
        SwingUtilities.invokeLater(() -> new JanelaAprende()); //inicia a interface gráfica 
    }
}


//Janela principal da aplicação Aprende 
class JanelaAprende extends JFrame {

    private File ficheiroCSV; //ficheiro CSV a ser selecionado pelo utilizador
    private Amostra amostra; //amostra construída pela classe Amostra com os tuplos lidos do CSV 
    private ModeloNB modelo; //modelo aprendido pela classe ModeloNB a partir da amostra

    JanelaAprende() {
    	
        super("Aprende - AMC"); //título apresentado na janela 

        setDefaultCloseOperation(EXIT_ON_CLOSE); //fecha a apliacação quando o utilizador fecha a janela 
        setLayout(new BorderLayout(8, 8)); //define a organização da janela com espaçamento de 8 píxeis 
        
        

        //Painel superior que contém o nome do ficheiro selecionado e o campo para escolher o parametro S
        JPanel painelTopo = new JPanel(new BorderLayout(8, 8));

        JLabel rotulo = new JLabel("Nenhum ficheiro selecionado."); //rótulo que informa qual ficheiro foi escolhido 
        painelTopo.add(rotulo, BorderLayout.NORTH); //coloca o rótulo na parte superior do painel

        JPanel painelS = new JPanel(new GridLayout(1, 2, 10, 10)); //cria uma painel com uma linha e duas colunas para o parâmetro S
        JLabel rotuloS = new JLabel("Parametro S:");
        //Campo numérico para escolher S com valor inicial 0,5; valor mínimo 0; sem máximo e o incremento das setas é 0,1
        JSpinner spinnerS = new JSpinner(new SpinnerNumberModel(0.5, 0.0, null, 0.1));
        painelS.add(rotuloS);
        painelS.add(spinnerS);

        painelTopo.add(painelS, BorderLayout.SOUTH); //adiciona o painelS abaixo do rótulo
        add(painelTopo, BorderLayout.NORTH); //adiciona o painel superior ao topo da janela 
        
        

        //Área central com os resultados
        JTextArea resultados = new JTextArea();
        resultados.setEditable(false); // faz com que o utilizador não possa editar os resultados 
        add(new JScrollPane(resultados), BorderLayout.CENTER); //permite deslocar o conteúdo quando o texto é maior que o espaço disponível
 
        resultados.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        
        
        
        //Painel inferior com os botões 
        JPanel painelBotoes = new JPanel(new GridLayout(1, 3, 10, 10)); //cria um painel com 1 linha e 3 colunas

        JButton botaoAbrir = new JButton("Abrir CSV");
        JButton botaoAprender = new JButton("Aprender");
        JButton botaoGuardar = new JButton("Guardar modelo");

        //inicialmente não é possível clicar nos botões "Aprender" e "Guardar modelo" 
        botaoAprender.setEnabled(false);
        botaoGuardar.setEnabled(false);

        painelBotoes.add(botaoAbrir);
        painelBotoes.add(botaoAprender);
        painelBotoes.add(botaoGuardar);

        add(painelBotoes, BorderLayout.SOUTH); //coloca os botões na parte inferior da janela 

        
        
        //Código executado quando o utilizador clica no botão "Abrir CSV"
        botaoAbrir.addActionListener(e -> {
            
        	JFileChooser seletor = new JFileChooser(); //cria um seletor que permite selecionar ficheiros do computador 

            int resposta = seletor.showOpenDialog(this); //abre uma janela de seleção de ficheiros e guarda a resposta 


            if (resposta == JFileChooser.APPROVE_OPTION) {//só continua se o utilizador confirmar a escolha do ficheiro 
            	
                File escolhido = seletor.getSelectedFile(); //obtém o ficheiro selecionado 

                try {
                	//o LeitorCSv lê o ficheiro e guarda cada observação num vetor de inteiros 
                	ArrayList<int[]> dados = LeitorCSV.le(escolhido.getAbsolutePath());
                	
                	//verifica se o CSV contém observações
                	if (dados.isEmpty()) {
                	    throw new IllegalArgumentException("O ficheiro CSV está vazio.");
                	}

                	Amostra novaAmostra = new Amostra(); //cria uma nova amostra

                	for (int[] tuplo : dados) {novaAmostra.add(tuplo);} //percorre os vetores lidos e acresecenta cada observação à amostra

                	amostra = novaAmostra; //guarda a amostra para ser utilizada no botão Aprender 
                	modelo = null; //apaga a referência ao modelo anterior 

                	ficheiroCSV = escolhido; //guarda a referência ao CSV selecionado para poder utilizá-la nos outros botões 

                	int m = amostra.length(); //número total de observações da amostra
                	int n = amostra.element(0).length - 1; //número de variáveis (exclui a última colun que corresponde à classe)

                	TreeSet<Integer> classes = new TreeSet<>(); //cria um conjunto que guarda as classes distintas por ordem crescente 

                	for (int i = 0; i < m; i++) {classes.add(amostra.element(i)[n]);} //percorre as observações e guarda as classes distintas

                	rotulo.setText("Ficheiro selecionado: " + ficheiroCSV.getName()); //atualiza o rótulo com o nome do ficheiro selecionado

                	//Apresenta no ecrã um resumo inicial dos dados lidos 
                	resultados.setText(
                	    "Ficheiro: " + ficheiroCSV.getName() + "\n" +
                	    "Numero de tuplos: " + m + "\n" +
                	    "Numero de variaveis: " + n + "\n" +
                	    "Classes observadas: " + classes
                	);

                	botaoAprender.setEnabled(true); //ativa o botão Aprender
                	botaoGuardar.setEnabled(false); //desativa o bot

                } 
                // se ocorrer um erro, apresenta uma mensagem numa janela 
                catch (Exception ex) {
                    JOptionPane.showMessageDialog(this,
                        "Erro ao ler o ficheiro:\n" + ex.getMessage(),
                        "Erro",
                        JOptionPane.ERROR_MESSAGE); 
                }
            }
        });

        
        
      //Código executado quando o utilizador clica no botão "Aprender"        
        botaoAprender.addActionListener(e -> {

            try {
                double S = ((Number) spinnerS.getValue()).doubleValue(); //obtém o parâmetro S escolhido no JSpinner e converte-o para double

                modelo = new ModeloNB(amostra, S); // cria e aprende um modelo Naive Bayes a partir da amostra e do parâmetro S 

                StringBuilder texto = new StringBuilder(); // cria um stringbuilder para construir o texto dos resultados 

                texto.append("Modelo aprendido com sucesso!\n\n");

                //apresenta o número de tuplos, o número de variáveis 
                texto.append("Numero de tuplos: ").append(modelo.m()).append("\n");
                texto.append("Numero de variaveis: ").append(modelo.n()).append("\n");
                texto.append("Parametro S: ").append(S).append("\n\n");

                //percorre todas as classes do modelo por ordem cresecente e apresenta o número de tuplos de cada uma
                texto.append("Classes:\n");
                for (int c : modelo.classes()) {
                    texto.append("Classe ").append(c)
                         .append(": ")
                         .append(amostra.fiber(c).length())
                         .append(" tuplos\n");
                }

                texto.append("\nDominios das variaveis:\n");
                int[] dominios = modelo.dominios(); // obtém um vetor com o tamanho dos domínios de todas as variáveis
                for (int i = 0; i < dominios.length; i++) {
                    texto.append("X").append(i + 1)
                         .append(": ")
                         .append(dominios[i])
                         .append(" valores\n");} //apresenta o tamanho do domínico de cada variável

                //AVALIAÇÃO LOO
                Avaliacao avaliacao = new Avaliacao(S); //cria a avaliação com o mesmo S usado na aprendizagem 

                double exactidao = avaliacao.exactidaoLOO(amostra); //calcula a exatidão através de LOO
                int[][] matriz = avaliacao.confusaoLOO(amostra);//calcula a matriz de confusão através de LOO

                int[] classesLOO = modelo.classes(); //classes do modelo, organziadas por ordem crescente

                //EXACTIDÃO
                texto.append("\n AVALIAÇÃO LOO \n");
                texto.append("Exatidao LOO: ")
                	.append(String.format("%.3f", exactidao))
                	.append("\n");


                //MATRIZ DE CONFUSÃO
                texto.append("\nMatriz de confusao [real][previsto]:\n");
                texto.append(String.format("%-18s", "Real / Prevista")); 
                
                //escreve no topo de cada coluna as classes previstas 
                for (int c : classesLOO) {texto.append(String.format("%10d", c));}
                
                texto.append("\n");

                //percorre as linhas da matriz(classes reais) e as colunas(classes previstas)
                for (int i = 0; i < classesLOO.length; i++) {

                    texto.append(String.format("%-18s", "Classe " + classesLOO[i]));

                    for (int j = 0; j < classesLOO.length; j++) {
                        texto.append(String.format("%10d", matriz[i][j]));}

                    texto.append("\n");}


                //SENSIBILIDADE POR CLASSE
                texto.append("\nSensibilidade por classe:\n");

                //percorre todas as classes e calcula a sensibilidade de cada uma
                for (int c : classesLOO) {
                    double sensibilidade = avaliacao.sensibilidade(amostra, c);
                    texto.append("Classe ").append(c)
                    	.append(": ")
                    	.append(String.format("%.3f", sensibilidade))
                    	.append("\n");}


                //COMPARAÇÃO COM A MAIORITÁRIA

                //percorre todas as classes para descobrir qual tem mais tuplos
                int classeMaioritaria = classesLOO[0];
                int maiorContagem = 0;
                for (int c : classesLOO) {

                    int quantidade = amostra.fiber(c).length();

                    if (quantidade > maiorContagem) {
                        maiorContagem = quantidade;
                        classeMaioritaria = c;}}

                //calcula a proporção dos tuplos pertencentes à classe maioritária
                double exactidaoMaioritaria = (double) maiorContagem / amostra.length();

                //apresenta a classe maioritária e a respetiva exatidão
                texto.append("\nClassificador da classe maioritaria:\n");
                texto.append("Classe maioritaria: ")
                     .append(classeMaioritaria).append("\n");
                texto.append("Exatidao da maioritaria: ")
                	.append(String.format("%.3f", exactidaoMaioritaria))
                	.append("\n");

                //compara a exatidão LOO com a da maioritária
                texto.append("Diferenca LOO - maioritaria: ")
                	.append(String.format("%.3f", exactidao - exactidaoMaioritaria))
                	.append("\n");
                
                
                resultados.setText(texto.toString()); //apresenta na área de resultados o texto construído 

                botaoGuardar.setEnabled(true); //ativa o botão Guardar 

            } catch (Exception ex) {
            	//se ocorrer um erro, torna o modelo null e impede a sua gravação 
                modelo = null;
                botaoGuardar.setEnabled(false);
                
                //apresenta uma mensagem de erro 
                JOptionPane.showMessageDialog(
                    this,
                    "Erro ao aprender o modelo:\n" + ex.getMessage(),
                    "Erro",
                    JOptionPane.ERROR_MESSAGE
                );
            }
        });
        
        
        
        //Código executado quando o utilizador clica no botão "Guardar modelo"
		botaoGuardar.addActionListener(e -> {
		
		    //abre uma janela para escolher onde guardar o modelo
		    JFileChooser seletor = new JFileChooser();
		    seletor.setSelectedFile(new File("modelo.nb"));
		
		    int resposta = seletor.showSaveDialog(this);
		
		    if (resposta == JFileChooser.APPROVE_OPTION) {
		
		        File destino = seletor.getSelectedFile();
		
		        try {
		            
		            Ficheiro.grava(modelo, destino.getAbsolutePath());
		
		            JOptionPane.showMessageDialog(this,
		                "Modelo guardado com sucesso!");
		
		        } catch (Exception ex) {
		
		            JOptionPane.showMessageDialog(this,
		                "Erro ao guardar o modelo: " + ex.getMessage());
		        }
		    }
		});
        
        setSize(600, 800);
        setLocationRelativeTo(null);
        setVisible(true);
    }
    
}

