package org.pario.npv.client.user;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.HttpExchange;

@HttpExchange(url = "/api/v1/user", accept = MediaType.APPLICATION_JSON_VALUE)
public interface UserServiceClient {

    @GetExchange("/email/{email}")
    UserIdentity getUserByEmail(@PathVariable String email,
                                @RequestHeader("Authorization") String authorization);

    record UserIdentity(Long id) { }
}
