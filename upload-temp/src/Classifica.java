
import javax.swing.*;
import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.io.File;
import java.util.Arrays;

public class Classifica {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new JanelaClassifica());
    }
}

//Janela principal da aplicação Classifica 
class JanelaClassifica extends JFrame {

    private File ficheiroModelo; //ficheiro.nb selecionado pelo utilizador
    private ModeloNB modelo; //guarda o modelo carregado do ficheiro .nb

    private final JPanel grelha = new JPanel(new GridLayout(0, 2, 8, 6)); //painel que organiza os campos das variáveis em duas colunas 
    private JSpinner[] campos; //vetor com um campo numérico para cada variável

    private final JTextArea resultados = new JTextArea(4, 20); //área onde aparecem os resultados da classificação

    JanelaClassifica() {

        super("Classifica - AMC"); //título apresentado na janela 

        setDefaultCloseOperation(EXIT_ON_CLOSE); //fecha a apliacação quando o utilizador fecha a janela 
        setLayout(new BorderLayout(8, 8)); 

        
        
        //Painel superior com o nome do modelo selecionado
        JLabel rotulo = new JLabel("Nenhum modelo selecionado.");
        add(rotulo, BorderLayout.NORTH);

        
        
        //Painel inferior com os botões
        JPanel painelBotoes = new JPanel(new GridLayout(1, 2, 8, 6));

        JButton botaoAbrir = new JButton("Abrir modelo");
        JButton botaoClassificar = new JButton("Classificar");
        
        botaoClassificar.setEnabled(false); //só permite classificar depois de abrir um modelo
        
        painelBotoes.add(botaoAbrir);
        painelBotoes.add(botaoClassificar);

        add(painelBotoes, BorderLayout.SOUTH);

        

        // Painel central com os campos das variáveis e a área de resultados 
        JPanel painelCentral = new JPanel(new BorderLayout(8, 8));

        painelCentral.add(new JScrollPane(grelha), BorderLayout.CENTER); 

        resultados.setEditable(false); //impede o utilizador de editar os resultados

        painelCentral.add(new JScrollPane(resultados), BorderLayout.SOUTH);

        add(painelCentral, BorderLayout.CENTER);


		
        //Código executado quando o utilizador clica no botão "Abrir modelo"
		botaoAbrir.addActionListener(e -> {
		
		    JFileChooser seletor = new JFileChooser(); //cria um seletor que permite selecionar ficheiros do computador
		
		    int resposta = seletor.showOpenDialog(this); //abre a janela de seleção de ficheiros e guarda a resposta

		    if (resposta == JFileChooser.APPROVE_OPTION) {//só continua se o utilizador confirmar a escolha do ficheiro 
		
		        File escolhido = seletor.getSelectedFile(); //obtém o ficheiro selecionado 
		
		        try {
		
		            modelo = Ficheiro.le(escolhido.getAbsolutePath()); //lê o ficheiro.nb e reconstrói o modelo através da classe ficheiro
		
		            ficheiroModelo = escolhido; //guarda a referência ao ficheiro selecionado
		
		            criarCampos(modelo.dominios()); //cria os campos das variáveis de acordo com os domínios do modelo
		
		            rotulo.setText("Modelo selecionado: " +
		                           ficheiroModelo.getName());
		
		            resultados.setText(""); //elimina os resultados anteriores
		
		            botaoClassificar.setEnabled(true); //ativa o botão classificar
		
		        } catch (Exception ex) {
                    //apresenta uma mensagem de erro caso não seja possível abrir o modelo
		            JOptionPane.showMessageDialog(this,
		                "Erro ao abrir o modelo:\n" + ex.getMessage(),
		                "Erro",
		                JOptionPane.ERROR_MESSAGE);
		        }
		    }
		});

		//Código executado quando o utilizador clica no botão "Classificar
		botaoClassificar.addActionListener(e -> {
	
		    int[] x = new int[campos.length]; //vetor que guarda os valores introduzidos pelo utilizador
		
            //percorre os campos e guarda os respetivos valores no vetor x
		    for (int i = 0; i < campos.length; i++) {x[i] = (Integer) campos[i].getValue();}
		
		    int classePrevista = modelo.classifica(x); //obtém a classe prevista pelo modelo
		
		    int[] classes = modelo.classes(); //obtém todas as classes do modelo
		
		    double[] pontuacoes = new double[classes.length]; //guarda os logPosterior de cada classe
            double[] probabilidades = new double[classes.length]; //guarda as probabilidades normalizadas
		
		    double maximo = Double.NEGATIVE_INFINITY; //guarda a maior pontuação logarítmica

		  //calcula as pontuações logarítmicas de todas as classes
		    for (int i = 0; i < classes.length; i++) {
		
		        pontuacoes[i] = modelo.logPosterior(x, classes[i]);
		
		        if (pontuacoes[i] > maximo) {maximo = pontuacoes[i];}  //atualiza a maior pontuação encontrada
		    }

            //verifica se todas as pontuações são -Infinity
		    if (maximo == Double.NEGATIVE_INFINITY) {
		
		        resultados.setText(
		            "Vetor introduzido: " + Arrays.toString(x) +
		            "\nClasse prevista: " + classePrevista +
		            "\nProbabilidades não definidas para esta observação."
		        );
		        return; //termina sem tentar normalizar as probabilidades
		    }
		    
		  //converte as pontuações logarítmicas em valores positivos
		    double soma = 0;
		    for (int i = 0; i < classes.length; i++) {
		
		    	probabilidades[i] = Math.exp(pontuacoes[i] - maximo); //subtrai o máximo para evitar problemas numéricos
                soma += probabilidades[i]; //acumula os valores para a normalização
		    }
		
		  //normaliza as probabilidades para que a soma seja 1
		    for (int i = 0; i < classes.length; i++) {
		        probabilidades[i] /= soma;
		    }
		
		    mostrarClassificacao(x, classePrevista, classes, probabilidades); //apresenta os resultados da classificação
		});



        setSize(600, 800);
        setLocationRelativeTo(null);
        setVisible(true);
    }


    // Cria os campos para introduzir os valores de cada variavel
    private void criarCampos(int[] dom) {

    	grelha.removeAll(); //remove os campos do modelo anteriormente carregado

        int n = dom.length; //número de variáveis do modelo
        campos = new JSpinner[n]; //cria um vetor com um campo por variável

        //percorre as variáveis e cria os respetivos campos numéricos
        for (int i = 0; i < n; i++) {

            campos[i] = new JSpinner(new SpinnerNumberModel(0, 0, dom[i] - 1, 1));

            grelha.add(new JLabel("X" + (i + 1))); //acrescenta o nome da variável
            grelha.add(campos[i]); //acrescenta o campo para introduzir o valor
        }

        grelha.revalidate(); //atualiza a organização do painel
        grelha.repaint(); //atualiza a apresentação dos campos
    }


    // Apresenta a classe prevista e as probabilidades das classes
    private void mostrarClassificacao(
            int[] x, int classePrevista,
            int[] classes, double[] probabilidades) {

        String texto = "Vetor introduzido: " + Arrays.toString(x) + "\n"; //apresenta os valores introduzidos

        texto += "Classe prevista: " + classePrevista + "\n\n";

        for (int i = 0; i < classes.length; i++) { //percorre as classes e acrescenta as probabilidades com quatro casas decimais

            texto += "Probabilidade da classe " + classes[i] + ": " +
                     String.format("%.4f", probabilidades[i]) + "\n";
        }

        resultados.setText(texto); //apresenta o texto construído na área de resultados
    }
}
