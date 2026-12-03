package com.repairhub.part;

import com.repairhub.common.ConflictException;
import com.repairhub.common.NotFoundException;
import com.repairhub.part.PartDtos.PartRequest;
import com.repairhub.part.PartDtos.PartResponse;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/parts")
public class PartController {

    private final PartRepository parts;

    public PartController(PartRepository parts) {
        this.parts = parts;
    }

    @GetMapping
    public List<PartResponse> list(@RequestParam(defaultValue = "false") boolean lowStock) {
        List<Part> result = lowStock ? parts.findLowStock() : parts.findAllByOrderByCategoryAscNameAsc();
        return result.stream().map(PartResponse::from).toList();
    }

    @GetMapping("/{id}")
    public PartResponse get(@PathVariable Long id) {
        return PartResponse.from(find(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public PartResponse create(@Valid @RequestBody PartRequest request) {
        parts.findBySku(request.sku().trim()).ifPresent(p -> {
            throw new ConflictException("SKU " + request.sku() + " already exists");
        });
        Part part = new Part();
        apply(part, request);
        return PartResponse.from(parts.save(part));
    }

    @PutMapping("/{id}")
    @Transactional
    public PartResponse update(@PathVariable Long id, @Valid @RequestBody PartRequest request) {
        Part part = find(id);
        apply(part, request);
        return PartResponse.from(part);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        parts.delete(find(id));
        parts.flush();
    }

    private Part find(Long id) {
        return parts.findById(id).orElseThrow(() -> new NotFoundException("Part", id));
    }

    private static void apply(Part part, PartRequest request) {
        part.setSku(request.sku().trim().toUpperCase());
        part.setName(request.name().trim());
        part.setCategory(request.category().trim());
        part.setStockQuantity(request.stockQuantity());
        part.setMinimumQuantity(request.minimumQuantity());
        part.setUnitPrice(request.unitPrice());
    }
}
