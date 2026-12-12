package ro.agentie.infrastructure;

import ro.agentie.domain.transaction.*;

import java.util.List;
import java.util.Objects;

public interface IRezultatEntityRepository extends IEntityRepository<Rezultat> {
    // Memory defaults preserve the common API; the JPA adapter overrides with database filtering.
    default List<Rezultat> findByStare(StareRezultat stare) {
        Objects.requireNonNull(stare);
        return toCollection().stream()
                .filter(r -> r.getStare() == stare)
                .sorted(java.util.Comparator.comparing(Rezultat::getId))
                .toList();
    }

    default List<Rezultat> findByAgentResponsabilId(Integer agentId) {
        Objects.requireNonNull(agentId);
        return toCollection().stream()
                .filter(r -> r.getAgentResponsabil().getId().equals(agentId))
                .sorted(java.util.Comparator.comparing(Rezultat::getId))
                .toList();
    }
}
