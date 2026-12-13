package ro.agentie.infrastructure.jpa;
import org.springframework.data.rest.core.annotation.RepositoryRestResource;

import ro.agentie.domain.shared.Zona;

// Spring Data generates the implementation; common CRUD is inherited.
@RepositoryRestResource(path = "zone", collectionResourceRel = "zone")
public interface ZonaJpaRepository extends DomainJpaRepository<Zona> {}