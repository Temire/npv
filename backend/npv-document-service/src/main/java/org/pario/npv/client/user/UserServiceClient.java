package org.pario.npv.client.user;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.service.annotation.HttpExchange;
import org.springframework.web.service.annotation.GetExchange;

/*
 * Created by Temire - 07/08/2024 (09:47)
 */
@HttpExchange(url = "/api/v1/user", accept = MediaType.APPLICATION_JSON_VALUE, contentType = MediaType.APPLICATION_JSON_VALUE)
public interface UserServiceClient {

    @GetExchange(value = "/id/{id}")
    User getUser(@PathVariable Long id, @RequestHeader("Authorization") String authorization);

    @GetExchange(value = "/email/{email}")
    User getUserByEmail(@PathVariable String email, @RequestHeader("Authorization") String authorization);

    @GetExchange(value = "/email/{email}")
    User getUserByEmail(@PathVariable String email);
}
