package br.ufg.inf.graphtransactionrisk.desktop.controlador;

import java.util.List;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.TableView;

abstract class CrudControlador<T> {

    @FXML
    protected TableView<T> tabela;

    protected T selecionado;

    @FXML
    void initialize() {
        configurarColunas();
        tabela.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tabela.getSelectionModel().selectedItemProperty().addListener((obs, antigo, novo) -> {
            if (!permiteEdicao()) {
                return;
            }
            selecionado = novo;
            preencher(novo);
        });
    }

    public void recarregar() {
        T anterior = selecionado;
        executar(() -> {
            recarregarOpcoes();
            tabela.setItems(FXCollections.observableArrayList(carregar()));
            if (anterior != null) {
                tabela.getItems().stream().filter(item -> mesmo(item, anterior)).findFirst()
                        .ifPresent(item -> tabela.getSelectionModel().select(item));
            }
        });
    }

    @FXML
    void novo() {
        tabela.getSelectionModel().clearSelection();
        selecionado = null;
        preencher(null);
    }

    @FXML
    void salvar() {
        executar(() -> {
            T alvo = selecionado;
            T lido = lerFormulario(alvo);
            if (alvo == null) {
                criar(lido);
            } else {
                atualizar(lido);
            }
            selecionado = null;
            recarregar();
            preencher(null);
        });
    }

    @FXML
    void excluir() {
        if (selecionado == null) {
            alerta(Alert.AlertType.INFORMATION, "Selecione um registro na tabela para excluir.");
            return;
        }
        Alert confirmacao = new Alert(Alert.AlertType.CONFIRMATION, "Excluir o registro selecionado?",
                ButtonType.YES, ButtonType.NO);
        confirmacao.setHeaderText(null);
        if (confirmacao.showAndWait().orElse(ButtonType.NO) != ButtonType.YES) {
            return;
        }
        executar(() -> {
            remover(selecionado);
            selecionado = null;
            recarregar();
            preencher(null);
        });
    }

    protected void executar(Runnable acao) {
        try {
            acao.run();
        } catch (IllegalArgumentException e) {
            alerta(Alert.AlertType.WARNING, e.getMessage());
        } catch (RuntimeException e) {
            Throwable causa = e;
            while (causa.getCause() != null) {
                causa = causa.getCause();
            }
            alerta(Alert.AlertType.ERROR, "Operação não concluída: " + causa.getMessage());
        }
    }

    protected static void alerta(Alert.AlertType tipo, String mensagem) {
        Alert alerta = new Alert(tipo, mensagem);
        alerta.setHeaderText(null);
        alerta.showAndWait();
    }

    protected static String obrigatorio(String valor, String campo) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException("Preencha o campo \"" + campo + "\".");
        }
        return valor.strip();
    }

    protected static <V> V obrigatorio(V valor, String campo) {
        if (valor == null) {
            throw new IllegalArgumentException("Selecione o campo \"" + campo + "\".");
        }
        return valor;
    }

    protected void recarregarOpcoes() {
    }

    protected boolean permiteEdicao() {
        return true;
    }

    protected abstract void configurarColunas();

    protected abstract List<T> carregar();

    protected abstract void preencher(T entidade);

    protected abstract T lerFormulario(T existente);

    protected abstract void criar(T entidade);

    protected abstract void atualizar(T entidade);

    protected abstract void remover(T entidade);

    protected abstract boolean mesmo(T a, T b);
}
