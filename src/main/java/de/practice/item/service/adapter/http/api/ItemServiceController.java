package de.practice.item.service.adapter.http.api;

import de.practice.item.service.core.model.ItemDto;
import de.practice.item.service.core.service.ItemServiceService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

// Practice: @RestController = @Controller + @ResponseBody on every method
@RestController
@RequestMapping("/api/items")
public class ItemServiceController {

    private final ItemServiceService service;

    public ItemServiceController(ItemServiceService service) {
        this.service = service;
    }

    @GetMapping
    public List<ItemDto> getAll() {
        return service.getAllItems();
    }

    @GetMapping("/{id}")
    public ResponseEntity<ItemDto> getOne(@PathVariable Long id) {
        // TODO Exercise 3: replace with service.getItem(id).map(ResponseEntity::ok).orElseThrow(...)
        return service.getItem(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<ItemDto> create(@RequestBody ItemDto item) {
        ItemDto created = service.createItem(item);
        return ResponseEntity.created(URI.create("/api/items/" + created.id())).body(created);
    }
}
