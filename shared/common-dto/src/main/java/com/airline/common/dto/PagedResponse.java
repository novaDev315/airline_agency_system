package com.airline.common.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Paginated response wrapper for list endpoints.
 *
 * @param <T> the type of elements in the content list
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class PagedResponse<T> {

    /**
     * The list of elements for the current page.
     */
    private List<T> content;

    /**
     * Current page number (0-indexed).
     */
    private int page;

    /**
     * Number of elements per page.
     */
    private int size;

    /**
     * Total number of elements across all pages.
     */
    private long totalElements;

    /**
     * Total number of pages.
     */
    private int totalPages;

    /**
     * Indicates if this is the first page.
     */
    private boolean first;

    /**
     * Indicates if this is the last page.
     */
    private boolean last;

    /**
     * Number of elements in the current page.
     */
    private int numberOfElements;

    /**
     * Indicates if the current page is empty.
     */
    private boolean empty;

    /**
     * Creates a PagedResponse from content and pagination metadata.
     *
     * @param content       the list of elements
     * @param page          current page number (0-indexed)
     * @param size          page size
     * @param totalElements total number of elements
     * @param <T>           the type of elements
     * @return a paginated response
     */
    public static <T> PagedResponse<T> of(List<T> content, int page, int size, long totalElements) {
        int totalPages = size > 0 ? (int) Math.ceil((double) totalElements / size) : 0;

        return PagedResponse.<T>builder()
                .content(content)
                .page(page)
                .size(size)
                .totalElements(totalElements)
                .totalPages(totalPages)
                .first(page == 0)
                .last(page >= totalPages - 1)
                .numberOfElements(content != null ? content.size() : 0)
                .empty(content == null || content.isEmpty())
                .build();
    }

    /**
     * Creates an empty PagedResponse.
     *
     * @param page current page number
     * @param size page size
     * @param <T>  the type of elements
     * @return an empty paginated response
     */
    public static <T> PagedResponse<T> empty(int page, int size) {
        return PagedResponse.<T>builder()
                .content(List.of())
                .page(page)
                .size(size)
                .totalElements(0)
                .totalPages(0)
                .first(true)
                .last(true)
                .numberOfElements(0)
                .empty(true)
                .build();
    }
}
