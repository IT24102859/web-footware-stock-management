package com.example.webfootware.controller;

import com.example.webfootware.dto.*;
import com.example.webfootware.entity.*;
import com.example.webfootware.repository.*;
import com.example.webfootware.service.StockService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.data.domain.*;
import org.springframework.security.core.Authentication;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.*;

@Controller
@RequestMapping("/management/stocks")
@PreAuthorize("hasAuthority('STOCK_VIEW')")
public class StockManagementController {
    private static final Map<String, String> SORTS = Map.of(
            "name", "product.productName", "quantity", "availableQuantity",
            "value", "inventoryValue", "updated", "lastUpdatedAt");
    private final StockService service;
    private final UserRepository users;
    private final CategoryRepository categories;
    private final BrandRepository brands;
    private final SupplierRepository suppliers;

    public StockManagementController(StockService service, UserRepository users, CategoryRepository categories,
                                     BrandRepository brands, SupplierRepository suppliers) {
        this.service = service; this.users = users; this.categories = categories;
        this.brands = brands; this.suppliers = suppliers;
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model, Authentication auth) {
        addSummary(model); addPermissions(model, auth);
        return "stock/dashboard";
    }

    @GetMapping
    public String list(Model model, Authentication auth, @RequestParam(required = false) String search,
                       @RequestParam(required = false) Long categoryId, @RequestParam(required = false) Long brandId,
                       @RequestParam(required = false) Long supplierId, @RequestParam(required = false) StockStatus status,
                       @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "10") int size,
                       @RequestParam(defaultValue = "name") String sort, @RequestParam(defaultValue = "asc") String direction) {
        String sortKey = SORTS.containsKey(sort) ? sort : "name";
        Sort.Direction dir = "desc".equalsIgnoreCase(direction) ? Sort.Direction.DESC : Sort.Direction.ASC;
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.max(5, Math.min(size, 50)), Sort.by(dir, SORTS.get(sortKey)));
        Page<Stock> result = service.searchInventory(search, categoryId, brandId, supplierId, status, pageable);
        model.addAttribute("stockPage", result); model.addAttribute("stocks", result.getContent());
        model.addAttribute("categories", categories.findAll(Sort.by("categoryName")));
        model.addAttribute("brands", brands.findAll(Sort.by("brandName")));
        model.addAttribute("suppliers", suppliers.findAll(Sort.by("businessName")));
        model.addAttribute("statuses", StockStatus.values());
        model.addAttribute("search", search); model.addAttribute("categoryId", categoryId);
        model.addAttribute("brandId", brandId); model.addAttribute("supplierId", supplierId);
        model.addAttribute("status", status); model.addAttribute("sort", sortKey); model.addAttribute("direction", direction);
        addSummary(model); addPermissions(model, auth);
        return "stock/list";
    }

    @GetMapping("/initial")
    public String initial(Model model, Authentication auth) {
        model.addAttribute("initialStockForm", new InitialStockForm());
        model.addAttribute("variants", service.variantsWithoutStock()); addPermissions(model, auth);
        return "stock/initial";
    }

    @PostMapping("/initial")
    @PreAuthorize("hasAuthority('STOCK_ADJUST')")
    public String createInitial(@Valid @ModelAttribute InitialStockForm initialStockForm, BindingResult binding,
                                Model model, Authentication auth, RedirectAttributes redirect) {
        if (binding.hasErrors()) { model.addAttribute("variants", service.variantsWithoutStock()); addPermissions(model, auth); return "stock/initial"; }
        try {
            Stock stock = service.createInitial(initialStockForm, currentUser(auth));
            redirect.addFlashAttribute("success", "Initial stock created successfully");
            return "redirect:/management/stocks/" + stock.getId();
        } catch (RuntimeException ex) {
            binding.reject("stock.create", ex.getMessage()); model.addAttribute("variants", service.variantsWithoutStock());
            addPermissions(model, auth); return "stock/initial";
        }
    }

    @GetMapping("/{id}")
    public String details(@PathVariable Long id, Model model, Authentication auth) {
        Stock stock = service.getInventory(id); model.addAttribute("stock", stock);
        StockSettingsForm settings = new StockSettingsForm(); settings.setMinimumStockLevel(stock.getMinimumStockLevel());
        settings.setReorderLevel(stock.getReorderLevel()); settings.setStorageLocation(stock.getStorageLocation());
        model.addAttribute("stockSettingsForm", settings); addPermissions(model, auth); return "stock/details";
    }

    @GetMapping("/{id}/add") public String addForm(@PathVariable Long id, Model m, Authentication a) { return movementForm(id,m,a,"add","Add stock"); }
    @GetMapping("/{id}/reduce") public String reduceForm(@PathVariable Long id, Model m, Authentication a) { return movementForm(id,m,a,"reduce","Reduce stock"); }
    @GetMapping("/{id}/damaged") public String damageForm(@PathVariable Long id, Model m, Authentication a) { return movementForm(id,m,a,"damaged","Record damaged stock"); }
    @GetMapping("/{id}/restore-damaged") public String restoreForm(@PathVariable Long id, Model m, Authentication a) { return movementForm(id,m,a,"restore-damaged","Restore damaged stock"); }

    @PostMapping("/{id}/add") @PreAuthorize("hasAuthority('STOCK_ADJUST')") public String add(@PathVariable Long id, @Valid @ModelAttribute StockMovementForm stockMovementForm, BindingResult b, Model m, Authentication a, RedirectAttributes r) { return movement(id,stockMovementForm,b,m,a,r,"add"); }
    @PostMapping("/{id}/reduce") @PreAuthorize("hasAuthority('STOCK_ADJUST')") public String reduce(@PathVariable Long id, @Valid @ModelAttribute StockMovementForm stockMovementForm, BindingResult b, Model m, Authentication a, RedirectAttributes r) { return movement(id,stockMovementForm,b,m,a,r,"reduce"); }
    @PostMapping("/{id}/damaged") @PreAuthorize("hasAuthority('STOCK_DAMAGE')") public String damage(@PathVariable Long id, @Valid @ModelAttribute StockMovementForm stockMovementForm, BindingResult b, Model m, Authentication a, RedirectAttributes r) { return movement(id,stockMovementForm,b,m,a,r,"damaged"); }
    @PostMapping("/{id}/restore-damaged") @PreAuthorize("hasAuthority('STOCK_DAMAGE')") public String restore(@PathVariable Long id, @Valid @ModelAttribute StockMovementForm stockMovementForm, BindingResult b, Model m, Authentication a, RedirectAttributes r) { return movement(id,stockMovementForm,b,m,a,r,"restore-damaged"); }

    @GetMapping("/{id}/adjust")
    public String adjustmentForm(@PathVariable Long id, Model model, Authentication auth) {
        Stock stock=service.getInventory(id); StockAdjustmentForm f=new StockAdjustmentForm(); f.setQuantity(stock.getAvailableQuantity());
        model.addAttribute("stock",stock); model.addAttribute("stockAdjustmentForm",f); addPermissions(model,auth); return "stock/adjust";
    }

    @PostMapping("/{id}/adjust")
    @PreAuthorize("hasAuthority('STOCK_ADJUST')")
    public String adjust(@PathVariable Long id, @Valid @ModelAttribute StockAdjustmentForm stockAdjustmentForm,
                         BindingResult binding, Model model, Authentication auth, RedirectAttributes redirect) {
        if (binding.hasErrors()) { model.addAttribute("stock",service.getInventory(id)); addPermissions(model,auth); return "stock/adjust"; }
        try { service.correct(id,stockAdjustmentForm,currentUser(auth)); redirect.addFlashAttribute("success","Stock corrected successfully"); }
        catch(RuntimeException ex){ binding.reject("stock.adjust",ex.getMessage()); model.addAttribute("stock",service.getInventory(id)); addPermissions(model,auth); return "stock/adjust"; }
        return "redirect:/management/stocks/"+id;
    }

    @PostMapping("/{id}/settings")
    @PreAuthorize("hasAuthority('STOCK_ADJUST')")
    public String settings(@PathVariable Long id, @Valid @ModelAttribute StockSettingsForm stockSettingsForm,
                           BindingResult binding, Model model, Authentication auth, RedirectAttributes redirect) {
        if(binding.hasErrors()){ model.addAttribute("stock",service.getInventory(id)); addPermissions(model,auth); return "stock/details"; }
        try { service.updateSettings(id,stockSettingsForm,currentUser(auth)); redirect.addFlashAttribute("success","Stock settings updated"); }
        catch(RuntimeException ex){ redirect.addFlashAttribute("error",ex.getMessage()); }
        return "redirect:/management/stocks/"+id;
    }

    @GetMapping("/export/excel")
    public void excel(HttpServletResponse response) throws IOException { exportCsv(response); }

    @GetMapping("/export/pdf")
    public void pdf(HttpServletResponse response) throws IOException {
        response.setContentType("application/pdf"); response.setHeader("Content-Disposition","attachment; filename=stock-report.pdf");
        String body="Stock Report\nTotal products: "+service.totalProducts()+"\nAvailable units: "+service.totalAvailable()+"\nInventory value: "+service.totalValue();
        byte[] stream=("BT /F1 12 Tf 50 760 Td ("+body.replace("\n",") Tj 0 -18 Td (")+") Tj ET").getBytes(StandardCharsets.US_ASCII);
        String pdf="%PDF-1.4\n1 0 obj<</Type/Catalog/Pages 2 0 R>>endobj\n2 0 obj<</Type/Pages/Kids[3 0 R]/Count 1>>endobj\n3 0 obj<</Type/Page/Parent 2 0 R/MediaBox[0 0 612 792]/Resources<</Font<</F1 4 0 R>>>>/Contents 5 0 R>>endobj\n4 0 obj<</Type/Font/Subtype/Type1/BaseFont/Helvetica>>endobj\n5 0 obj<</Length "+stream.length+">>stream\n"+new String(stream,StandardCharsets.US_ASCII)+"\nendstream endobj\ntrailer<</Root 1 0 R>>\n%%EOF";
        response.getOutputStream().write(pdf.getBytes(StandardCharsets.US_ASCII));
    }

    private void exportCsv(HttpServletResponse response) throws IOException {
        response.setContentType("application/vnd.ms-excel"); response.setHeader("Content-Disposition","attachment; filename=stock-report.csv");
        response.getWriter().printf("Metric,Value%nProducts,%d%nAvailable Units,%d%nDamaged Units,%d%nInventory Value,%s%n", service.totalProducts(),service.totalAvailable(),service.totalDamaged(),service.totalValue());
    }

    private String movementForm(Long id, Model model, Authentication auth, String action, String title) {
        model.addAttribute("stock",service.getInventory(id)); model.addAttribute("stockMovementForm",new StockMovementForm());
        model.addAttribute("movementAction",action); model.addAttribute("movementTitle",title); addPermissions(model,auth); return "stock/movement";
    }

    private String movement(Long id, StockMovementForm form, BindingResult binding, Model model, Authentication auth,
                            RedirectAttributes redirect, String action) {
        if(binding.hasErrors()) return movementError(id,form,model,auth,action);
        try {
            User user=currentUser(auth);
            switch(action){ case "add" -> service.add(id,form,user); case "reduce" -> service.reduce(id,form,user);
                case "damaged" -> service.damage(id,form,user); default -> service.restoreDamage(id,form,user); }
            redirect.addFlashAttribute("success","Stock updated successfully"); return "redirect:/management/stocks/"+id;
        } catch(RuntimeException ex){ binding.reject("stock.movement",ex.getMessage()); return movementError(id,form,model,auth,action); }
    }

    private String movementError(Long id, StockMovementForm form, Model model, Authentication auth, String action){
        model.addAttribute("stock",service.getInventory(id)); model.addAttribute("movementAction",action);
        model.addAttribute("movementTitle",switch(action){case "add"->"Add stock";case "reduce"->"Reduce stock";case "damaged"->"Record damaged stock";default->"Restore damaged stock";});
        addPermissions(model,auth); return "stock/movement";
    }

    private User currentUser(Authentication auth){ return users.findByUsername(auth.getName()).orElseThrow(() -> new IllegalArgumentException("Authenticated user not found")); }
    private void addSummary(Model m){ m.addAttribute("totalProducts",service.totalProducts());m.addAttribute("totalAvailable",service.totalAvailable());m.addAttribute("totalValue",service.totalValue());m.addAttribute("lowCount",service.count(StockStatus.LOW_STOCK));m.addAttribute("outCount",service.count(StockStatus.OUT_OF_STOCK));m.addAttribute("totalDamaged",service.totalDamaged()); }
    private void addPermissions(Model m, Authentication a){ boolean edit=a!=null&&a.getAuthorities().stream().anyMatch(x->x.getAuthority().equals("ROLE_IT_TECHNICIAN")||x.getAuthority().equals("ROLE_WAREHOUSE_SUPERVISOR"));m.addAttribute("canEditStock",edit); }
}
