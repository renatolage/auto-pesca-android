# Auto Pesca 0.1 — protótipo
Código Android nativo. Motor JVM testado separadamente; detector Android e integração ainda não testados.
Build: JDK 17, Gradle 8.9, Android SDK 35, gradle :app:assembleDebug. Workflow manual. Sem execução agendada.
Uso previsto: habilitar acessibilidade, informar identificador do pacote do jogo autorizado, iniciar captura de tela inteira, abrir janela de pesca em até 15 segundos. Tela horizontal com proporção próxima de 2340:1080. Parar pela notificação ou atividade. O aplicativo interrompe se perder a janela reconhecida ou se o serviço não puder enviar o toque ao pacote escolhido. Não registra imagens nem usa rede. Latência fixa inicial de 50 ms. Painel flutuante, pausa/retomada e estatísticas de captura ainda pendentes.
O vídeo original e os dados de referência não são publicados neste commit.
