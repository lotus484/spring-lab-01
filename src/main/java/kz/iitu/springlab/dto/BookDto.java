package kz.iitu.springlab.dto;

import kz.iitu.springlab.entity.Book;

import java.io.Serializable;

/** What the catalogue returns and what goes into Redis. Never the JPA entity. */
public record BookDto(Long id, String title, String author) implements Serializable {

    public static BookDto from(Book b) {
        return new BookDto(b.getId(), b.getTitle(), b.getAuthor());
    }
}
