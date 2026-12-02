package kz.iitu.springlab.web;

import kz.iitu.springlab.dto.BookDto;
import kz.iitu.springlab.dto.BookUpdate;
import kz.iitu.springlab.service.CatalogueService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.NoSuchElementException;

@RestController
@RequestMapping("/api/catalogue")
public class CatalogueController {

    private final CatalogueService catalogue;

    public CatalogueController(CatalogueService catalogue) {
        this.catalogue = catalogue;
    }

    @GetMapping("/search")
    public List<BookDto> search(@RequestParam(defaultValue = "") String q) {
        return catalogue.search(q);
    }

    @PostMapping("/books")
    public BookDto create(@RequestBody BookUpdate data) {
        return catalogue.create(data);
    }

    @PutMapping("/books/{id}")
    public BookDto update(@PathVariable long id, @RequestBody BookUpdate change) {
        return catalogue.update(id, change);
    }

    @DeleteMapping("/books/{id}")
    public ResponseEntity<Void> delete(@PathVariable long id) {
        catalogue.delete(id);
        return ResponseEntity.noContent().build();
    }

    @ExceptionHandler(NoSuchElementException.class)
    public ResponseEntity<String> notFound(NoSuchElementException e) {
        return ResponseEntity.status(404).body(e.getMessage());
    }
}
