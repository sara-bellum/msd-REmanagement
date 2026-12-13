package ro.agentie.application;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ro.agentie.domain.shared.RegulaBusinessException;
import ro.agentie.infrastructure.*;
import ro.agentie.infrastructure.jpa.OfertaJpaRepository;

import java.time.LocalDate;

/**
 * PostgreSQL implementation of the complete transaction workflow. The base service supplies
 * business orchestration; this bean selects JPA repositories.
 */
@Service
@Profile("!memory")
@Transactional
public class JpaTranzactieApplicationService extends TranzactieApplicationService {
    private final OfertaJpaRepository listings;

    public JpaTranzactieApplicationService(
            IRezultatEntityRepository rezultate,
            IInteresEntityRepository interese,
            IAgentEntityRepository agenti,
            IRealEstateEntityFactory factory,
            ApplicationEventPublisher events,
            OfertaJpaRepository listings) {
        super(rezultate, interese, agenti, factory, events);
        this.listings = listings;
    }

    @Override
    public Integer initiazaTranzactie(Integer interesId, Integer agentId, LocalDate data) {
        listings.lockListingForInterest(interesId)
                .orElseThrow(() -> new RegulaBusinessException("Interes inexistent: " + interesId));
        return super.initiazaTranzactie(interesId, agentId, data);
    }
}
