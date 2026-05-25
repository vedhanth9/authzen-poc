package com.authzen.gateway.controller;

import com.authzen.shared.trat.TratService;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@CrossOrigin(origins = "*")
public class JwksController {

    private final TratService tratService;

    public JwksController(TratService tratService) {
        this.tratService = tratService;
    }

    @GetMapping(value = "/.well-known/trat-jwks", produces = MediaType.APPLICATION_JSON_VALUE)
    public String getJwks() {
        return tratService.getJwksJson();
    }
}
