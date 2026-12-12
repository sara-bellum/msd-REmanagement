package ro.agentie.infrastructure.jpa;

import jakarta.persistence.EntityManager;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import ro.agentie.domain.transaction.Rezultat;
import ro.agentie.infrastructure.IRezultatEntityRepository;

// This adapter implements the existing application interface using shared JPA CRUD methods.
@Repository
// The memory implementation is registered separately; only one adapter is active per profile.
@Profile("!memory")
@Transactional
public class RezultatRepositoryJpa extends JpaRepositoryAdapter<Rezultat>
        implements IRezultatEntityRepository {
    private final RezultatJpaRepository queries;

    public RezultatRepositoryJpa(RezultatJpaRepository repository, EntityManager em) {
        // Delegate CRUD and root domain-ID allocation to the shared adapter from L07.
        super(repository, em);
        queries = repository;
    }

    @Override
    public java.util.List<Rezultat> findByStare(ro.agentie.domain.transaction.StareRezultat stare) {
        return queries.findByStareOrderByDomainIdAsc(java.util.Objects.requireNonNull(stare));
    }

    @Override
    public java.util.List<Rezultat> findByAgentResponsabilId(Integer agentId) {
        return queries.findByAgentResponsabil_DomainIdOrderByDomainIdAsc(
                java.util.Objects.requireNonNull(agentId));
    }
}
