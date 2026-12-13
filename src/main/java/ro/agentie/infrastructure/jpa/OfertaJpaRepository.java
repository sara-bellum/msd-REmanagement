package ro.agentie.infrastructure.jpa;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.rest.core.annotation.RestResource;

import ro.agentie.domain.listing.Oferta;

import java.util.Optional;

// Spring Data generates the implementation; common CRUD is inherited.
public interface OfertaJpaRepository extends DomainJpaRepository<Oferta> {
    // Both agents compete for this listing row, even when they start from different interests.
    // Read the business state after taking the lock. PostgreSQL holds it through commit.
    @RestResource(exported = false)
    @Query(
            value =
                    """
                    SELECT o.persistence_id
                      FROM oferte o JOIN interese i ON i.oferta_id = o.persistence_id
                     WHERE i.domain_id = :interesId
                     FOR UPDATE OF o
                    """,
            nativeQuery = true)
    Optional<Long> lockListingForInterest(@Param("interesId") Integer interesId);

    java.util.List<Oferta> findByStare(ro.agentie.domain.listing.StareOferta stare);
}
