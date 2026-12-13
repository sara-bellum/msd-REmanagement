package ro.agentie.api;

import org.springframework.http.ResponseEntity;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

public record ApiCreated(Integer id) {
    static ResponseEntity<ApiCreated> at(String path, Integer id) {
        var location =
                ServletUriComponentsBuilder.fromCurrentContextPath().path(path).build().toUri();
        return ResponseEntity.created(location).body(new ApiCreated(id));
    }
}