package com.edustore.api.controller;


import com.edustore.api.dto.checkout.CheckoutRequest;
import com.edustore.api.dto.checkout.CheckoutResponse;
import com.edustore.api.service.CheckoutService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.security.Principal;

@RestController
@RequestMapping("/api/v1/checkout")
public class CheckoutController {
    private final CheckoutService checkoutService;
    public CheckoutController(CheckoutService checkoutService) { this.checkoutService = checkoutService; }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CheckoutResponse checkout(@RequestBody CheckoutRequest request, Principal principal) {
        return checkoutService.createOrder(principal.getName(), request);
    }
}
