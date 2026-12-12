package ro.agentie;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.transaction.support.TransactionTemplate;

import ro.agentie.domain.transaction.*;
import ro.agentie.infrastructure.IRezultatEntityRepository;

import java.math.BigDecimal;

class TransactionRestartPersistenceTest extends TransactionPersistenceSupport {
    @Test
    void completedTransactionIsLoadedByANewApplicationContext() {
        Integer id = sale(true);
        sign(id, BigDecimal.ZERO);
        service.finalizeazaTranzactie(id, date().plusDays(2));
        // A new persistence context and connection pool cannot reuse the original entity cache.
        try (ConfigurableApplicationContext restarted =
                     new SpringApplicationBuilder(RealEstateApplication.class)
                             .profiles("test")
                             .properties("spring.main.web-application-type=none")
                             .run()) {
            restarted
                    .getBean(TransactionTemplate.class)
                    .executeWithoutResult(
                            status -> {
                                Rezultat result =
                                        restarted
                                                .getBean(IRezultatEntityRepository.class)
                                                .getById(id);
                                assertEquals(StareRezultat.FINALIZAT, result.getStare());
                                assertEquals(
                                        StareContract.FINALIZAT, result.getContract().getStare());
                                assertEquals(1, result.getPropuneri().size());
                                assertEquals(
                                        StarePropunere.ACCEPTATA,
                                        result.getPropuneri().getFirst().getStare());
                                assertEquals(1, result.getParticipanti().size());
                                assertEquals(result, result.getContract().getRezultat());
                            });
        }
    }
}
