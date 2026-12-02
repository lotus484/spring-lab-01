package kz.iitu.springlab.service;

import kz.iitu.springlab.dto.BookDto;
import kz.iitu.springlab.dto.BookUpdate;
import kz.iitu.springlab.entity.Book;
import kz.iitu.springlab.repository.BookRepository;
import org.springframework.cache.annotation.CacheConfig;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.NoSuchElementException;

/**
 * Variant 6: CatalogueService.search cached in Redis.
 * The key is the normalised query, so one write can change the result of many
 * different searches - every write path therefore evicts the whole "catalogue" cache.
 */
@Service
@CacheConfig(cacheNames = "catalogue")
public class CatalogueService {

    private final BookRepository books;

    public CatalogueService(BookRepository books) {
        this.books = books;
    }

    @Cacheable(key = "#query == null ? '' : #query.trim().toLowerCase()", unless = "#result == null")
    @Transactional(readOnly = true)
    public List<BookDto> search(String query) {
        String q = query == null ? "" : query.trim();
        return books.findByTitleContainingIgnoreCaseOrAuthorContainingIgnoreCaseOrderByTitle(q, q)
                .stream()
                .map(BookDto::from)
                .toList();
    }

    @CacheEvict(allEntries = true)
    @Transactional
    public BookDto create(BookUpdate data) {
        return BookDto.from(books.save(new Book(data.title(), data.author())));
    }

    @CacheEvict(allEntries = true)
    @Transactional
    public BookDto update(long id, BookUpdate change) {
        Book b = books.findById(id).orElseThrow(() -> new NoSuchElementException("book " + id));
        if (change.title() != null) b.setTitle(change.title());
        if (change.author() != null) b.setAuthor(change.author());
        return BookDto.from(b);
    }

    @CacheEvict(allEntries = true)
    @Transactional
    public void delete(long id) {
        books.deleteById(id);
    }
}
