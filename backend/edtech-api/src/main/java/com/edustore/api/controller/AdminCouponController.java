package com.edustore.api.controller;
import com.edustore.api.entity.Coupon; import com.edustore.api.repository.CouponRepository; import org.springframework.web.bind.annotation.*; import org.springframework.http.HttpStatus; import org.springframework.web.server.ResponseStatusException; import java.util.Locale;
@RestController @RequestMapping("/api/v1/admin/coupons")
public class AdminCouponController {
 private final CouponRepository repo; public AdminCouponController(CouponRepository repo){this.repo=repo;}
 @PostMapping public Coupon create(@RequestBody Coupon c){
  if(c.getCode()==null||c.getCode().isBlank()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Coupon code required");
  if(c.getDiscountType()==null||!(c.getDiscountType().equalsIgnoreCase("FLAT")||c.getDiscountType().equalsIgnoreCase("PERCENT"))) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"discountType must be FLAT or PERCENT");
  if(c.getDiscountValue()==null||c.getDiscountValue()<=0) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"discountValue must be positive");
  if(c.getDiscountType().equalsIgnoreCase("PERCENT")&&c.getDiscountValue()>100) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Percentage cannot exceed 100");
  c.setCode(c.getCode().trim().toUpperCase(Locale.ROOT)); c.setUsedCount(0); if(c.getActive()==null)c.setActive(true); return repo.save(c);
 }
 @GetMapping public java.util.List<Coupon> list(){return repo.findAll();}
 @PatchMapping("/{id}/active") public Coupon setActive(@PathVariable Long id,@RequestParam boolean active){Coupon c=repo.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));c.setActive(active);return repo.save(c);}
}
