package com.edustore.api.dto.checkout;
import lombok.Getter; import lombok.Setter; import java.util.List;
@Getter @Setter public class CheckoutRequest { private List<Long> productIds; private String couponCode; }
