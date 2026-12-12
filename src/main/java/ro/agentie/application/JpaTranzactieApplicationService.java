package ro.agentie.application;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ro.agentie.infrastructure.*;

/**
 * PostgreSQL implementation of the complete transaction workflow. The base service supplies
 * business orchestration; this bean selects JPA repositories.
 */
@Service
@Profile("!memory")
@Transactional
public class JpaTranzactieApplicationService extends TranzactieApplicationService {
    public JpaTranzactieApplicationService(
            IRezultatEntityRepository rezultate,
            IInteresEntityRepository interese,
            IAgentEntityRepository agenti,
            IRealEstateEntityFactory factory,
            ApplicationEventPublisher events) {
        super(rezultate, interese, agenti, factory, events);
    }
}
