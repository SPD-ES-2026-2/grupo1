package br.ufg.inf.graphtransactionrisk.api.risco;

import br.ufg.inf.graphtransactionrisk.riskengine.ConsultasGrafo;
import br.ufg.inf.graphtransactionrisk.riskengine.MotorRisco;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ConfiguracaoMotorRisco {

    @Bean
    public MotorRisco motorRisco(ConsultasGrafo consultas) {
        return MotorRisco.padrao(consultas);
    }
}
