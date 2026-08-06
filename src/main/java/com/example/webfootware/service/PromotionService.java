package com.example.webfootware.service;

import com.example.webfootware.dto.PromotionForm;
import com.example.webfootware.entity.*;
import com.example.webfootware.repository.*;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.*;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class PromotionService {
    private final PromotionRepository promotions; private final ProductRepository products;
    private final CategoryRepository categories; private final BrandRepository brands; private final SalesRepository sales;
    public PromotionService(PromotionRepository p, ProductRepository products, CategoryRepository categories, BrandRepository brands, SalesRepository sales){this.promotions=p;this.products=products;this.categories=categories;this.brands=brands;this.sales=sales;}

    @Transactional public Promotion create(PromotionForm form, User user){ validate(form); Promotion p=new Promotion(); p.setPromotionCode(nextCode()); p.setPromotionId(p.getPromotionCode()); p.setCurrentUsage(0); p.setUsedQuantity(0); p.setCreatedBy(user); p.setCreatedAt(LocalDateTime.now()); map(p,form); return promotions.save(p); }
    @Transactional public Promotion update(Long id, PromotionForm form){ validate(form); Promotion p=get(id); if(p.getCurrentUsage()!=null&&p.getCurrentUsage()>0&&p.getStatus()!=PromotionStatus.DRAFT) throw new IllegalArgumentException("Used promotions cannot be changed outside draft status"); map(p,form); return promotions.save(p); }
    @Transactional(readOnly=true) public Promotion get(Long id){return promotions.findDetailedById(id).orElseThrow(()->new IllegalArgumentException("Promotion not found"));}
    @Transactional(readOnly=true) public Page<Promotion> search(String q, PromotionStatus status, LocalDateTime from, LocalDateTime to, Pageable page){return promotions.search(q,status,from,to,page);}
    @Transactional public void setStatus(Long id, PromotionStatus status){Promotion p=get(id);validateTransition(p,status);if(status==PromotionStatus.ACTIVE)validateActivation(p);p.setStatus(status);promotions.save(p);}
    @Transactional public void delete(Long id){Promotion p=get(id); if(p.getStatus()!=PromotionStatus.DRAFT||p.getCurrentUsage()!=0||sales.countByPromotionId(id)>0) throw new IllegalArgumentException("Only unused draft promotions can be deleted"); promotions.delete(p);}
    @Transactional public void refreshStatuses(){LocalDateTime now=LocalDateTime.now(); promotions.findAll().forEach(p->{boolean changed=false;if(p.getPromotionCode()==null){p.setPromotionCode(p.getPromotionId());changed=true;}if(p.getPromotionType()==null){p.setPromotionType(PromotionType.PERCENTAGE_DISCOUNT);changed=true;}if(p.getDiscountValue()==null){p.setDiscountValue(p.getDiscountPercentage());changed=true;}if(p.getStartDateTime()==null&&p.getStartDate()!=null){p.setStartDateTime(p.getStartDate().atStartOfDay());changed=true;}if(p.getEndDateTime()==null&&p.getEndDate()!=null){p.setEndDateTime(p.getEndDate().plusDays(1).atStartOfDay());changed=true;}if(p.getUsageLimit()==null){p.setUsageLimit(p.getMaxQuantity());changed=true;}if(p.getCurrentUsage()==null){p.setCurrentUsage(p.getUsedQuantity()==null?0:p.getUsedQuantity());changed=true;}if(p.getStatus()==null){p.setStatus(p.isActive()?PromotionStatus.ACTIVE:PromotionStatus.DISABLED);changed=true;}if(p.getEndDateTime()!=null&&now.isAfter(p.getEndDateTime())&&p.getStatus()!=PromotionStatus.EXPIRED){p.setStatus(PromotionStatus.EXPIRED);changed=true;}else if(p.getStatus()==PromotionStatus.SCHEDULED&&!now.isBefore(p.getStartDateTime())&&now.isBefore(p.getEndDateTime())){p.setStatus(PromotionStatus.ACTIVE);changed=true;}if(changed)promotions.save(p);});}
    @Transactional(readOnly=true) public List<Promotion> validNow(){return promotions.findValid(LocalDateTime.now());}

    public BigDecimal discount(Promotion p, List<SalesItem> items, BigDecimal subtotal){
        validateApplicable(p,items,subtotal); BigDecimal eligible=eligibleTotal(p,items); BigDecimal result;
        if(p.getPromotionType()==PromotionType.FIXED_AMOUNT_DISCOUNT) result=p.getDiscountValue();
        else if(p.getPromotionType()==PromotionType.BUY_ONE_GET_ONE) result=items.stream().filter(i->matches(p,i)).map(i->i.getUnitPrice().multiply(BigDecimal.valueOf(i.getQuantity()/2))).reduce(BigDecimal.ZERO,BigDecimal::add);
        else result=eligible.multiply(p.getDiscountValue()).divide(BigDecimal.valueOf(100),2,RoundingMode.HALF_UP);
        if(p.getMaximumDiscountAmount()!=null&&result.compareTo(p.getMaximumDiscountAmount())>0) result=p.getMaximumDiscountAmount();
        return result.min(subtotal).max(BigDecimal.ZERO).setScale(2,RoundingMode.HALF_UP);
    }
    public Promotion bestPromotion(List<SalesItem> items, BigDecimal subtotal){return validNow().stream().filter(p->{try{validateApplicable(p,items,subtotal);return true;}catch(RuntimeException e){return false;}}).max(Comparator.comparing(p->discount(p,items,subtotal))).orElse(null);}
    @Transactional public Promotion lockValid(Long id){Promotion p=promotions.findByIdForUpdate(id).orElseThrow(()->new IllegalArgumentException("Promotion not found")); validateWindow(p); return p;}
    public void increment(Promotion p){p.setCurrentUsage((p.getCurrentUsage()==null?0:p.getCurrentUsage())+1);p.setUsedQuantity(p.getCurrentUsage());promotions.save(p);}

    private void validateApplicable(Promotion p,List<SalesItem> items,BigDecimal subtotal){validateWindow(p);if(p.getMinimumPurchaseAmount()!=null&&subtotal.compareTo(p.getMinimumPurchaseAmount())<0)throw new IllegalArgumentException("Minimum purchase amount not reached");if(eligibleTotal(p,items).compareTo(BigDecimal.ZERO)<=0)throw new IllegalArgumentException("Promotion does not apply to the selected products");}
    private BigDecimal eligibleTotal(Promotion p,List<SalesItem> items){if(p.getPromotionType()==PromotionType.PERCENTAGE_DISCOUNT||p.getPromotionType()==PromotionType.FIXED_AMOUNT_DISCOUNT)return items.stream().map(SalesItem::getTotalPrice).reduce(BigDecimal.ZERO,BigDecimal::add);return items.stream().filter(i->matches(p,i)).map(SalesItem::getTotalPrice).reduce(BigDecimal.ZERO,BigDecimal::add);}
    private boolean matches(Promotion p,SalesItem item){Product product=item.getStock().getProduct();if(product==null)return p.getApplicableStocks()!=null&&p.getApplicableStocks().contains(item.getStock());return (p.getApplicableProducts()!=null&&p.getApplicableProducts().contains(product))||(p.getApplicableCategories()!=null&&p.getApplicableCategories().contains(product.getCategory()))||(p.getApplicableBrands()!=null&&p.getApplicableBrands().contains(product.getBrand()));}
    private void validateWindow(Promotion p){LocalDateTime n=LocalDateTime.now();if(p.getStatus()!=PromotionStatus.ACTIVE||p.getStartDateTime()==null||p.getEndDateTime()==null||n.isBefore(p.getStartDateTime())||!n.isBefore(p.getEndDateTime()))throw new IllegalArgumentException("Promotion is not currently active");if(p.getUsageLimit()!=null&&p.getCurrentUsage()>=p.getUsageLimit())throw new IllegalArgumentException("Promotion usage limit has been reached");}
    private void validate(PromotionForm f){
        if(f==null)throw new IllegalArgumentException("Promotion details are required.");
        if(f.getPromotionName()==null||f.getPromotionName().isBlank())throw new IllegalArgumentException("Promotion name is required.");
        if(f.getPromotionType()==null)throw new IllegalArgumentException("Promotion type is required.");
        if(f.getDiscountValue()==null)throw new IllegalArgumentException("Discount value is required.");
        if(f.getDiscountValue().signum()<0)throw new IllegalArgumentException("Discount value cannot be negative.");
        if(isPercentageType(f.getPromotionType())&&f.getDiscountValue().compareTo(BigDecimal.valueOf(100))>0)throw new IllegalArgumentException("Discount percentage must be between 0 and 100.");
        if(f.getMinimumPurchaseAmount()!=null&&f.getMinimumPurchaseAmount().signum()<0)throw new IllegalArgumentException("Minimum purchase amount cannot be negative.");
        if(f.getMaximumDiscountAmount()!=null&&f.getMaximumDiscountAmount().signum()<0)throw new IllegalArgumentException("Maximum discount amount cannot be negative.");
        if(f.getUsageLimit()!=null&&f.getUsageLimit()<0)throw new IllegalArgumentException("Usage limit cannot be negative.");
        if(f.getStartDateTime()==null)throw new IllegalArgumentException("Start date and time are required.");
        if(f.getEndDateTime()==null)throw new IllegalArgumentException("End date and time are required.");
        if(!f.getEndDateTime().isAfter(f.getStartDateTime()))throw new IllegalArgumentException("End date must be later than start date.");
        boolean noTargets=safeIds(f.getProductIds()).isEmpty()&&safeIds(f.getCategoryIds()).isEmpty()&&safeIds(f.getBrandIds()).isEmpty();
        if(noTargets)throw new IllegalArgumentException("Select at least one product, category, or brand.");
        if(f.getStatus()==PromotionStatus.ACTIVE&&f.getEndDateTime().isBefore(LocalDateTime.now()))throw new IllegalArgumentException("An expired promotion cannot be marked ACTIVE.");
    }
    private void map(Promotion p,PromotionForm f){
        Set<Long> productIds=safeIds(f.getProductIds()),categoryIds=safeIds(f.getCategoryIds()),brandIds=safeIds(f.getBrandIds());
        Set<Product> selectedProducts=new HashSet<>(products.findAllById(productIds));Set<Category> selectedCategories=new HashSet<>(categories.findAllById(categoryIds));Set<Brand> selectedBrands=new HashSet<>(brands.findAllById(brandIds));
        if(selectedProducts.size()!=productIds.size()||selectedCategories.size()!=categoryIds.size()||selectedBrands.size()!=brandIds.size())throw new IllegalArgumentException("One or more selected products, categories, or brands are invalid.");
        if(selectedProducts.stream().anyMatch(x->x.isDeleted()||x.getStatus()!=ProductStatus.ACTIVE))throw new IllegalArgumentException("Inactive or discontinued products cannot be selected for a promotion.");
        if(selectedCategories.stream().anyMatch(x->x.getStatus()!=CategoryStatus.ACTIVE))throw new IllegalArgumentException("Inactive categories cannot be selected for a promotion.");
        if(selectedBrands.stream().anyMatch(x->x.getStatus()!=BrandStatus.ACTIVE))throw new IllegalArgumentException("Inactive brands cannot be selected for a promotion.");
        p.setPromotionName(f.getPromotionName().trim());p.setDescription(f.getDescription());p.setPromotionType(f.getPromotionType());p.setDiscountValue(f.getDiscountValue());p.setDiscountPercentage(Set.of(PromotionType.FIXED_AMOUNT_DISCOUNT,PromotionType.BUY_ONE_GET_ONE).contains(f.getPromotionType())?BigDecimal.ZERO:f.getDiscountValue());p.setMinimumPurchaseAmount(f.getMinimumPurchaseAmount());p.setMaximumDiscountAmount(f.getMaximumDiscountAmount());p.setStartDateTime(f.getStartDateTime());p.setEndDateTime(f.getEndDateTime());p.setStartDate(f.getStartDateTime().toLocalDate());p.setEndDate(f.getEndDateTime().toLocalDate());p.setUsageLimit(f.getUsageLimit());p.setMaxQuantity(f.getUsageLimit()==null?Integer.MAX_VALUE:f.getUsageLimit());p.setCombinable(f.isCombinable());p.setStatus(f.getStatus());p.setApplicableProducts(selectedProducts);p.setApplicableCategories(selectedCategories);p.setApplicableBrands(selectedBrands);
    }
    private boolean isPercentageType(PromotionType type){return type==PromotionType.PERCENTAGE_DISCOUNT||type==PromotionType.PRODUCT_DISCOUNT||type==PromotionType.CATEGORY_DISCOUNT||type==PromotionType.BRAND_DISCOUNT;}
    private Set<Long> safeIds(Set<Long> ids){return ids==null?Collections.emptySet():ids;}
    private void validateActivation(Promotion p){LocalDateTime now=LocalDateTime.now();if(p.getStartDateTime()==null||p.getEndDateTime()==null||!p.getEndDateTime().isAfter(p.getStartDateTime()))throw new IllegalArgumentException("Promotion dates are invalid.");if(!now.isBefore(p.getEndDateTime()))throw new IllegalArgumentException("An expired promotion cannot be marked ACTIVE.");if(now.isBefore(p.getStartDateTime()))throw new IllegalArgumentException("A future promotion must remain SCHEDULED until its start date.");if(p.getUsageLimit()!=null&&p.getCurrentUsage()!=null&&p.getCurrentUsage()>=p.getUsageLimit())throw new IllegalArgumentException("Promotion usage limit has been reached.");}
    private void validateTransition(Promotion p,PromotionStatus next){if(next==null)throw new IllegalArgumentException("Promotion status is required.");PromotionStatus current=p.getStatus();if(current==next)return;boolean valid=(current==PromotionStatus.DRAFT&&(next==PromotionStatus.SCHEDULED||next==PromotionStatus.DISABLED))||(current==PromotionStatus.SCHEDULED&&(next==PromotionStatus.ACTIVE||next==PromotionStatus.DISABLED))||(current==PromotionStatus.ACTIVE&&(next==PromotionStatus.EXPIRED||next==PromotionStatus.DISABLED));if(!valid)throw new IllegalArgumentException("Invalid promotion status transition from "+current+" to "+next+".");}
    public PromotionForm toForm(Promotion p){PromotionForm f=new PromotionForm();f.setId(p.getId());f.setPromotionName(p.getPromotionName());f.setDescription(p.getDescription());f.setPromotionType(p.getPromotionType());f.setDiscountValue(p.getDiscountValue());f.setMinimumPurchaseAmount(p.getMinimumPurchaseAmount());f.setMaximumDiscountAmount(p.getMaximumDiscountAmount());f.setStartDateTime(p.getStartDateTime());f.setEndDateTime(p.getEndDateTime());f.setUsageLimit(p.getUsageLimit());f.setCombinable(p.isCombinable());f.setStatus(p.getStatus());if(p.getApplicableProducts()!=null)p.getApplicableProducts().forEach(x->f.getProductIds().add(x.getId()));if(p.getApplicableCategories()!=null)p.getApplicableCategories().forEach(x->f.getCategoryIds().add(x.getId()));if(p.getApplicableBrands()!=null)p.getApplicableBrands().forEach(x->f.getBrandIds().add(x.getId()));return f;}
    private String nextCode(){return promotions.findTopByPromotionCodeStartingWithOrderByPromotionCodeDesc("PROM-").map(p->{try{return "PROM-%04d".formatted(Integer.parseInt(p.getPromotionCode().substring(5))+1);}catch(Exception e){return "PROM-%04d".formatted((int)promotions.count()+1);}}).orElse("PROM-0001");}
}
