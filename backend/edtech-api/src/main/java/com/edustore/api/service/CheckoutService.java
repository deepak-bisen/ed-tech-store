package com.edustore.api.service;
import com.edustore.api.dto.checkout.CheckoutRequest; import com.edustore.api.dto.checkout.CheckoutResponse;
import com.edustore.api.entity.*; import com.edustore.api.entity.enums.ProductType; import com.edustore.api.repository.*;
import org.springframework.stereotype.Service; import org.springframework.transaction.annotation.Transactional; import java.time.LocalDateTime; import java.util.*;
@Service public class CheckoutService {
 private static final long GST_RATE_PERCENT=18L;
 private final ProductRepository products; private final UserRepository users; private final OrderRepository orders; private final OrderItemRepository items; private final EntitlementRepository entitlements; private final ProductService productService; private final CouponRepository coupons; private final CouponRedemptionRepository redemptions;
 public CheckoutService(ProductRepository p,UserRepository u,OrderRepository o,OrderItemRepository i,EntitlementRepository e,ProductService ps,CouponRepository c,CouponRedemptionRepository cr){products=p;users=u;orders=o;items=i;entitlements=e;productService=ps;coupons=c;redemptions=cr;}
 @Transactional public CheckoutResponse createOrder(String email,CheckoutRequest request){
  if(request==null||request.getProductIds()==null||request.getProductIds().isEmpty())throw new IllegalArgumentException("Select at least one product");
  if(request.getProductIds().size()>20)throw new IllegalArgumentException("Maximum 20 products per checkout");
  if(new HashSet<>(request.getProductIds()).size()!=request.getProductIds().size())throw new IllegalArgumentException("Duplicate products are not allowed in checkout");
  User user=users.findByEmail(email).orElseThrow(()->new IllegalArgumentException("Authenticated user not found")); if(!Boolean.TRUE.equals(user.getActive()))throw new IllegalArgumentException("User account is inactive");
  Set<Long> cartChapters=new HashSet<>(); long subtotal=0; Map<Long,Set<Long>> chapterMap=new LinkedHashMap<>();
  for(Long productId:request.getProductIds()){
   Product p=products.findById(productId).orElseThrow(()->new IllegalArgumentException("Product not found: "+productId)); if(!Boolean.TRUE.equals(p.getActive()))throw new IllegalArgumentException("Product inactive: "+productId); if(p.getPricePaise()==null||p.getPricePaise()<0)throw new IllegalArgumentException("Invalid product price");
   Set<Long> chapterIds=productService.getProductChapterIds(productId); if(chapterIds.isEmpty())throw new IllegalArgumentException("Product has no chapter content: "+p.getTitle());
   for(Long cid:chapterIds)if(!cartChapters.add(cid))throw new IllegalArgumentException("Checkout contains overlapping chapter content");
   chapterMap.put(productId,chapterIds); subtotal=Math.addExact(subtotal,p.getPricePaise());
  }
  // Already-owned content is only permitted when upgrading to a SUBJECT product; it is credited below.
  long upgradeCredit=0;
  for(var entry:chapterMap.entrySet()){
   Product p=products.findById(entry.getKey()).orElseThrow();
   for(Long chapterId:entry.getValue()){
    List<Entitlement> existing=entitlements.findByUserIdAndChapterIdAndActiveTrue(user.getId(),chapterId).stream().filter(e->e.getExpiresAt()==null||e.getExpiresAt().isAfter(LocalDateTime.now())).toList();
    if(!existing.isEmpty()){
     if(p.getProductType()!=ProductType.SUBJECT)throw new IllegalArgumentException("You already own content included in: "+p.getTitle());
     for(Entitlement ent:existing){if(ent.getProduct()!=null&&ent.getProduct().getProductType()==ProductType.CHAPTER&&ent.getOrderItem()!=null&&ent.getOrderItem().getUnitPricePaise()!=null)upgradeCredit=Math.addExact(upgradeCredit,ent.getOrderItem().getUnitPricePaise());}
    }
   }
  }
  upgradeCredit=Math.min(upgradeCredit,subtotal); long afterUpgrade=Math.max(0,subtotal-upgradeCredit);
  Coupon coupon=null; long couponDiscount=0;
  if(request.getCouponCode()!=null&&!request.getCouponCode().isBlank()){
   String code=request.getCouponCode().trim().toUpperCase(Locale.ROOT); coupon=coupons.findByCodeIgnoreCase(code).orElseThrow(()->new IllegalArgumentException("Invalid coupon code")); LocalDateTime now=LocalDateTime.now();
   if(!Boolean.TRUE.equals(coupon.getActive())||(coupon.getValidFrom()!=null&&now.isBefore(coupon.getValidFrom()))||(coupon.getValidUntil()!=null&&now.isAfter(coupon.getValidUntil())))throw new IllegalArgumentException("Coupon is inactive or outside validity period");
   if(coupon.getMaxUses()!=null&&coupon.getUsedCount()>=coupon.getMaxUses())throw new IllegalArgumentException("Coupon usage limit reached");
   if(coupon.getMaxUsesPerUser()!=null&&redemptions.countByCouponIdAndUserId(coupon.getId(),user.getId())>=coupon.getMaxUsesPerUser())throw new IllegalArgumentException("Coupon per-user limit reached");
   couponDiscount=coupon.getDiscountType().equalsIgnoreCase("PERCENT")?Math.round(afterUpgrade*(coupon.getDiscountValue()/100.0)):coupon.getDiscountValue(); couponDiscount=Math.min(couponDiscount,afterUpgrade);
  }
  long discount=Math.min(subtotal,Math.addExact(upgradeCredit,couponDiscount)); long payable=Math.max(0,subtotal-discount); long gst=Math.round(payable*(GST_RATE_PERCENT/118.0));
  Order order=new Order(); order.setUser(user); order.setSubtotalPaise(subtotal); order.setDiscountPaise(discount); order.setGstPaise(gst); order.setTotalPaise(payable); order.setCouponCode(coupon==null?null:coupon.getCode()); order.setExpiresAt(LocalDateTime.now().plusHours(24)); orders.save(order);
  for(Long pid:request.getProductIds()){Product p=products.findById(pid).orElseThrow();OrderItem item=new OrderItem();item.setOrder(order);item.setProduct(p);item.setProductTitle(p.getTitle());item.setProductType(p.getProductType());item.setUnitPricePaise(p.getPricePaise());item.setQuantity(1);items.save(item);}
  if(coupon!=null){CouponRedemption redemption=new CouponRedemption(coupon,user,order);redemptions.save(redemption);coupon.setUsedCount(coupon.getUsedCount()+1);coupons.save(coupon);}
  return new CheckoutResponse(order.getId(),order.getStatus().name(),subtotal,discount,gst,payable,"Order created. Payment is not yet initiated. Upgrade credit: "+upgradeCredit+" paise; coupon discount: "+couponDiscount+" paise.");
 }
}
