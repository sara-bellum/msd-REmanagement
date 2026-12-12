package ro.agentie.infrastructure.jpa;

import ro.agentie.domain.transaction.*;

import java.util.List;

public interface RezultatJpaRepository extends DomainJpaRepository<Rezultat> {
    List<Rezultat> findByStareOrderByDomainIdAsc(StareRezultat stare);

    // The service API uses the agent's domain ID, not its technical persistence key.
    List<Rezultat> findByAgentResponsabil_DomainIdOrderByDomainIdAsc(Integer agentId);
}
