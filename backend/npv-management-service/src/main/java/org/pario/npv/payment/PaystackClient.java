package org.pario.npv.payment;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.HttpExchange;
import org.springframework.web.service.annotation.PostExchange;

/*
 * Created by Temire - 27/07/2024 (11:25)
 */
@HttpExchange(url = "/transaction", accept = MediaType.APPLICATION_JSON_VALUE, contentType = MediaType.APPLICATION_JSON_VALUE)
public interface PaystackClient {

    @PostExchange(value = "/initialize")
    InitializeTransactionResponse initializeTransaction(@RequestBody IntializeTransaction intializeTransaction);

    @GetExchange(value = "/verify/{reference}")
    VerifyTransaction verify(@PathVariable String reference);
}
