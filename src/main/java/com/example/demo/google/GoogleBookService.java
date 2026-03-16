package com.example.demo.google;

import com.example.demo.db.Book;
import com.example.demo.db.BookRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
public class GoogleBookService {
    private final RestClient restClient;

    private  final BookRepository bookRepository;

    public GoogleBookService(@Value("${google.books.base-url:https://www.googleapis.com/books/v1}") String baseUrl, BookRepository bookRepository) {
        this.restClient = RestClient.builder().baseUrl(baseUrl).build();
        this.bookRepository = bookRepository;
    }

    public GoogleBook searchBooks(String query, Integer maxResults, Integer startIndex) {
        return restClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/volumes")
                        .queryParam("q", query)
                        .queryParam("maxResults", maxResults != null ? maxResults : 10)
                        .queryParam("startIndex", startIndex != null ? startIndex : 0)
                        .build())
                .retrieve()
                .body(GoogleBook.class);
    }

    public ResponseEntity<List<Book>> getGoogleBookByVolume(String googleId) {
      try {
          GoogleBook googleBook= searchBooks(googleId,10,0);
         Stream<Book> bookList = googleBook.items()
                  .stream().collect(Collectors.toMap(
                  GoogleBook.Item::id, GoogleBook.Item::volumeInfo
          )).entrySet().stream()
                  .map(entry -> {
                      String author = String.join(", ", entry.getValue().authors());
                      Book book = new Book();
                      book.setId(entry.getKey());
                      book.setTitle(entry.getValue().title());
                      book.setAuthor(author);
                      book.setPageCount(entry.getValue().pageCount());
                      bookRepository.save(book);
                      return book;
                  });
          return ResponseEntity.status(HttpStatus.CREATED).body(bookList.toList());
      } catch (Exception e) {
          return ResponseEntity.badRequest().body(new ArrayList<>());
      }
    }
}

