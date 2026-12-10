package br.ufg.inf.graphtransactionrisk.desktop;

import br.ufg.inf.graphtransactionrisk.desktop.controlador.PrincipalControlador;
import br.ufg.inf.graphtransactionrisk.desktop.infra.ConfiguracaoApi;
import br.ufg.inf.graphtransactionrisk.desktop.infra.ConfiguracaoBanco;
import br.ufg.inf.graphtransactionrisk.desktop.infra.FabricaPersistencia;
import br.ufg.inf.graphtransactionrisk.desktop.infra.ConfiguracaoRedis;
import br.ufg.inf.graphtransactionrisk.desktop.infra.PublicadorEventosRedis;
import br.ufg.inf.graphtransactionrisk.desktop.investigacao.ClienteInvestigacao;
import jakarta.persistence.EntityManagerFactory;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class App extends Application {

    private EntityManagerFactory fabrica;
    private PublicadorEventosRedis publicador;

    @Override
    public void start(Stage palco) throws Exception {
        fabrica = FabricaPersistencia.criar(ConfiguracaoBanco.carregar());
        publicador = new PublicadorEventosRedis(ConfiguracaoRedis.carregar().uri());
        FXMLLoader loader = new FXMLLoader(App.class.getResource("/fxml/principal.fxml"));
        Scene cena = new Scene(loader.load(), 980, 620);
        PrincipalControlador principal = loader.getController();
        principal.inicializar(fabrica, publicador,
                new ClienteInvestigacao(ConfiguracaoApi.carregar().urlBase()));
        palco.setTitle("Backoffice - Risco de Transações");
        palco.setScene(cena);
        palco.show();
    }

    @Override
    public void stop() {
        if (publicador != null) {
            publicador.close();
        }
        if (fabrica != null) {
            fabrica.close();
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
