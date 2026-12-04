package bstu.ru.smart_ring.catalog;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class CatalogController {

    private final CatalogRepository catalog;

    public CatalogController(CatalogRepository catalog) {
        this.catalog = catalog;
    }

    @GetMapping("/api/v1/catalog")
    public List<CatalogItem> getCatalog() {
        return catalog.findAll();
    }
}